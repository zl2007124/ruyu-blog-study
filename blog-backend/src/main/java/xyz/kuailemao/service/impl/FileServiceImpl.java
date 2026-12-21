package xyz.kuailemao.service.impl;


import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.StatObjectArgs;
import io.minio.http.Method;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.domain.vo.UploadVO;
import xyz.kuailemao.exceptions.BusinessException;
import xyz.kuailemao.service.FileService;
import xyz.kuailemao.utils.SecurityUtils;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Iterator;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class FileServiceImpl implements FileService {

    @Resource
    private SecurityUtils securityUtils;

    @Resource
    private MinioClient minioClient;

    @Value("${minio.bucketName}")
    private String bucketName;

    @Override
    public ResponseResult<UploadVO> uploadImage(MultipartFile file) {
        // 1. 基础校验
        Long userId = securityUtils.getCurrentUserId();
        if (userId == null) {
            return ResponseResult.failure("用户未登录");
        }
        if (file == null || file.isEmpty()) {
            return ResponseResult.failure("上传的文件为空");
        }
        if (file.getSize() > 5 * 1024 * 1024) {
            return ResponseResult.failure("上传的文件大小不能超过5M");
        }

        try {
            // 2. 读取文件真实内容，识别图片格式
            String[] typeInfo = detectImageType(file);
            if (typeInfo == null) {
                return ResponseResult.failure("上传的文件类型只能是 JPEG 或 PNG");
            }
            String contentType = typeInfo[0]; // image/jpeg 或 image/png
            String suffix = typeInfo[1];      // .jpg 或 .png

            // 3. 生成唯一文件名
            String objectName = userId + "/" + UUID.randomUUID() + suffix;

            // 4. 上传到 MinIO（try-with-resources 自动关流）
            try (InputStream inputStream = file.getInputStream()) {
                minioClient.putObject(
                        PutObjectArgs.builder()
                                .bucket(bucketName)
                                .object(objectName)
                                .stream(inputStream, file.getSize(), -1)
                                .contentType(contentType)
                                .build()
                );
            }

            // 5. 生成 1 小时有效的临时预览地址
            String previewUrl = createPreviewUrl(objectName);
            // 6. 封装返回对象
            UploadVO uploadVO = UploadVO.builder()
                    .objectName(objectName)
                    .previewUrl(previewUrl)
                    .build();
            return ResponseResult.success(uploadVO);

        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("图片上传或生成预览地址失败，异常类型为{}", e.getClass().getSimpleName());
            throw new BusinessException("图片上传失败");
        }
    }

    /**
     * 文件头只做初筛；还要限制像素尺寸并实际解码，不能相信请求中的文件类型。
     * @return 数组：[0]为 contentType，[1]为文件后缀；不支持的格式返回 null
     */
    private String[] detectImageType(MultipartFile file) throws IOException {
        byte[] header;
        try (InputStream is = file.getInputStream()) {
            header = is.readNBytes(8);
        }
        if (header.length < 8) {
            return null;
        }
        String[] typeInfo;
        // JPEG 文件头固定以 FF D8 FF 开头
        if ((header[0] & 0xFF) == 0xFF
                && (header[1] & 0xFF) == 0xD8
                && (header[2] & 0xFF) == 0xFF) {
            typeInfo = new String[]{"image/jpeg", ".jpg"};
        } else if (Arrays.equals(header, new byte[]{
                (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A})) {
            typeInfo = new String[]{"image/png", ".png"};
        } else {
            return null;
        }

        // 先看尺寸，再解码，防止压缩文件很小但展开后的图片过大。
        try (InputStream input = file.getInputStream();
             MemoryCacheImageInputStream imageInput = new MemoryCacheImageInputStream(input)) {

            Iterator<ImageReader> readers = ImageIO.getImageReaders(imageInput);
            if (!readers.hasNext()) {
                return null;
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(imageInput, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0 || width > 4096 || height > 4096) {
                    throw new BusinessException("图片宽高均不能超过4096像素");
                }
                BufferedImage image = reader.read(0);
                if (image == null) {
                    return null;
                }
                image.flush();
                return typeInfo;
            } finally {
                reader.dispose();
            }
        } catch (IOException e) {
            // 只有文件头、内容损坏等情况，不应上传到对象存储。
            return null;
        }
    }
    @Override
    public String createPreviewUrl(String objectName) {

        if (objectName == null || objectName.isBlank()) {
            return "";
        }

        try {
            return minioClient.getPresignedObjectUrl(
                    GetPresignedObjectUrlArgs.builder()
                            .bucket(bucketName)
                            .object(objectName)
                            .method(Method.GET)
                            .expiry(1, TimeUnit.HOURS)
                            .build()
            );

        } catch (Exception e) {
            log.error("生成图片预览地址失败，异常类型为{}", e.getClass().getSimpleName());
            throw new BusinessException("生成图片预览地址失败");
        }
    }

    @Override
    public void validateImageOwner(String objectName) {
        //没有图片允许继续
        if(objectName == null || objectName.isBlank()) {
            return;
        }
        Long userId = securityUtils.getCurrentUserId();
        if(userId == null)
            throw new BusinessException("用户未登录");
        String prefix = userId + "/";
        if (!objectName.startsWith(prefix)) {
            throw new BusinessException("无权限访问");
        }
        try {
            // 向 MinIO 查询文件信息，检查文件是否存在且可访问
            minioClient.statObject(
                    StatObjectArgs.builder()
                            .bucket(bucketName)
                            .object(objectName)
                            .build()
            );
        } catch (Exception e) {
            log.error("检查封面文件失败，异常类型为{}", e.getClass().getSimpleName());
            throw new BusinessException("封面图片不存在或暂时无法访问");
        }
    }
}
