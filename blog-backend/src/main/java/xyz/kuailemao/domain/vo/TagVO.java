package xyz.kuailemao.domain.vo;

import lombok.Data;
import java.util.Date;

@Data
public class TagVO {
    private Long id;
    private String tagName;
    private Long articleCount;
    private Date createTime;
    private Date updateTime;
}
