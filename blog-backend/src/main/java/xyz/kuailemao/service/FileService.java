package xyz.kuailemao.service;

import org.springframework.web.multipart.MultipartFile;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.domain.vo.UploadVO;


public interface FileService {

    ResponseResult<UploadVO> uploadImage(MultipartFile file);

    String createPreviewUrl(String objectName);

    void validateImageOwner(String objectName);
}
