package xyz.kuailemao.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import jakarta.annotation.Resource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import xyz.kuailemao.domain.entity.User;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.mapper.UserMapper;
import xyz.kuailemao.service.UserService;
import xyz.kuailemao.utils.JwtUtils;

/**
 * 用户服务实现（Day 6~8 实现，核心）。
 *
 * 登录流程（照着这个思路实现）：
 * 1. 用 Mapper 按用户名查用户
 * 2. 用 PasswordEncoder.matches() 校验密码（BCrypt）
 * 3. 查该用户的角色（RoleMapper.selectRolesByUserId）和权限（PermissionMapper）
 * 4. 用 JwtUtils 生成 token 返回
 */
@Service
public class UserServiceImpl implements UserService {

    @Resource
    private UserMapper userMapper;
    @Resource
    private PasswordEncoder passwordEncoder;
    @Resource
    private JwtUtils jwtUtils;
    @Override
    public ResponseResult<String> login(String username, String password) {
        QueryWrapper<User> condition = new QueryWrapper<>();
        condition.eq("username", username);
        condition.eq("is_deleted", 0);
        User user = userMapper.selectOne(condition);
        if (user == null) {
            return ResponseResult.failure("用户名或密码错误");
        }
        //存的是 BCrypt 处理后的密码值
        if (!passwordEncoder.matches(password, user.getPassword())) {
            return ResponseResult.failure("用户名或密码错误");
        }

        if (user.getIsDisable() == null || user.getIsDisable() != 0) {
            return ResponseResult.failure("账号已被禁用");
        }

        String token = jwtUtils.createToken(
                user.getId(),
                user.getUsername()
        );

        return ResponseResult.success(token);
    }

    @Override
    public ResponseResult<Void> register(String username, String password, String email) {
        // TODO: Day 6 实现注册（注意密码要 BCrypt 加密后存库，检查用户名/邮箱是否重复）
        throw new UnsupportedOperationException("TODO: Day 6 实现 register");
    }
}
