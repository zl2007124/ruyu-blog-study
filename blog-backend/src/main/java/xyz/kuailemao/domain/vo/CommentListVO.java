package xyz.kuailemao.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.util.Date;

@Data
@Builder
public class CommentListVO {

    private Long id;

    private Long articleId;

    private String commentContent;

    private String nickname;

    private String avatar;

    private Date createTime;

}
