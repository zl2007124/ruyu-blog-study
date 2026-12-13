package xyz.kuailemao.domain.DTO;

import lombok.Data;

@Data
public class UserUpdateDTO {

    private String nickname;
    private String intro;
    private Integer gender;
}