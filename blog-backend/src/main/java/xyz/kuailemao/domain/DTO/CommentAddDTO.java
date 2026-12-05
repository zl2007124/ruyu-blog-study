package xyz.kuailemao.domain.DTO;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Data;

@Data
public class CommentAddDTO {
    @NotNull(message = "文章编号不能为空")
    @Positive(message = "文章编号必须为正整数")
    private Long articleId;
    @NotBlank(message = "评论内容不能为空")
    @Size(max = 500 , message = "评论不能超过500个字符")
    private String content;
}
