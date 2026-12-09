package xyz.kuailemao.domain.vo;


import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UploadVO {

    // 文件在桶中的唯一名称
    private String objectName;

    // 临时预览地址
    private String previewUrl;
}
