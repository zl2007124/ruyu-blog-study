package xyz.kuailemao.domain.DTO;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UserAvatarDTO {

    @NotBlank(message = "头像地址不能为空")
    @Size(max = 255, message = "头像文件名过长")
    private String objectName;
}
