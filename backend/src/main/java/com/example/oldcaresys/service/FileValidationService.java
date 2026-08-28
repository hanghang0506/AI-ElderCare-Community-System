package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.entity.DTO.ValidatedUpload;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.Set;

/** 文件类型、大小和文件名安全校验。不能只相信前端传入的扩展名和 Content-Type。 */
@Service
public class FileValidationService {

    public static final long AVATAR_MAX_BYTES = 5L * 1024 * 1024;
    public static final long REPORT_MAX_BYTES = 20L * 1024 * 1024;
    private static final int IMAGE_MAX_SIDE = 4096;
    private static final long IMAGE_MAX_PIXELS = 16_000_000L;
    private static final Set<String> IMAGE_EXTENSIONS = Set.of("jpg", "jpeg", "png");
    private static final Set<String> IMAGE_CONTENT_TYPES = Set.of("image/jpeg", "image/png");

    public ValidatedUpload validateAvatar(MultipartFile file) {
        validateCommon(file, AVATAR_MAX_BYTES, "头像");
        String originalName = safeOriginalName(file.getOriginalFilename());
        String extension = extension(originalName);
        String contentType = normalizeContentType(file.getContentType());
        if (!IMAGE_EXTENSIONS.contains(extension) || !IMAGE_CONTENT_TYPES.contains(contentType)) {
            throw new BizException("头像仅支持 JPG、JPEG、PNG 格式", 415);
        }

        String actualContentType = detectImageContentType(file);
        if (!contentType.equals(actualContentType)) {
            throw new BizException("头像扩展名、Content-Type 与真实文件类型不一致", 415);
        }

        try (InputStream inputStream = file.getInputStream()) {
            BufferedImage image = ImageIO.read(inputStream);
            if (image == null) {
                throw new BizException("文件内容不是有效图片", 415);
            }
            long pixels = (long) image.getWidth() * image.getHeight();
            if (image.getWidth() > IMAGE_MAX_SIDE || image.getHeight() > IMAGE_MAX_SIDE
                    || pixels > IMAGE_MAX_PIXELS) {
                throw new BizException("头像图片尺寸过大，最大支持 4096×4096", 400);
            }
        } catch (BizException e) {
            throw e;
        } catch (IOException e) {
            throw new BizException("读取头像文件失败", 400);
        }

        // 使用图片 MIME 决定最终后缀，避免 jpg/png 扩展名与真实类型混用。
        String canonicalExtension = "image/png".equals(actualContentType) ? "png" : "jpg";
        return new ValidatedUpload(originalName, canonicalExtension, actualContentType);
    }

    public ValidatedUpload validateReport(MultipartFile file) {
        validateCommon(file, REPORT_MAX_BYTES, "体检报告");
        String originalName = safeOriginalName(file.getOriginalFilename());
        String extension = extension(originalName);
        String contentType = normalizeContentType(file.getContentType());
        if (!"pdf".equals(extension) || !"application/pdf".equals(contentType)) {
            throw new BizException("体检报告仅支持 PDF 格式", 415);
        }

        try (InputStream inputStream = file.getInputStream()) {
            byte[] header = inputStream.readNBytes(5);
            if (header.length != 5
                    || header[0] != '%'
                    || header[1] != 'P'
                    || header[2] != 'D'
                    || header[3] != 'F'
                    || header[4] != '-') {
                throw new BizException("文件内容不是有效 PDF", 415);
            }
        } catch (BizException e) {
            throw e;
        } catch (IOException e) {
            throw new BizException("读取体检报告失败", 400);
        }
        return new ValidatedUpload(originalName, "pdf", "application/pdf");
    }

    private void validateCommon(MultipartFile file, long maxBytes, String name) {
        if (file == null || file.isEmpty() || file.getSize() <= 0) {
            throw new BizException(name + "文件不能为空", 400);
        }
        if (file.getSize() > maxBytes) {
            throw new BizException(name + "文件大小超过限制", 413);
        }
    }

    /** 只保留文件名部分并移除控制字符，原文件名永远不会用于 OSS Object Key。 */
    private String safeOriginalName(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            throw new BizException("文件名不能为空", 400);
        }
        String normalized = originalFilename.replace('\\', '/');
        String name = normalized.substring(normalized.lastIndexOf('/') + 1)
                .replaceAll("[\\p{Cntrl}]", "_")
                .trim();
        if (name.isBlank() || name.length() > 255) {
            throw new BizException("文件名不合法", 400);
        }
        return name;
    }

    private String extension(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot <= 0 || dot == filename.length() - 1) {
            throw new BizException("文件缺少有效扩展名", 400);
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private String normalizeContentType(String contentType) {
        if (contentType == null) {
            return "";
        }
        return contentType.toLowerCase(Locale.ROOT).trim();
    }

    private String detectImageContentType(MultipartFile file) {
        try (InputStream inputStream = file.getInputStream()) {
            byte[] header = inputStream.readNBytes(8);
            if (header.length >= 3
                    && (header[0] & 0xFF) == 0xFF
                    && (header[1] & 0xFF) == 0xD8
                    && (header[2] & 0xFF) == 0xFF) {
                return "image/jpeg";
            }
            if (header.length == 8
                    && (header[0] & 0xFF) == 0x89
                    && header[1] == 'P'
                    && header[2] == 'N'
                    && header[3] == 'G'
                    && (header[4] & 0xFF) == 0x0D
                    && (header[5] & 0xFF) == 0x0A
                    && (header[6] & 0xFF) == 0x1A
                    && (header[7] & 0xFF) == 0x0A) {
                return "image/png";
            }
            throw new BizException("文件内容不是有效 JPG 或 PNG 图片", 415);
        } catch (BizException e) {
            throw e;
        } catch (IOException e) {
            throw new BizException("读取头像文件失败", 400);
        }
    }
}
