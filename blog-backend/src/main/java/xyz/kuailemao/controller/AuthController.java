package xyz.kuailemao.controller;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import xyz.kuailemao.annotation.AccessLimit;
import xyz.kuailemao.domain.DTO.EmailCodeDTO;
import xyz.kuailemao.domain.DTO.LoginDTO;
import xyz.kuailemao.domain.DTO.RegisterDTO;
import xyz.kuailemao.domain.DTO.ResetPasswordDTO;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.domain.vo.UserAccountVO;
import xyz.kuailemao.service.EmailCodeService;
import xyz.kuailemao.service.TokenBlacklistService;
import xyz.kuailemao.service.UserService;

import javax.xml.transform.Result;
import java.util.Map;

/**
 * 认证接口（Day 6 实现）。
 */
@RestController
@RequestMapping("/auth")
public class AuthController {


    @Resource
    private UserService userService;
    @Resource
    private EmailCodeService emailCodeService;
    @Resource
    private TokenBlacklistService tokenBlacklistService;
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
    public ResponseResult<Void> register(@RequestBody @Valid RegisterDTO registerDTO) {
        return userService.register(registerDTO);
    }

    @PostMapping("/email/code")
    @AccessLimit(seconds = 60, maxCount = 1)
    public ResponseResult<Void> sendEmailCode(@RequestBody @Valid EmailCodeDTO emailCodeDTO) {
        emailCodeService.sendRegisterCode(emailCodeDTO.getEmail());
        return ResponseResult.success();
    }
    //登出
    @PostMapping("/logout")
    public ResponseResult<Void> logout(@RequestHeader("Authorization") String authorization) {
        if (!authorization.startsWith("Bearer ")) {
            return ResponseResult.failure("登录凭证格式错误");
        }

        String token = authorization.substring(7).trim();

        if (token.isBlank()) {
            return ResponseResult.failure("登录凭证不能为空");
        }

        tokenBlacklistService.revoke(token);
            return ResponseResult.success();
    }

    @PostMapping("/password/code")
    @AccessLimit(seconds =60,maxCount = 5)
    public ResponseResult<Void> sendPasswordCode(@RequestBody @Valid EmailCodeDTO emailCodeDTO) {
        emailCodeService.sendResetCode(emailCodeDTO.getEmail());
        return ResponseResult.<Void>success(
                null,
                "如果该邮箱可用于找回密码，验证码将发送，请稍后查看"
        );
    }
    @PostMapping("/password/reset")
    @AccessLimit(seconds = 60, maxCount = 5)
    public ResponseResult<Void> resetPassword(
            @RequestBody @Valid ResetPasswordDTO dto) {

        return userService.resetPassword(dto);
    }
}
