package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.RedisKey;
import com.example.oldcaresys.entity.DTO.ChangePasswordDTO;
import com.example.oldcaresys.entity.DTO.UpdateProfileDTO;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.mapper.MemberManagementMapper;
import com.example.oldcaresys.mapper.RefreshTokenMapper;
import com.example.oldcaresys.mapper.UserMapper;
import com.example.oldcaresys.util.RedisUtil;
import org.jasypt.util.password.StrongPasswordEncryptor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MemberProfileServiceTest {

    @Mock
    private UserMapper userMapper;
    @Mock
    private MemberManagementMapper memberMapper;
    @Mock
    private RefreshTokenMapper refreshTokenMapper;
    @Mock
    private RedisUtil redisUtil;
    @Mock
    private AvatarFileService avatarFileService;

    @Test
    void profileUpdateAlwaysUsesJwtUserId() {
        MemberProfileService service = service();
        User before = user(7L, "old");
        User after = user(7L, "new");
        when(userMapper.selectById(7L)).thenReturn(before, after);
        when(memberMapper.updateProfile(eq(7L), any(UpdateProfileDTO.class))).thenReturn(1);
        UpdateProfileDTO request = new UpdateProfileDTO(
                "new", null, null, new BigDecimal("168.5"), null);

        var result = service.updateProfile(request, current(7L));

        assertEquals("new", result.getRealName());
        verify(memberMapper).updateProfile(7L, request);
    }

    @Test
    void rejectsWrongOldPassword() {
        MemberProfileService service = service();
        User user = user(7L, "member");
        user.setPassword(new StrongPasswordEncryptor().encryptPassword("correct-old"));
        when(userMapper.selectById(7L)).thenReturn(user);

        BizException exception = assertThrows(BizException.class,
                () -> service.changePassword(
                        new ChangePasswordDTO("wrong", "new-password", "new-password"), current(7L)));

        assertEquals("原密码错误", exception.getMessage());
    }

    @Test
    void successfulPasswordChangeInvalidatesOldSessions() {
        MemberProfileService service = service();
        User user = user(7L, "member");
        user.setPassword(new StrongPasswordEncryptor().encryptPassword("old-password"));
        when(userMapper.selectById(7L)).thenReturn(user);
        when(userMapper.updatePassword(eq(7L), any())).thenReturn(1);

        service.changePassword(
                new ChangePasswordDTO("old-password", "new-password", "new-password"), current(7L));

        verify(refreshTokenMapper).deleteByUserId(7L);
        verify(redisUtil).set(eq(RedisKey.tokenValidAfter(7L)), anyLong(),
                eq(RedisKey.TOKEN_VALID_AFTER_TTL_SECONDS));
    }

    private MemberProfileService service() {
        return new MemberProfileService(userMapper, memberMapper, refreshTokenMapper,
                redisUtil, avatarFileService);
    }

    private User current(Long id) {
        User user = new User();
        user.setId(id);
        user.setRole("MEMBER");
        return user;
    }

    private User user(Long id, String realName) {
        User user = current(id);
        user.setRealName(realName);
        user.setStatus("ENABLED");
        user.setMemberLevel("NORMAL");
        user.setPoints(100);
        return user;
    }
}
