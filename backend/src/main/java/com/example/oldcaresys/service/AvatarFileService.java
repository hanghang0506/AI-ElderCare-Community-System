package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.entity.DTO.FileAccessDTO;
import com.example.oldcaresys.entity.DTO.ValidatedUpload;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.mapper.UserMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

/** 会员头像上传、替换和受控访问业务。 */
@Slf4j
@Service
public class AvatarFileService {

    private static final Duration AVATAR_URL_VALIDITY = Duration.ofMinutes(30);
    private final FileStorageService fileStorageService;
    private final FileValidationService fileValidationService;
    private final UserMapper userMapper;

    public AvatarFileService(FileStorageService fileStorageService,
                             FileValidationService fileValidationService,
                             UserMapper userMapper) {
        this.fileStorageService = fileStorageService;
        this.fileValidationService = fileValidationService;
        this.userMapper = userMapper;
    }

    public FileAccessDTO upload(Long userId, MultipartFile file) {
        User user = requiredUser(userId);
        ValidatedUpload validated = fileValidationService.validateAvatar(file);
        String objectKey = "avatar/" + userId + "/" + UUID.randomUUID() + "." + validated.extension();

        try (InputStream inputStream = file.getInputStream()) {
            fileStorageService.upload(inputStream, file.getSize(), validated.contentType(), objectKey);
        } catch (IOException e) {
            throw new BizException("读取头像文件失败", 400);
        }

        try {
            if (userMapper.updateAvatar(userId, objectKey) == 0) {
                throw new BizException("头像信息保存失败", 500);
            }
        } catch (RuntimeException e) {
            safeDeleteNewObject(objectKey);
            throw e;
        }

        // 新头像和数据库都成功后再清理旧对象；清理失败不影响新头像使用。
        if (isOwnedAvatarKey(user.getAvatar(), userId)) {
            safeDeleteOldObject(user.getAvatar());
        }
        return createAccess(objectKey, validated.originalName());
    }

    public FileAccessDTO getAccess(Long userId) {
        User user = requiredUser(userId);
        if (!isOwnedAvatarKey(user.getAvatar(), userId)) {
            throw new BizException("用户尚未上传头像", 404);
        }
        return createAccess(user.getAvatar(), null);
    }

    private FileAccessDTO createAccess(String objectKey, String originalName) {
        String url = fileStorageService.createTemporaryUrl(objectKey, AVATAR_URL_VALIDITY);
        return new FileAccessDTO(url, LocalDateTime.now().plus(AVATAR_URL_VALIDITY), originalName);
    }

    private User requiredUser(Long userId) {
        if (userId == null) {
            throw new BizException("用户身份无效", 401);
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException("用户不存在", 404);
        }
        return user;
    }

    private boolean isOwnedAvatarKey(String objectKey, Long userId) {
        return objectKey != null && objectKey.startsWith("avatar/" + userId + "/");
    }

    private void safeDeleteNewObject(String objectKey) {
        try {
            fileStorageService.delete(objectKey);
        } catch (Exception cleanupError) {
            log.error("头像数据库保存失败，且新 OSS 对象清理失败 objectKey={}", objectKey, cleanupError);
        }
    }

    private void safeDeleteOldObject(String objectKey) {
        try {
            fileStorageService.delete(objectKey);
        } catch (Exception cleanupError) {
            log.warn("旧头像 OSS 对象清理失败 objectKey={}", objectKey, cleanupError);
        }
    }
}
