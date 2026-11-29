package xyz.kuailemao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import xyz.kuailemao.domain.entity.User;

/**
 * 用户 Mapper。
 * 基础 CRUD 由 MyBatis-Plus 的 BaseMapper 提供。
 *
 * TODO (Day 8)：自定义方法 —— 根据用户名查用户（登录用）
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {

    // TODO: 添加 selectByUsername(String username)
}
