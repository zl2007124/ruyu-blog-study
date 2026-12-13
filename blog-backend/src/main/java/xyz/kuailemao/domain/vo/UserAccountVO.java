package xyz.kuailemao.domain.vo;


import lombok.Data;

@Data
public class UserAccountVO {

    private Long id;
    private String username;
    private String nickname;
    private String avatar;
    private String intro;
    private String email;
    private Integer gender;



}

