package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.entity.DTO.ValidatedUpload;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FileValidationServiceTest {

    private final FileValidationService validationService = new FileValidationService();

    @Test
    void acceptsRealPngAvatar() throws IOException {
        MockMultipartFile file = new MockMultipartFile(
                "file", "avatar.png", "image/png", imageBytes("png"));

        ValidatedUpload result = validationService.validateAvatar(file);

        assertEquals("png", result.extension());
        assertEquals("image/png", result.contentType());
    }

    @Test
    void rejectsImageWhenDeclaredTypeDoesNotMatchContent() throws IOException {
        MockMultipartFile file = new MockMultipartFile(
                "file", "avatar.jpg", "image/jpeg", imageBytes("png"));

        BizException exception = assertThrows(BizException.class,
                () -> validationService.validateAvatar(file));

        assertEquals(415, exception.getCode());
    }

    @Test
    void acceptsPdfWithValidHeader() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "report.pdf", "application/pdf", "%PDF-1.7\ncontent".getBytes());

        ValidatedUpload result = validationService.validateReport(file);

        assertEquals("pdf", result.extension());
    }

    @Test
    void rejectsFakePdf() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "report.pdf", "application/pdf", "not a pdf".getBytes());

        BizException exception = assertThrows(BizException.class,
                () -> validationService.validateReport(file));

        assertEquals(415, exception.getCode());
    }

    @Test
    void rejectsReportLargerThanTwentyMegabytesBeforeReadingContent() {
        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(false);
        when(file.getSize()).thenReturn(FileValidationService.REPORT_MAX_BYTES + 1);

        BizException exception = assertThrows(BizException.class,
                () -> validationService.validateReport(file));

        assertEquals(413, exception.getCode());
    }

    private byte[] imageBytes(String format) throws IOException {
        BufferedImage image = new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        ImageIO.write(image, format, outputStream);
        return outputStream.toByteArray();
    }
}
