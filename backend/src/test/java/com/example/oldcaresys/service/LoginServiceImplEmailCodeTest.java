package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.RedisKey;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.mapper.UserMapper;
import com.example.oldcaresys.service.serviceImpl.LoginServiceImpl;
import com.example.oldcaresys.util.RedisUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LoginServiceImplEmailCodeTest {

    @Mock
    private UserMapper userMapper;
    @Mock
    private RedisUtil redisUtil;
    @Mock
    private EmailService emailService;
    @Mock
    private RateLimitService rateLimitService;
    @InjectMocks
    private LoginServiceImpl loginService;

    @Test
    void rejectsUnknownPhoneBeforeCheckingEmail() {
        when(userMapper.selectByPhone("13800138000")).thenReturn(null);

        BizException exception = assertThrows(BizException.class,
                () -> loginService.sendEmailCode("13800138000", "user@example.com"));

        assertEquals(404, exception.getCode());
        assertEquals("该手机号未注册", exception.getMessage());
        verifyNoInteractions(emailService);
    }

    @Test
    void rejectsEmailNotBoundToPhone() {
        User user = boundUser("13800138000", "correct@example.com");
        when(userMapper.selectByPhone("13800138000")).thenReturn(user);

        BizException exception = assertThrows(BizException.class,
                () -> loginService.sendEmailCode("13800138000", "wrong@example.com"));

        assertEquals(400, exception.getCode());
        assertEquals("手机号与邮箱不匹配", exception.getMessage());
        verifyNoInteractions(emailService);
    }

    @Test
    void sendsCodeAfterPhoneAndEmailMatch() {
        User user = boundUser("13800138000", "user@example.com");
        when(userMapper.selectByPhone("13800138000")).thenReturn(user);
        when(redisUtil.setIfAbsent(
                RedisKey.emailCaptchaCooldown("user@example.com"), 1,
                RedisKey.EMAIL_CAPTCHA_COOLDOWN_SECONDS)).thenReturn(true);
        when(rateLimitService.checkFixedWindow(anyString(), eq(10), any(Duration.class)))
                .thenReturn(new RateLimitService.RateLimitResult(true, 0));

        loginService.sendEmailCode("13800138000", "user@example.com");

        verify(redisUtil).set(eq(RedisKey.emailCaptcha("user@example.com")),
                anyString(), eq(RedisKey.EMAIL_CAPTCHA_TTL_SECONDS));
        verify(emailService).sendCaptcha(eq("user@example.com"), anyString());
    }

    private User boundUser(String phone, String email) {
        User user = new User();
        user.setPhone(phone);
        user.setEmail(email);
        return user;
    }
}
