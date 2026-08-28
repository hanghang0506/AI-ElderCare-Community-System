package com.example.oldcaresys.controller;

import cn.hutool.captcha.CaptchaUtil;
import cn.hutool.captcha.ShearCaptcha;
import com.example.oldcaresys.annotation.OperationLog;
import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.JsonResult;
import com.example.oldcaresys.common.constant.RedisKey;
import com.example.oldcaresys.entity.DTO.Login;
import com.example.oldcaresys.entity.DTO.LoginRequestDocDTO;
import com.example.oldcaresys.entity.DTO.RefreshDTO;
import com.example.oldcaresys.entity.DTO.RegisterRequestDocDTO;
import com.example.oldcaresys.entity.DTO.ResetPasswordDTO;
import com.example.oldcaresys.entity.DTO.SendEmailCodeDTO;
import com.example.oldcaresys.entity.DTO.TokenDTO;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.service.LoginService;
import com.example.oldcaresys.service.LoginAttemptService;
import com.example.oldcaresys.util.JwtUtil;
import com.example.oldcaresys.util.RedisUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.jasypt.util.password.StrongPasswordEncryptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

/**
 * 登录接口，链路模仿 Gym 项目的 LoginApi：
 * 获取验证码 -> 校验验证码 -> 查用户 -> Jasypt 密码校验 -> 签发 JWT
 */
@Slf4j
@RestController
@RequestMapping("/login/v1")
@Tag(name = "认证", description = "图形验证码、注册、登录、Token 刷新、登出和密码找回")
public class LoginApi {

    private final LoginService loginService;
    private final RedisUtil redisUtil;
    private final JwtUtil jwtUtil;
    private final LoginAttemptService loginAttemptService;
    private final StrongPasswordEncryptor passwordEncryptor = new StrongPasswordEncryptor();

    @Autowired
    public LoginApi(LoginService loginService, RedisUtil redisUtil, JwtUtil jwtUtil,
                    LoginAttemptService loginAttemptService) {
        this.loginService = loginService;
        this.redisUtil = redisUtil;
        this.jwtUtil = jwtUtil;
        this.loginAttemptService = loginAttemptService;
    }

    /** 获取图形验证码：图片直接写回响应流，验证码存 Redis，10 分钟有效 */
    @Operation(summary = "获取图形验证码", description = "直接返回 PNG 图片；id 可不传，便于当前阶段手工调试。")
    @ApiResponse(responseCode = "200", description = "PNG 格式的图形验证码",
            content = @Content(mediaType = MediaType.IMAGE_PNG_VALUE,
                    schema = @Schema(type = "string", format = "binary")))
    @GetMapping(produces = MediaType.IMAGE_PNG_VALUE)
    public void captcha(@RequestParam(required = false) String id, HttpServletResponse resp) throws IOException {
        ShearCaptcha captcha = CaptchaUtil.createShearCaptcha(200, 100, 4, 4);
        log.info("验证码 [{}]: {}", id, captcha.getCode());

        redisUtil.set(RedisKey.captcha(id), captcha.getCode().toLowerCase(), RedisKey.CAPTCHA_TTL_SECONDS);
        System.out.println(captcha.getCode());
        resp.setContentType("image/png");
        captcha.write(resp.getOutputStream());
    }

    @OperationLog(value = "登录", logArgs = false, logResult = false)
    @Operation(summary = "会员或管理员登录", description = "成功后响应体返回 Access Token 和 Refresh Token，同时兼容 jwt/refresh-token 响应头。")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
            content = @Content(schema = @Schema(implementation = LoginRequestDocDTO.class)))
    @PostMapping
    public JsonResult<TokenDTO> login(@RequestBody Login login, HttpServletResponse response) {
        validateCaptcha(login.getCaptchaId(), login.getCaptcha());
        // 验证码一次有效
        redisUtil.delete(RedisKey.captcha(login.getCaptchaId()));

        //限流
        // 密码校验前先检查该手机号是否因连续输错密码而被锁定。
        loginAttemptService.checkLocked(login.getPhone());

        User user = loginService.selectByPhone(login.getPhone());
        if (user == null) {
            throw new BizException("用户不存在", 404);
        }
        if ("DISABLED".equals(user.getStatus())) {
            throw new BizException("账号已被禁用", 403);
        }

        // Jasypt 密码校验：明文密码 与 库里加密串 比对
        if (!passwordEncryptor.checkPassword(login.getPassword(), user.getPassword())) {
            // 第 5 次连续错误会抛出 429，并锁定手机号 30 分钟。
            loginAttemptService.recordFailure(login.getPhone());
            return JsonResult.error("用户名或者密码错误");
        }

        // 正确登录后清除历史失败次数，下一次错误重新从 1 开始计算。
        loginAttemptService.clearFailures(login.getPhone());

        // 双 Token 有效期来自 sys_config；Refresh Token 的数据库过期时间取 JWT 自身 exp。
        String accessToken = jwtUtil.createToken(user.getId(), user.getPhone(), user.getRole());
        String refreshToken = jwtUtil.createRefreshToken(user.getId(), user.getPhone(), user.getRole());
        loginService.saveRefreshToken(user.getId(), refreshToken, jwtUtil.getExpireTime(refreshToken));

        response.setHeader("jwt", accessToken);
        response.setHeader("refresh-token", refreshToken);

        TokenDTO dto = new TokenDTO();
        dto.setAccessToken(accessToken);
        dto.setRefreshToken(refreshToken);
        return JsonResult.ok(dto);
    }

    @OperationLog(value = "刷新Token", logArgs = false, logResult = false)
    @Operation(summary = "刷新 Token", description = "传入 Refresh Token，旧 Refresh Token 失效并旋转生成新的双 Token。")
    @PostMapping("refresh")
    public JsonResult<TokenDTO> refresh(@RequestBody RefreshDTO dto) {
        return JsonResult.ok(loginService.refresh(dto.getRefreshToken()));
    }

    @OperationLog(value = "登出", logArgs = false)
    @Operation(summary = "登出", description = "Access Token 写入 Redis 黑名单，同时撤销传入的 Refresh Token。")
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping("logout")
    public JsonResult<Boolean> logout(@RequestHeader(value = "Authorization", required = false) String accessToken,
                                      @RequestBody(required = false) RefreshDTO dto) {
        loginService.logout(accessToken, dto == null ? null : dto.getRefreshToken());
        return JsonResult.ok(true);
    }

    @OperationLog(value = "发送邮箱验证码", logArgs = false)
    @Operation(summary = "发送找回密码邮箱验证码", description = "同一账号 30 秒内不可重发，每日最多 10 次。")
    @PostMapping("forgot/send-code")
    public JsonResult<Boolean> sendEmailCode(@RequestBody SendEmailCodeDTO dto) {
        loginService.sendEmailCode(dto.getPhone(), dto.getEmail());
        return JsonResult.ok(true);
    }

    @OperationLog(value = "邮箱找回密码", logArgs = false)
    @Operation(summary = "通过邮箱验证码重置密码")
    @PostMapping("reset-password")
    public JsonResult<Boolean> resetPassword(@RequestBody ResetPasswordDTO dto) {
        boolean ok = loginService.resetPassword(dto.getEmail(), dto.getCode(), dto.getNewPassword());
        if (!ok) {
            throw new BizException("密码重置失败");
        }
        return JsonResult.ok(true);
    }

    @OperationLog(value = "注册", logArgs = false)
    @Operation(summary = "注册会员", description = "注册成功后按系统配置发放注册积分。")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
            content = @Content(schema = @Schema(implementation = RegisterRequestDocDTO.class)))
    @PostMapping("register")
    public JsonResult<Boolean> register(@RequestBody Login login) {
        validateCaptcha(login.getCaptchaId(), login.getCaptcha());
        boolean ok = loginService.register(login);
        if (!ok) {
            throw new BizException("注册失败");
        }
        return JsonResult.ok(true);
    }

    /** 校验图形验证码，失败直接抛业务异常 */
    private void validateCaptcha(String captchaId, String captcha) {
        String code = redisUtil.getString(RedisKey.captcha(captchaId));
        if (code == null) {
            throw new BizException("验证码失效", 400);
        }
        if (!captcha.equalsIgnoreCase(code)) {
            throw new BizException("验证码不匹配", 400);
        }
    }
}
