package xyz.kuailemao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import xyz.kuailemao.domain.entity.LoginLog;

@Mapper
public interface LoginLogMapper extends BaseMapper<LoginLog> {
}