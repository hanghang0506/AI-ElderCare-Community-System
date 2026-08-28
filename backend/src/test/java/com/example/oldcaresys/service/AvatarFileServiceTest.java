package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.entity.DTO.FileAccessDTO;
import com.example.oldcaresys.entity.DTO.ValidatedUpload;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.mapper.UserMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AvatarFileServiceTest {

    @Mock
    private FileStorageService fileStorageService;
    @Mock
    private FileValidationService fileValidationService;
    @Mock
    private UserMapper userMapper;
    @InjectMocks
    private AvatarFileService avatarFileService;

    @Test
    void uploadStoresGeneratedKeyAndRemovesOldAvatar() {
        User user = user(1L, "avatar/1/old.jpg");
        MockMultipartFile file = new MockMultipartFile("file", "me.png", "image/png", new byte[]{1});
        when(userMapper.selectById(1L)).thenReturn(user);
        when(fileValidationService.validateAvatar(file))
                .thenReturn(new ValidatedUpload("me.png", "png", "image/png"));
        when(userMapper.updateAvatar(eq(1L), any())).thenReturn(1);
        when(fileStorageService.createTemporaryUrl(any(), eq(Duration.ofMinutes(30))))
                .thenReturn("https://temporary-avatar");

        FileAccessDTO result = avatarFileService.upload(1L, file);

        assertEquals("https://temporary-avatar", result.url());
        verify(userMapper).updateAvatar(eq(1L), argThat(key -> key.startsWith("avatar/1/") && key.endsWith(".png")));
        verify(fileStorageService).delete("avatar/1/old.jpg");
    }

    @Test
    void deletesNewObjectWhenDatabaseUpdateFails() {
        MockMultipartFile file = new MockMultipartFile("file", "me.jpg", "image/jpeg", new byte[]{1});
        when(userMapper.selectById(1L)).thenReturn(user(1L, null));
        when(fileValidationService.validateAvatar(file))
                .thenReturn(new ValidatedUpload("me.jpg", "jpg", "image/jpeg"));
        when(userMapper.updateAvatar(eq(1L), any())).thenReturn(0);

        BizException exception = assertThrows(BizException.class,
                () -> avatarFileService.upload(1L, file));

        assertEquals(500, exception.getCode());
        verify(fileStorageService).delete(argThat(key -> key.startsWith("avatar/1/") && key.endsWith(".jpg")));
    }

    private User user(Long id, String avatar) {
        User user = new User();
        user.setId(id);
        user.setAvatar(avatar);
        return user;
    }
}
