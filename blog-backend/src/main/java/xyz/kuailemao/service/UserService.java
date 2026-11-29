package xyz.kuailemao.service;

import xyz.kuailemao.domain.response.ResponseResult;

/**
 * 用户服务接口（Day 6~8 实现）。
 */
public interface UserService {

    /**
     * 登录：校验用户名密码，成功后返回 JWT token
     */
    ResponseResult<String> login(String username, String password);

    /**
     * 注册
     */
    ResponseResult<Void> register(String username, String password, String email);

    /**
     * 根据用户 id 查询用户信息
     */
    // TODO: User getUserById(Long id)
}
