package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.RedisKey;
import com.example.oldcaresys.entity.DTO.ChangePasswordDTO;
import com.example.oldcaresys.entity.DTO.FileAccessDTO;
import com.example.oldcaresys.entity.DTO.MemberProfileDTO;
import com.example.oldcaresys.entity.DTO.UpdateProfileDTO;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.mapper.MemberManagementMapper;
import com.example.oldcaresys.mapper.RefreshTokenMapper;
import com.example.oldcaresys.mapper.UserMapper;
import com.example.oldcaresys.util.RedisUtil;
import org.jasypt.util.password.StrongPasswordEncryptor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 个人中心资料与本人密码维护。 */
@Service
public class MemberProfileService {

    private final UserMapper userMapper;
    private final MemberManagementMapper memberMapper;
    private final RefreshTokenMapper refreshTokenMapper;
    private final RedisUtil redisUtil;
    private final AvatarFileService avatarFileService;
    private final StrongPasswordEncryptor passwordEncryptor = new StrongPasswordEncryptor();

    public MemberProfileService(UserMapper userMapper,
                                MemberManagementMapper memberMapper,
                                RefreshTokenMapper refreshTokenMapper,
                                RedisUtil redisUtil,
                                AvatarFileService avatarFileService) {
        this.userMapper = userMapper;
        this.memberMapper = memberMapper;
        this.refreshTokenMapper = refreshTokenMapper;
        this.redisUtil = redisUtil;
        this.avatarFileService = avatarFileService;
    }

    public MemberProfileDTO getProfile(User currentUser) {
        User user = requiredCurrentUser(currentUser);
        return mapProfile(user);
    }

    public MemberProfileDTO updateProfile(UpdateProfileDTO request, User currentUser) {
        User user = requiredCurrentUser(currentUser);
        if (allNull(request)) {
            throw new BizException("至少传入一个需要修改的个人资料字段", 400);
        }
        if (memberMapper.updateProfile(user.getId(), request) == 0) {
            throw new BizException("个人资料修改失败", 500);
        }
        return mapProfile(requiredCurrentUser(currentUser));
    }

    @Transactional
    public void changePassword(ChangePasswordDTO request, User currentUser) {
        User user = requiredCurrentUser(currentUser);
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new BizException("两次输入的新密码不一致", 400);
        }
        if (!passwordEncryptor.checkPassword(request.oldPassword(), user.getPassword())) {
            throw new BizException("原密码错误", 400);
        }
        if (passwordEncryptor.checkPassword(request.newPassword(), user.getPassword())) {
            throw new BizException("新密码不能与原密码相同", 400);
        }
        String encrypted = passwordEncryptor.encryptPassword(request.newPassword());
        if (userMapper.updatePassword(user.getId(), encrypted) == 0) {
            throw new BizException("密码修改失败", 500);
        }
        // 修改密码后清理全部刷新会话，并让已经签发的 Access Token 立即失效。
        refreshTokenMapper.deleteByUserId(user.getId());
        redisUtil.set(RedisKey.tokenValidAfter(user.getId()), System.currentTimeMillis(),
                RedisKey.TOKEN_VALID_AFTER_TTL_SECONDS);
    }

    private User requiredCurrentUser(User currentUser) {
        if (currentUser == null || currentUser.getId() == null) {
            throw new BizException("请先登录", 401);
        }
        User user = userMapper.selectById(currentUser.getId());
        if (user == null) {
            throw new BizException("用户不存在", 404);
        }
        return user;
    }

    private MemberProfileDTO mapProfile(User user) {
        MemberProfileDTO profile = new MemberProfileDTO();
        profile.setId(user.getId());
        profile.setPhone(user.getPhone());
        profile.setEmail(user.getEmail());
        profile.setRealName(user.getRealName());
        profile.setGender(user.getGender());
        profile.setBirthDate(user.getBirthDate());
        profile.setHeight(user.getHeight());
        profile.setEmergencyContact(user.getEmergencyContact());
        profile.setMemberLevel(user.getMemberLevel());
        profile.setPoints(user.getPoints());
        profile.setStatus(user.getStatus());
        profile.setAvatar(avatarAccessOrNull(user));
        return profile;
    }

    private FileAccessDTO avatarAccessOrNull(User user) {
        if (user.getAvatar() == null || !user.getAvatar().startsWith("avatar/" + user.getId() + "/")) {
            return null;
        }
        return avatarFileService.getAccess(user.getId());
    }

    private boolean allNull(UpdateProfileDTO request) {
        return request.realName() == null
                && request.gender() == null
                && request.birthDate() == null
                && request.height() == null
                && request.emergencyContact() == null;
    }
}
