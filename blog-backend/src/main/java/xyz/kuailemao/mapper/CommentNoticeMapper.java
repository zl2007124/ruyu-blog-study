package xyz.kuailemao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import xyz.kuailemao.domain.entity.CommentNotice;

@Mapper
public interface CommentNoticeMapper
        extends BaseMapper<CommentNotice> {
}