package xyz.kuailemao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import xyz.kuailemao.domain.entity.Favorite;

@Mapper
public interface FavoriteMapper extends BaseMapper<Favorite> {
}