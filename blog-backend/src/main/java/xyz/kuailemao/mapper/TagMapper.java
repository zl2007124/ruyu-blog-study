package xyz.kuailemao.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import xyz.kuailemao.domain.entity.Tag;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface TagMapper extends BaseMapper<Tag> {
}
