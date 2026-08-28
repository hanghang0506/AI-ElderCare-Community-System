package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.RedisKey;
import com.example.oldcaresys.entity.DTO.MemberAppointmentSummaryDTO;
import com.example.oldcaresys.entity.DTO.MemberHealthSummaryDTO;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.mapper.MemberManagementMapper;
import com.example.oldcaresys.mapper.RefreshTokenMapper;
import com.example.oldcaresys.mapper.UserMapper;
import com.example.oldcaresys.util.RedisUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MemberManagementServiceTest {

    @Mock
    private MemberManagementMapper memberMapper;
    @Mock
    private UserMapper userMapper;
    @Mock
    private RefreshTokenMapper refreshTokenMapper;
    @Mock
    private RedisUtil redisUtil;
    @Mock
    private AvatarFileService avatarFileService;

    @Test
    void memberCannotReadAdminMemberDetail() {
        MemberManagementService service = service();

        BizException exception = assertThrows(BizException.class,
                () -> service.detail(2L, user(1L, "MEMBER")));

        assertEquals(403, exception.getCode());
        verify(userMapper, never()).selectById(2L);
    }

    @Test
    void detailReturnsOnlyAggregatedBusinessInformation() {
        MemberManagementService service = service();
        User member = user(2L, "MEMBER");
        member.setPoints(200);
        when(userMapper.selectById(2L)).thenReturn(member);
        when(memberMapper.selectHealthSummary(2L)).thenReturn(new MemberHealthSummaryDTO());
        when(memberMapper.selectAppointmentSummary(2L)).thenReturn(new MemberAppointmentSummaryDTO());

        var detail = service.detail(2L, user(99L, "ADMIN"));

        assertEquals(2L, detail.getId());
        assertEquals(200, detail.getPoints());
        verify(memberMapper).selectLatestAppointment(2L);
    }

    @Test
    void disablingMemberImmediatelyInvalidatesAllSessions() {
        MemberManagementService service = service();
        when(userMapper.selectById(2L)).thenReturn(user(2L, "MEMBER"));
        when(memberMapper.updateMemberStatus(2L, "DISABLED")).thenReturn(1);

        service.updateStatus(2L, "disabled", user(99L, "ADMIN"));

        verify(redisUtil).set(RedisKey.userDisabled(2L), 1);
        verify(refreshTokenMapper).deleteByUserId(2L);
        verify(redisUtil).set(eq(RedisKey.tokenValidAfter(2L)), anyLong(),
                eq(RedisKey.TOKEN_VALID_AFTER_TTL_SECONDS));
    }

    @Test
    void enablingMemberRemovesDisabledMarkerWithoutRevivingOldTokens() {
        MemberManagementService service = service();
        when(userMapper.selectById(2L)).thenReturn(user(2L, "MEMBER"));
        when(memberMapper.updateMemberStatus(2L, "ENABLED")).thenReturn(1);

        service.updateStatus(2L, "ENABLED", user(99L, "ADMIN"));

        verify(redisUtil).delete(RedisKey.userDisabled(2L));
        verify(refreshTokenMapper, never()).deleteByUserId(2L);
    }

    private MemberManagementService service() {
        return new MemberManagementService(memberMapper, userMapper, refreshTokenMapper,
                redisUtil, avatarFileService);
    }

    private User user(Long id, String role) {
        User user = new User();
        user.setId(id);
        user.setRole(role);
        return user;
    }
}
