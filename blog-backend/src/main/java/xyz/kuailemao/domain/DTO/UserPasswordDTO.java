package xyz.kuailemao.domain.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;


@Data
public class UserPasswordDTO {

    @NotBlank(message = "旧密码不能为空")
    @Size(max = 100, message = "旧密码过长")
    private String oldPassword;

    @NotBlank(message = "新密码不能为空")
    @Size(min = 8, max = 20, message = "新密码须为8至20个字符")
    private String newPassword;

}
