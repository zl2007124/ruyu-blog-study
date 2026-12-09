package xyz.kuailemao.controller;


import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.domain.vo.UploadVO;
import xyz.kuailemao.service.FileService;

@RestController
@RequestMapping("/file")
public class FileController {
    @Resource
    private FileService fileService;

    @PostMapping("/upload")
    public ResponseResult<UploadVO> upload(@RequestParam("file") MultipartFile file) {

        return fileService.uploadImage(file);
    }

}
