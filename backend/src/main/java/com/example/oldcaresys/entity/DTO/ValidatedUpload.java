package com.example.oldcaresys.entity.DTO;

/** 文件安全校验后的可信元数据。 */
public record ValidatedUpload(String originalName, String extension, String contentType) {
}
