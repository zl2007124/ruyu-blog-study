package xyz.kuailemao.controller;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import xyz.kuailemao.annotation.AccessLimit;
import xyz.kuailemao.domain.DTO.UserAvatarDTO;
import xyz.kuailemao.domain.DTO.UserPasswordDTO;
import xyz.kuailemao.domain.DTO.UserUpdateDTO;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.domain.vo.UserAccountVO;
import xyz.kuailemao.service.UserService;
@RestController
@RequestMapping("/user")
public class UserController {

    @Resource
    private UserService userService;


    @GetMapping("/auth/info")
    public ResponseResult<UserAccountVO> getUserById() {
        return userService.getUserById();
    }

    @PostMapping("/auth/update")
    public ResponseResult<Void> updateUser( @RequestBody @Valid UserUpdateDTO userUpdateDTO) {
        return userService.updateUser(userUpdateDTO);
    }

    @PostMapping("/auth/avatar")
    public ResponseResult<Void> updateAvatar(@RequestBody @Valid UserAvatarDTO userAvatarDTO) {
        return userService.updateAvatar(userAvatarDTO);
    }
    @PostMapping("/auth/password")
    @AccessLimit(seconds = 60,maxCount = 10)
    public ResponseResult<Void> changePassword(@RequestBody @Valid UserPasswordDTO userPasswordDTO) {
        return userService.changePassword(userPasswordDTO);
    }
}
