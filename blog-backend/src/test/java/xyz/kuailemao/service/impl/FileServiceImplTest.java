package xyz.kuailemao.service.impl;

import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.domain.vo.UploadVO;
import xyz.kuailemao.exceptions.BusinessException;
import xyz.kuailemao.utils.SecurityUtils;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith({MockitoExtension.class, OutputCaptureExtension.class})
class FileServiceImplTest {

    @Mock
    private SecurityUtils securityUtils;
    @Mock
    private MinioClient minioClient;
    @InjectMocks
    private FileServiceImpl service;

    private void loggedIn() {
        when(securityUtils.getCurrentUserId()).thenReturn(123L);
        ReflectionTestUtils.setField(service, "bucketName", "blog");
    }

    private byte[] image(String format, int width, int height) throws Exception {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            assertTrue(ImageIO.write(image, format, bytes));
            return bytes.toByteArray();
        } finally {
            image.flush();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"png", "jpg"})
    void acceptsRealImagesWithoutTrustingFilenameOrRequestType(String format) throws Exception {
        loggedIn();
        when(minioClient.getPresignedObjectUrl(any())).thenReturn("http://localhost/preview");
        MockMultipartFile file = new MockMultipartFile(
                "file", "untrusted.exe", "application/octet-stream", image(format, 2, 2));

        ResponseResult<UploadVO> response = service.uploadImage(file);

        assertEquals(200, response.getCode());
        assertTrue(response.getData().getObjectName().startsWith("123/"));
        assertTrue(response.getData().getObjectName().endsWith("." + format));
        assertEquals("http://localhost/preview", response.getData().getPreviewUrl());
        ArgumentCaptor<PutObjectArgs> args = ArgumentCaptor.forClass(PutObjectArgs.class);
        verify(minioClient).putObject(args.capture());
        assertEquals("blog", args.getValue().bucket());
        assertEquals(response.getData().getObjectName(), args.getValue().object());
    }

    @Test
    void rejectsAnonymousUpload() {
        ResponseResult<UploadVO> result = service.uploadImage(null);
        assertNotEquals(200, result.getCode());
        verifyNoInteractions(minioClient);
    }

    @Test
    void rejectsEmptyFile() {
        loggedIn();
        assertNotEquals(200, service.uploadImage(new MockMultipartFile("file", new byte[0])).getCode());
        verifyNoInteractions(minioClient);
    }

    @Test
    void rejectsFileLargerThanFiveMegabytes() {
        loggedIn();
        MockMultipartFile file = new MockMultipartFile("file", new byte[5 * 1024 * 1024 + 1]);
        assertNotEquals(200, service.uploadImage(file).getCode());
        verifyNoInteractions(minioClient);
    }

    @Test
    void rejectsTextRenamedAsPng() {
        loggedIn();
        MockMultipartFile file = new MockMultipartFile("file", "fake.png", "image/png",
                "this is not an image".getBytes(StandardCharsets.UTF_8));
        assertNotEquals(200, service.uploadImage(file).getCode());
        verifyNoInteractions(minioClient);
    }

    @ParameterizedTest
    @ValueSource(strings = {"png", "jpg"})
    void rejectsForgedHeadersWithoutDecodableImage(String format) {
        loggedIn();
        byte[] bytes = "png".equals(format)
                ? new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0}
                : new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0, 0, 0, 0, 0};
        assertNotEquals(200, service.uploadImage(new MockMultipartFile("file", bytes)).getCode());
        verifyNoInteractions(minioClient);
    }

    @Test
    void rejectsExcessiveDimensionsBeforeUpload() throws Exception {
        loggedIn();
        byte[] bytes = image("png", 4097, 1);
        BusinessException error = assertThrows(BusinessException.class,
                () -> service.uploadImage(new MockMultipartFile("file", bytes)));
        assertTrue(error.getMessage().contains("4096"));
        verifyNoInteractions(minioClient);
    }

    @Test
    void reportsPresignFailureInsteadOfReturningSuccess(CapturedOutput output) throws Exception {
        loggedIn();
        when(minioClient.getPresignedObjectUrl(any())).thenThrow(new IllegalStateException("signature=private-marker"));
        byte[] bytes = image("png", 2, 2);
        BusinessException error = assertThrows(BusinessException.class,
                () -> service.uploadImage(new MockMultipartFile("file", bytes)));
        assertEquals("生成图片预览地址失败", error.getMessage());
        assertFalse(output.getAll().contains("private-marker"));
    }

    @Test
    void uploadAndCoverFailuresHideStorageDetails(CapturedOutput output) throws Exception {
        loggedIn();
        when(minioClient.putObject(any())).thenThrow(new IllegalStateException("signature=private-marker"));
        when(minioClient.statObject(any())).thenThrow(new IllegalStateException("key=private-marker"));
        byte[] bytes = image("png", 2, 2);
        assertThrows(BusinessException.class,
                () -> service.uploadImage(new MockMultipartFile("file", bytes)));
        assertThrows(BusinessException.class, () -> service.validateImageOwner("123/private-marker.png"));
        assertTrue(output.getAll().contains("IllegalStateException"));
        assertFalse(output.getAll().contains("private-marker"));
    }
}
