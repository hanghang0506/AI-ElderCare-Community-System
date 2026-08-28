package com.example.oldcaresys.service;

import com.example.oldcaresys.entity.DTO.StoredFile;

import java.io.InputStream;
import java.time.Duration;

/** 与具体厂商解耦的文件存储接口。 */
public interface FileStorageService {

    StoredFile upload(InputStream inputStream, long size, String contentType, String objectKey);

    String createTemporaryUrl(String objectKey, Duration validity);

    void delete(String objectKey);
}
