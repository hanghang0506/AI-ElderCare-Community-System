package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.RedisKey;
import com.example.oldcaresys.entity.DTO.AdminResetPasswordDTO;
import com.example.oldcaresys.entity.DTO.MemberDetailDTO;
import com.example.oldcaresys.entity.DTO.MemberListItemDTO;
import com.example.oldcaresys.entity.DTO.MemberQueryDTO;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.mapper.MemberManagementMapper;
import com.example.oldcaresys.mapper.RefreshTokenMapper;
import com.example.oldcaresys.mapper.UserMapper;
import com.example.oldcaresys.util.RedisUtil;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.jasypt.util.password.StrongPasswordEncryptor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/** 管理端会员分页、详情、状态、等级和密码管理。 */
@Service
public class MemberManagementService {

    private static final Set<String> STATUSES = Set.of("ENABLED", "DISABLED");
    private static final Set<String> LEVELS = Set.of("NORMAL", "SILVER", "GOLD", "PLATINUM", "DIAMOND");

    private final MemberManagementMapper memberMapper;
    private final UserMapper userMapper;
    private final RefreshTokenMapper refreshTokenMapper;
    private final RedisUtil redisUtil;
    private final AvatarFileService avatarFileService;
    private final StrongPasswordEncryptor passwordEncryptor = new StrongPasswordEncryptor();

    public MemberManagementService(MemberManagementMapper memberMapper,
                                   UserMapper userMapper,
                                   RefreshTokenMapper refreshTokenMapper,
                                   RedisUtil redisUtil,
                                   AvatarFileService avatarFileService) {
        this.memberMapper = memberMapper;
        this.userMapper = userMapper;
        this.refreshTokenMapper = refreshTokenMapper;
        this.redisUtil = redisUtil;
        this.avatarFileService = avatarFileService;
    }

    public PageInfo<MemberListItemDTO> list(MemberQueryDTO query, int pageNum, int pageSize, User currentUser) {
        requireAdmin(currentUser);
        if (pageNum < 1 || pageSize < 1 || pageSize > 100) {
            throw new BizException("分页参数不合法，pageSize最大为100", 400);
        }
        MemberQueryDTO normalized = normalizeQuery(query);
        PageHelper.startPage(pageNum, pageSize);
        List<MemberListItemDTO> members = memberMapper.selectMemberList(normalized);
        return new PageInfo<>(members);
    }

    public MemberDetailDTO detail(Long memberId, User currentUser) {
        requireAdmin(currentUser);
        User member = requiredMember(memberId);
        MemberDetailDTO detail = mapDetail(member);
        detail.setHealth(memberMapper.selectHealthSummary(memberId));
        detail.setAppointments(memberMapper.selectAppointmentSummary(memberId));
        detail.setLatestAppointment(memberMapper.selectLatestAppointment(memberId));
        detail.setAvatar(avatarAccessOrNull(member));
        return detail;
    }

    @Transactional
    public void updateStatus(Long memberId, String requestedStatus, User currentUser) {
        requireAdmin(currentUser);
        User member = requiredMember(memberId);
        String status = upper(requestedStatus);
        if (!STATUSES.contains(status)) {
            throw new BizException("会员状态只能是ENABLED或DISABLED", 400);
        }
        if (memberMapper.updateMemberStatus(memberId, status) == 0) {
            throw new BizException("会员状态修改失败", 500);
        }

        if ("DISABLED".equals(status)) {
            invalidateExistingSessions(memberId);
            // 最后写禁用 Key；它不设置 TTL，保证长期禁用时已有会话始终不能恢复。
            redisUtil.set(RedisKey.userDisabled(memberId), 1);
        } else {
            // 重新启用只解除禁用标记；valid-after 时间线仍阻止禁用前 Token 复活。
            redisUtil.delete(RedisKey.userDisabled(memberId));
        }
    }

    public void updateLevel(Long memberId, String requestedLevel, User currentUser) {
        requireAdmin(currentUser);
        requiredMember(memberId);
        String level = upper(requestedLevel);
        if (!LEVELS.contains(level)) {
            throw new BizException("会员等级不合法", 400);
        }
        if (memberMapper.updateMemberLevel(memberId, level) == 0) {
            throw new BizException("会员等级修改失败", 500);
        }
    }

    @Transactional
    public void resetPassword(Long memberId, AdminResetPasswordDTO request, User currentUser) {
        requireAdmin(currentUser);
        requiredMember(memberId);
        String encrypted = passwordEncryptor.encryptPassword(request.newPassword());
        if (userMapper.updatePassword(memberId, encrypted) == 0) {
            throw new BizException("会员密码重置失败", 500);
        }
        invalidateExistingSessions(memberId);
    }

    private void invalidateExistingSessions(Long userId) {
        refreshTokenMapper.deleteByUserId(userId);
        redisUtil.set(RedisKey.tokenValidAfter(userId), System.currentTimeMillis(),
                RedisKey.TOKEN_VALID_AFTER_TTL_SECONDS);
    }

    private User requiredMember(Long memberId) {
        if (memberId == null) {
            throw new BizException("会员ID不能为空", 400);
        }
        User member = userMapper.selectById(memberId);
        if (member == null || !"MEMBER".equals(member.getRole())) {
            throw new BizException("会员不存在", 404);
        }
        return member;
    }

    private void requireAdmin(User currentUser) {
        if (currentUser == null || currentUser.getId() == null || !"ADMIN".equals(currentUser.getRole())) {
            throw new BizException("仅管理员可以管理会员", 403);
        }
    }

    private MemberQueryDTO normalizeQuery(MemberQueryDTO query) {
        MemberQueryDTO result = query == null ? new MemberQueryDTO() : query;
        result.setPhone(trim(result.getPhone()));
        result.setRealName(trim(result.getRealName()));
        result.setGender(upperOrNull(result.getGender()));
        result.setStatus(upperOrNull(result.getStatus()));
        result.setMemberLevel(upperOrNull(result.getMemberLevel()));
        if (result.getStatus() != null && !STATUSES.contains(result.getStatus())) {
            throw new BizException("筛选状态不合法", 400);
        }
        if (result.getMemberLevel() != null && !LEVELS.contains(result.getMemberLevel())) {
            throw new BizException("筛选会员等级不合法", 400);
        }
        return result;
    }

    private MemberDetailDTO mapDetail(User member) {
        MemberDetailDTO detail = new MemberDetailDTO();
        detail.setId(member.getId());
        detail.setPhone(member.getPhone());
        detail.setEmail(member.getEmail());
        detail.setRealName(member.getRealName());
        detail.setGender(member.getGender());
        detail.setBirthDate(member.getBirthDate());
        detail.setHeight(member.getHeight());
        detail.setEmergencyContact(member.getEmergencyContact());
        detail.setMemberLevel(member.getMemberLevel());
        detail.setPoints(member.getPoints());
        detail.setStatus(member.getStatus());
        detail.setCreateTime(member.getCreateTime());
        return detail;
    }

    private com.example.oldcaresys.entity.DTO.FileAccessDTO avatarAccessOrNull(User user) {
        if (user.getAvatar() == null || !user.getAvatar().startsWith("avatar/" + user.getId() + "/")) {
            return null;
        }
        return avatarFileService.getAccess(user.getId());
    }

    private String upper(String value) {
        return value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
    }

    private String upperOrNull(String value) {
        String normalized = trim(value);
        return normalized == null ? null : normalized.toUpperCase(Locale.ROOT);
    }

    private String trim(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
