package xyz.kuailemao.service;

import xyz.kuailemao.domain.DTO.RegisterDTO;
import xyz.kuailemao.domain.DTO.UserAvatarDTO;
import xyz.kuailemao.domain.DTO.UserPasswordDTO;
import xyz.kuailemao.domain.DTO.UserUpdateDTO;
import xyz.kuailemao.domain.entity.User;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.domain.vo.UserAccountVO;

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
    ResponseResult<Void> register(RegisterDTO registerDTO);

    ResponseResult<UserAccountVO> getUserById();

    ResponseResult<Void> updateUser(UserUpdateDTO userUpdateDTO);

    ResponseResult<Void> updateAvatar(UserAvatarDTO userAvatarDTO);

    ResponseResult<Void> changePassword(UserPasswordDTO userPasswordDTO);
}
