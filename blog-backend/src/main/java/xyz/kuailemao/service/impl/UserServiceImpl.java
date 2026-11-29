package xyz.kuailemao.service.impl;

import org.springframework.stereotype.Service;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.service.UserService;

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

    @Override
    public ResponseResult<String> login(String username, String password) {
        // TODO: Day 6 实现登录
        throw new UnsupportedOperationException("TODO: Day 6 实现 login");
    }

    @Override
    public ResponseResult<Void> register(String username, String password, String email) {
        // TODO: Day 6 实现注册（注意密码要 BCrypt 加密后存库，检查用户名/邮箱是否重复）
        throw new UnsupportedOperationException("TODO: Day 6 实现 register");
    }
}
