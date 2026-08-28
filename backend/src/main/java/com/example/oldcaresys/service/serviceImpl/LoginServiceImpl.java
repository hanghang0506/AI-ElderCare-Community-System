package com.example.oldcaresys.service.serviceImpl;

import cn.hutool.core.util.RandomUtil;
import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.RateLimitException;
import com.example.oldcaresys.common.constant.RedisKey;
import com.example.oldcaresys.entity.DTO.Login;
import com.example.oldcaresys.entity.DTO.TokenDTO;
import com.example.oldcaresys.entity.RefreshToken;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.mapper.RefreshTokenMapper;
import com.example.oldcaresys.mapper.UserMapper;
import com.example.oldcaresys.service.EmailService;
import com.example.oldcaresys.service.LoginService;
import com.example.oldcaresys.service.PointsService;
import com.example.oldcaresys.service.RateLimitService;
import com.example.oldcaresys.util.JwtUtil;
import com.example.oldcaresys.util.RedisUtil;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import org.jasypt.util.password.StrongPasswordEncryptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class LoginServiceImpl implements LoginService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private RefreshTokenMapper refreshTokenMapper;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private RedisUtil redisUtil;

    @Autowired
    private EmailService emailService;

    @Autowired
    private RateLimitService rateLimitService;

    @Autowired
    private PointsService pointsService;

    private final StrongPasswordEncryptor passwordEncryptor = new StrongPasswordEncryptor();

    @Override
    public User selectByPhone(String phone) {
        if (userMapper.selectByPhone(phone) == null){
            throw new BizException("用户不存在");
        }
        return userMapper.selectByPhone(phone);
    }

    @Override
    @Transactional
    public boolean register(Login login) {
        if (userMapper.selectByPhone(login.getPhone()) != null) {
            throw new BizException("手机号已注册");
        }

        // 模仿 Gym：注册时用 Jasypt StrongPasswordEncryptor 加密密码后入库
        login.setPassword(passwordEncryptor.encryptPassword(login.getPassword()));

        LocalDateTime now = LocalDateTime.now();
        login.setMemberLevel("NORMAL");
        // 先以 0 分创建会员，再通过统一积分服务发放奖励，确保生成流水和有效期批次。
        login.setPoints(0);
        login.setStatus("ENABLED");
        login.setRole("MEMBER");
        login.setCreateTime(now);
        login.setUpdateTime(now);
        login.setDeleted(0);

        if (userMapper.insert(login) != 1) {
            return false;
        }
        pointsService.grantRegisterBonus(login.getId());
        return true;
    }

    @Override
    public void saveRefreshToken(Long userId, String token, LocalDateTime expireTime) {
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUserId(userId);
        refreshToken.setToken(token);
        refreshToken.setExpireTime(expireTime);
        refreshToken.setCreateTime(LocalDateTime.now());
        refreshTokenMapper.insert(refreshToken);
    }

    @Override
    public TokenDTO refresh(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new BizException("refreshToken不能为空", 400);
        }

        DecodedJWT jwt;
        try {
            jwt = jwtUtil.verifyRefreshToken(refreshToken);
        } catch (JWTVerificationException e) {
            throw new BizException("refreshToken无效或已过期", 401);
        }

        // Refresh Token 必须还在数据库里，登出/轮换后会物理删除
        RefreshToken record = refreshTokenMapper.selectByToken(refreshToken);
        if (record == null || record.getExpireTime().isBefore(LocalDateTime.now())) {
            throw new BizException("refreshToken无效或已过期", 401);
        }

        User user = userMapper.selectByPhone(jwt.getClaim("phone").asString());
        if (user == null || "DISABLED".equals(user.getStatus())) {
            throw new BizException("用户不存在或已禁用", 403);
        }

        // 轮换：旧 Refresh Token 立即失效，签发新的一对
        refreshTokenMapper.deleteByToken(refreshToken);

        String accessToken = jwtUtil.createToken(user.getId(), user.getPhone(), user.getRole());
        String newRefreshToken = jwtUtil.createRefreshToken(user.getId(), user.getPhone(), user.getRole());
        saveRefreshToken(user.getId(), newRefreshToken, jwtUtil.getExpireTime(newRefreshToken));

        TokenDTO dto = new TokenDTO();
        dto.setAccessToken(accessToken);
        dto.setRefreshToken(newRefreshToken);
        return dto;
    }

    @Override
    public void logout(String accessToken, String refreshToken) {
        boolean hasAccess = accessToken != null && !accessToken.isBlank();
        boolean hasRefresh = refreshToken != null && !refreshToken.isBlank();
        if (!hasAccess && !hasRefresh) {
            throw new BizException("缺少 Token 参数，请传入 Authorization 头或 refreshToken", 400);
        }

        Long userId = null;
        // 兼容前端传 "Bearer xxx" 格式
        if (hasAccess && accessToken.startsWith("Bearer ")) {
            accessToken = accessToken.substring(7);
        }
        try {
            DecodedJWT jwt = jwtUtil.verifyToken(accessToken);
            userId = jwt.getClaim("userId").asLong();
            long ttl = remainingSeconds(jwt);
            if (ttl > 0) {
                // 单 Token 黑名单：TTL 与剩余有效时间一致
                redisUtil.set(RedisKey.tokenBlacklist(jwt.getId()), 1, ttl);
            }
        } catch (Exception ignored) {
            // accessToken 已过期/无效时不阻塞登出，继续清理 refresh token
        }
        if (refreshToken != null && !refreshToken.isBlank()) {
            refreshTokenMapper.deleteByToken(refreshToken);
        } else if (userId != null) {
            refreshTokenMapper.deleteByUserId(userId);
        }
    }

    @Override
    public void sendEmailCode(String phone, String email) {
        if (phone == null || phone.isBlank()) {
            throw new BizException("手机号不能为空", 400);
        }
        if (email == null || email.isBlank()) {
            throw new BizException("邮箱不能为空", 400);
        }

        // 严格按照“先手机号、后邮箱”的顺序校验找回密码账号。
        User user = userMapper.selectByPhone(phone);
        if (user == null) {
            throw new BizException("该手机号未注册", 404);
        }
        if (user.getEmail() == null || user.getEmail().isBlank()) {
            throw new BizException("该手机号尚未绑定邮箱", 404);
        }
        if (!user.getEmail().equalsIgnoreCase(email)) {
            throw new BizException("手机号与邮箱不匹配", 400);
        }

        String cooldownKey = RedisKey.emailCaptchaCooldown(email);
        // 使用 SET NX 原子占用 30 秒冷却，防止两个并发请求同时通过检查。
        if (!redisUtil.setIfAbsent(cooldownKey, 1, RedisKey.EMAIL_CAPTCHA_COOLDOWN_SECONDS)) {
            long retryAfter = Math.max(1, redisUtil.getExpire(cooldownKey));
            throw new RateLimitException("邮箱验证码发送太频繁，请稍后再试", retryAfter);
        }

        ZoneId zoneId = ZoneId.of("Asia/Shanghai");
        ZonedDateTime now = ZonedDateTime.now(zoneId);
        LocalDate today = now.toLocalDate();
        String dailyKey = RedisKey.emailCaptchaDaily(
                phone, today.format(DateTimeFormatter.BASIC_ISO_DATE));
        Duration untilTomorrow = Duration.between(now, today.plusDays(1).atStartOfDay(zoneId));

        RateLimitService.RateLimitResult dailyResult = rateLimitService.checkFixedWindow(
                dailyKey, RedisKey.EMAIL_CAPTCHA_DAILY_LIMIT, untilTomorrow);
        if (!dailyResult.allowed()) {
            // 每日额度已满时撤销本次预占的 30 秒冷却，避免产生无意义的冷却 Key。
            redisUtil.delete(cooldownKey);
            throw new RateLimitException("该手机号今日邮箱验证码发送次数已达上限",
                    dailyResult.retryAfterSeconds());
        }

        String code = RandomUtil.randomNumbers(6);
        redisUtil.set(RedisKey.emailCaptcha(email), code, RedisKey.EMAIL_CAPTCHA_TTL_SECONDS);
        try {
            emailService.sendCaptcha(email, code);
        } catch (Exception e) {
            // 邮件没有实际发出时，清理验证码、冷却并归还一次每日额度。
            redisUtil.delete(RedisKey.emailCaptcha(email));
            redisUtil.delete(cooldownKey);
            rateLimitService.rollbackFixedWindow(dailyKey);
            throw new BizException("邮件发送失败，请稍后重试", 500);
        }
    }

    @Override
    public boolean resetPassword(String email, String code, String newPassword) {
        if (email == null || email.isBlank() || code == null || code.isBlank() || newPassword == null || newPassword.isBlank()) {
            throw new BizException("邮箱、验证码、新密码不能为空", 400);
        }
        String savedCode = redisUtil.getString(RedisKey.emailCaptcha(email));
        if (savedCode == null) {
            throw new BizException("验证码已过期", 400);
        }
        if (!savedCode.equals(code)) {
            throw new BizException("验证码错误", 400);
        }
        // 验证码一次有效，用后即删
        redisUtil.delete(RedisKey.emailCaptcha(email));

        User user = userMapper.selectByEmail(email);
        if (user == null) {
            throw new BizException("该邮箱未绑定账号", 404);
        }

        String encrypted = passwordEncryptor.encryptPassword(newPassword);
        if (userMapper.updatePassword(user.getId(), encrypted) > 0) {
            // 删除旧 Refresh Token，并记录密码修改时间；旧 Access Token 失效，新登录 Token 可用
            refreshTokenMapper.deleteByUserId(user.getId());
            redisUtil.set(RedisKey.tokenValidAfter(user.getId()), System.currentTimeMillis(),
                    RedisKey.TOKEN_VALID_AFTER_TTL_SECONDS);
            return true;
        }
        return false;
    }

    /** 计算 Token 剩余有效秒数 */
    private long remainingSeconds(DecodedJWT jwt) {
        if (jwt.getExpiresAt() == null) {
            return 0;
        }
        return Math.max(0, (jwt.getExpiresAt().getTime() - System.currentTimeMillis()) / 1000);
    }
}
