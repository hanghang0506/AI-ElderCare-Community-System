package com.example.oldcaresys.entity.DTO;

/** OSS 上传结果；业务数据库只保存 objectKey，不保存带有效期的签名 URL。 */
public record StoredFile(String objectKey, long size, String contentType) {
}
