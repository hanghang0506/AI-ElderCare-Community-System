package com.example.oldcaresys.service;

import com.aliyun.oss.OSS;
import com.aliyun.oss.model.CannedAccessControlList;
import com.aliyun.oss.model.GeneratePresignedUrlRequest;
import com.aliyun.oss.model.ObjectMetadata;
import com.aliyun.oss.model.PutObjectRequest;
import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.config.OssProperties;
import com.example.oldcaresys.entity.DTO.StoredFile;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

/** 阿里云 OSS 存储实现。 */
@Service
public class OssFileStorageService implements FileStorageService {

    private final ObjectProvider<OSS> ossProvider;
    private final OssProperties properties;

    public OssFileStorageService(ObjectProvider<OSS> ossProvider, OssProperties properties) {
        this.ossProvider = ossProvider;
        this.properties = properties;
    }

    @Override
    public StoredFile upload(InputStream inputStream, long size, String contentType, String objectKey) {
        try {
            ObjectMetadata metadata = new ObjectMetadata();
            metadata.setContentLength(size);
            metadata.setContentType(contentType);
            // 每个对象强制私有，即使 Bucket 权限被误改，也不能绕过后端签名地址公开访问。
            metadata.setObjectAcl(CannedAccessControlList.Private);
            getClient().putObject(new PutObjectRequest(
                    properties.getBucketName(), objectKey, inputStream, metadata));
            return new StoredFile(objectKey, size, contentType);
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException("文件上传 OSS 失败，请稍后重试", 502);
        }
    }

    @Override
    public String createTemporaryUrl(String objectKey, Duration validity) {
        try {
            GeneratePresignedUrlRequest request = new GeneratePresignedUrlRequest(
                    properties.getBucketName(), objectKey);
            request.setExpiration(Date.from(Instant.now().plus(validity)));
            return getClient().generatePresignedUrl(request).toString();
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException("生成文件临时访问地址失败", 502);
        }
    }

    @Override
    public void delete(String objectKey) {
        try {
            getClient().deleteObject(properties.getBucketName(), objectKey);
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException("删除 OSS 文件失败", 502);
        }
    }

    private OSS getClient() {
        if (isBlank(properties.getAccessKeyId()) || isBlank(properties.getAccessKeySecret())) {
            throw new BizException("OSS 凭证未配置，请设置 OSS_ACCESS_KEY_ID 和 OSS_ACCESS_KEY_SECRET", 500);
        }
        if (isBlank(properties.getEndpoint()) || isBlank(properties.getBucketName())) {
            throw new BizException("OSS Endpoint 或 Bucket 未配置", 500);
        }
        return ossProvider.getObject();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
