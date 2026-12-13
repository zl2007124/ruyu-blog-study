package xyz.kuailemao.domain.DTO;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class UserUpdateDTO {

    @NotBlank(message="昵称不能为空")
    @Size(min=2,max=10,message="昵称长度在2到10个字符之间")
    private String nickname;
    @Size(max=100,message="个人简介长度在0到100个字符之间")
    private String intro;
    @NotNull(message = "性别不能为空")
    @Min(value = 0, message = "性别只能是0、1、2")
    @Max(value = 2, message = "性别只能是0、1、2")
    private Integer gender;
}