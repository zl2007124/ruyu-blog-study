package xyz.kuailemao.controller;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import xyz.kuailemao.domain.DTO.LoginDTO;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.service.UserService;

import java.util.Map;

/**
 * 认证接口（Day 6 实现）。
 */
@RestController
@RequestMapping("/auth")
public class AuthController {


    @Resource
    private UserService userService;
    /**
     * 登录
     * 请求体：{ "username": "xxx", "password": "xxx" }
     */
    @PostMapping("/login")
    public ResponseResult<String> login(@RequestBody @Valid LoginDTO loginDTO) {


        return userService.login(loginDTO.getUsername(), loginDTO.getPassword());
    }

    /**
     * 注册
     */
    @PostMapping("/register")
    public ResponseResult<Void> register(@RequestBody Map<String, String> body) {
        // TODO: Day 6 实现 —— 调用 UserService.register
        throw new UnsupportedOperationException("TODO: Day 6 实现 register 接口");
    }
}
