package com.example.oldcaresys.service;

import com.aliyun.oss.OSS;
import com.aliyun.oss.model.GeneratePresignedUrlRequest;
import com.aliyun.oss.model.PutObjectRequest;
import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.config.OssProperties;
import com.example.oldcaresys.entity.DTO.StoredFile;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.io.ByteArrayInputStream;
import java.net.MalformedURLException;
import java.net.URI;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class OssFileStorageServiceTest {

    @Test
    void uploadsAndSignsObjectThroughConfiguredBucket() throws MalformedURLException {
        OSS oss = mock(OSS.class);
        ObjectProvider<OSS> provider = provider(oss);
        OssFileStorageService storageService = new OssFileStorageService(provider, properties("id", "secret"));
        when(oss.generatePresignedUrl(any(GeneratePresignedUrlRequest.class)))
                .thenReturn(URI.create("https://temporary-oss-url").toURL());

        StoredFile stored = storageService.upload(
                new ByteArrayInputStream(new byte[]{1, 2, 3}), 3, "image/png", "avatar/1/test.png");
        String url = storageService.createTemporaryUrl("avatar/1/test.png", Duration.ofMinutes(30));
        storageService.delete("avatar/1/test.png");

        assertEquals("avatar/1/test.png", stored.objectKey());
        assertEquals("https://temporary-oss-url", url);
        verify(oss).putObject(any(PutObjectRequest.class));
        verify(oss).deleteObject("eldercare-2608", "avatar/1/test.png");
    }

    @Test
    void reportsClearErrorWhenCredentialsAreMissing() {
        OSS oss = mock(OSS.class);
        ObjectProvider<OSS> provider = provider(oss);
        OssFileStorageService storageService = new OssFileStorageService(provider, properties("", ""));

        BizException exception = assertThrows(BizException.class,
                () -> storageService.createTemporaryUrl("avatar/1/test.png", Duration.ofMinutes(1)));

        assertEquals(500, exception.getCode());
        assertEquals("OSS 凭证未配置，请设置 OSS_ACCESS_KEY_ID 和 OSS_ACCESS_KEY_SECRET", exception.getMessage());
        verifyNoInteractions(provider, oss);
    }

    @SuppressWarnings("unchecked")
    private ObjectProvider<OSS> provider(OSS oss) {
        ObjectProvider<OSS> provider = mock(ObjectProvider.class);
        when(provider.getObject()).thenReturn(oss);
        return provider;
    }

    private OssProperties properties(String accessKeyId, String accessKeySecret) {
        OssProperties properties = new OssProperties();
        properties.setEndpoint("https://oss-cn-beijing.aliyuncs.com");
        properties.setRegion("cn-beijing");
        properties.setBucketName("eldercare-2608");
        properties.setAccessKeyId(accessKeyId);
        properties.setAccessKeySecret(accessKeySecret);
        return properties;
    }
}
