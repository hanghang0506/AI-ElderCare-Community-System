package com.example.oldcaresys.service;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 真实 Bucket 冒烟测试。仅在 OSS 凭证环境变量存在时运行，且只删除自己创建的 test/smoke 对象。
 */
@SpringBootTest
class OssSmokeIntegrationTest {

    @Autowired
    private FileStorageService fileStorageService;

    @Test
    void uploadSignDownloadAndDeleteTestObject() throws Exception {
        String accessKeyId = System.getenv("OSS_ACCESS_KEY_ID");
        String accessKeySecret = System.getenv("OSS_ACCESS_KEY_SECRET");
        Assumptions.assumeTrue(hasText(accessKeyId) && hasText(accessKeySecret),
                "未配置 OSS 环境变量，跳过真实 Bucket 冒烟测试");

        byte[] content = "eldercare-oss-smoke-test".getBytes(StandardCharsets.UTF_8);
        String objectKey = "test/smoke/" + UUID.randomUUID() + ".txt";
        boolean uploaded = false;
        try {
            fileStorageService.upload(new ByteArrayInputStream(content), content.length,
                    "text/plain", objectKey);
            uploaded = true;
            String temporaryUrl = fileStorageService.createTemporaryUrl(objectKey, Duration.ofMinutes(2));

            HttpRequest request = HttpRequest.newBuilder(URI.create(temporaryUrl)).GET().build();
            HttpResponse<byte[]> response = HttpClient.newHttpClient()
                    .send(request, HttpResponse.BodyHandlers.ofByteArray());
            assertEquals(200, response.statusCode());
            assertEquals("eldercare-oss-smoke-test",
                    new String(response.body(), StandardCharsets.UTF_8));
        } finally {
            if (uploaded) {
                fileStorageService.delete(objectKey);
            }
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
