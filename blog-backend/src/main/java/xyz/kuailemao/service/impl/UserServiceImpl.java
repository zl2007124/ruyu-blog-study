package xyz.kuailemao.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.BeanUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import xyz.kuailemao.domain.DTO.*;
import xyz.kuailemao.domain.entity.User;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.domain.vo.UserAccountVO;
import xyz.kuailemao.exceptions.BusinessException;
import xyz.kuailemao.mapper.UserMapper;
import xyz.kuailemao.service.EmailCodeService;
import xyz.kuailemao.service.FileService;
import xyz.kuailemao.service.LoginLogService;
import xyz.kuailemao.service.UserService;
import xyz.kuailemao.utils.JwtUtils;
import xyz.kuailemao.utils.SecurityUtils;

import java.util.Collections;
import java.util.Date;
import java.util.Locale;
@Service
public class UserServiceImpl implements UserService {

    @Resource
    private UserMapper userMapper;
    @Resource
    private PasswordEncoder passwordEncoder;
    @Resource
    private JwtUtils jwtUtils;
    @Resource
    private SecurityUtils securityUtils;
    @Resource
    private FileService fileService;
    @Resource
    private StringRedisTemplate stringRedisTemplate;
    @Resource
    private HttpServletRequest request;
    @Resource
    private EmailCodeService emailCodeService;
    @Resource
    private LoginLogService loginLogService;

    private User validatePasswordChange(UserPasswordDTO dto){

        Long userId = securityUtils.getCurrentUserId();
        if(userId == null)
            throw new RuntimeException("用户未登录");

        User user = userMapper.selectById(userId);
        if (user == null||!Integer.valueOf(0).equals(user.getIsDeleted())||!Integer.valueOf(0).equals(user.getIsDisable())) {
            throw new RuntimeException("用户不存在");
        }

        String oldPassword = dto.getOldPassword();
        String newPassword = dto.getNewPassword();
        String savedPassword = user.getPassword();

        boolean oldPasswordCorrect =
                passwordEncoder.matches(oldPassword, savedPassword);

        if (!oldPasswordCorrect) {
            throw new BusinessException("旧密码错误");
        }

        if (oldPassword.equals(newPassword)) {
            throw new BusinessException("新密码不能与旧密码相同");
        }


        return user;
    }
    @Override
    public ResponseResult<String> login(String username, String password) {
        QueryWrapper<User> condition = new QueryWrapper<>();
        condition.eq("username", username);
        condition.eq("is_deleted", 0);
        User user = userMapper.selectOne(condition);
        if (user == null) {
            loginLogService.recordLoginLog(
                    null,
                    1,
                    "用户名或密码错误"
            );
            return ResponseResult.failure("用户名或密码错误");
        }

        //存的是 BCrypt 处理后的密码值

        if (!passwordEncoder.matches(password, user.getPassword())) {
            loginLogService.recordLoginLog(
                    user.getUsername(),
                    1,
                    "用户名或密码错误"
            );
            return ResponseResult.failure("用户名或密码错误");
        }

        if (user.getIsDisable() == null || user.getIsDisable() != 0) {
            loginLogService.recordLoginLog(
                    user.getUsername(),
                    1,
                    "账号已被禁用"
            );
            return ResponseResult.failure("账号已被禁用");
        }

        String token = jwtUtils.createToken(
                user.getId(),
                user.getUsername(),
                user.getTokenVersion()
        );
        loginLogService.recordLoginLog(
                user.getUsername(),
                0,
                "登录成功"
        );
        return ResponseResult.success(token);
    }

    @Override
    public ResponseResult<Void> register(RegisterDTO registerDTO) {
        String address = registerDTO.getEmail().trim().toLowerCase(Locale.ROOT);
        String key = "auth:register:code:" + address;
        String code = registerDTO.getCode();
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("username", registerDTO.getUsername());
        Long count = userMapper.selectCount(queryWrapper);
        if (count > 0) {
            return ResponseResult.failure("用户名已存在");
        }
        queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("email", address);
        Long count1 = userMapper.selectCount(queryWrapper);
        if (count1 > 0) {
            return ResponseResult.failure("邮箱已存在");
        }
        String lua = """
        local savedCode = redis.call('GET', KEYS[1])
        if savedCode == ARGV[1] then
            return redis.call('DEL', KEYS[1])
        end
        return 0
        """;

        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptText(lua);
        script.setResultType(Long.class);

        Long result = stringRedisTemplate.execute(
                script,
                Collections.singletonList(key),
                code
        );

        if (!Long.valueOf(1L).equals(result)) {
            return ResponseResult.failure("验证码错误或已过期");
        }


        User newUser = new User();
        newUser.setUsername(registerDTO.getUsername());
        newUser.setPassword(passwordEncoder.encode(registerDTO.getPassword()));
        newUser.setEmail(address);
        newUser.setRegisterType(0);
        newUser.setCreateTime(new Date());
        newUser.setUpdateTime(new Date());
        newUser.setIsDeleted(0);
        newUser.setIsDisable(0);
        newUser.setAvatar("");
        newUser.setRegisterIp(request.getRemoteAddr());
        newUser.setLoginTime(new Date());
        int rows;
        try {
            rows = userMapper.insert(newUser);
        } catch (DuplicateKeyException e) {
            return ResponseResult.failure("用户名或邮箱已存在");
        }

        if (rows != 1) {
            return ResponseResult.failure("注册失败");
        }
        return ResponseResult.success();
    }

    @Override
    public ResponseResult<UserAccountVO> getUserById() {
        Long id =  securityUtils.getCurrentUserId();
        if (id == null) {
            return ResponseResult.failure("请先登录");
        }
        User user = userMapper.selectById(id);
        if (user == null
                || !Integer.valueOf(0).equals(user.getIsDeleted())
                || !Integer.valueOf(0).equals(user.getIsDisable())) {

            return ResponseResult.failure("用户不存在或不可用");
        }
        UserAccountVO vo = new UserAccountVO();
        BeanUtils.copyProperties(user, vo);
        String avatar = user.getAvatar();
        if(avatar == null || avatar.isBlank())
            vo.setAvatar("");
        else if(avatar.startsWith("http://") || avatar.startsWith("https://"))
            vo.setAvatar(avatar);
        else
            vo.setAvatar(fileService.createPreviewUrl(avatar));
        return ResponseResult.success(vo);
    }

    @Override
    public ResponseResult<Void> updateUser(UserUpdateDTO userUpdateDTO) {
        Long id =  securityUtils.getCurrentUserId();
        if (id == null) {
            return ResponseResult.failure("请先登录");
        }
        User user = userMapper.selectById(id);
        if (user == null) {
            return ResponseResult.failure("用户不存在");
        }
        UpdateWrapper<User> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq("id", id);
        updateWrapper.eq("is_deleted",0);
        updateWrapper.eq("is_disable",0);

        updateWrapper.set("nickname", userUpdateDTO.getNickname());
        updateWrapper.set("intro", userUpdateDTO.getIntro());
        updateWrapper.set("gender", userUpdateDTO.getGender());
        updateWrapper.set("update_time", new Date());

        int row = userMapper.update(null, updateWrapper);
        if (row == 0) {
            return ResponseResult.failure("更新失败");
        }

        return ResponseResult.success();
    }

    @Override
    public ResponseResult<Void> updateAvatar(UserAvatarDTO userAvatarDTO) {

      Long id = securityUtils.getCurrentUserId();
      if (id == null) {
          return ResponseResult.failure("请先登录");
      }
        fileService.validateImageOwner(userAvatarDTO.getObjectName());
        UpdateWrapper<User> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq("id", id);
        updateWrapper.eq("is_deleted", 0);
        updateWrapper.eq("is_disable", 0);
        updateWrapper.set("avatar", userAvatarDTO.getObjectName());
        updateWrapper.set("update_time", new Date());
        int row = userMapper.update(null, updateWrapper);
        if (row == 0) {
            return ResponseResult.failure("更新失败");
        }
        return ResponseResult.success();
    }

    @Override
    public ResponseResult<Void> changePassword(UserPasswordDTO userPasswordDTO) {
        User user = validatePasswordChange(userPasswordDTO);
        String newPassword = userPasswordDTO.getNewPassword();
        String newPasswordHash = passwordEncoder.encode(newPassword);
        UpdateWrapper<User> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq("id", user.getId());
        updateWrapper.eq("is_deleted", 0);
        updateWrapper.eq("is_disable", 0);
        updateWrapper.eq("password", user.getPassword());
        updateWrapper.eq("token_version", user.getTokenVersion());
        updateWrapper.set("password", newPasswordHash);
        updateWrapper.set("token_version", user.getTokenVersion() + 1);
        updateWrapper.set("update_time", new Date());
        int row = userMapper.update(null, updateWrapper);
        if (row != 1) {
            return ResponseResult.failure("更新失败");
        }
        return ResponseResult.success();
    }

    @Override
    public ResponseResult<Void> resetPassword(ResetPasswordDTO dto) {
        String address = dto.getEmail().trim().toLowerCase(Locale.ROOT);
        QueryWrapper<User> condition = new QueryWrapper<>();
        condition.eq("email", address);
        condition.eq("is_deleted", 0);
        condition.eq("is_disable", 0);

        User user = userMapper.selectOne(condition);

        if(user == null){
            throw new BusinessException(
                    "验证码错误或已过期，请检查或重新获取");
        }

        emailCodeService.consumeResetCode(address, dto.getCode());

        String newPassword = dto.getNewPassword();
        String newPasswordHash = passwordEncoder.encode(newPassword);

        UpdateWrapper<User> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq("id", user.getId());
        updateWrapper.eq("is_deleted", 0);
        updateWrapper.eq("is_disable", 0);
        updateWrapper.eq("password", user.getPassword());
        updateWrapper.eq("email",address);
        updateWrapper.eq("token_version", user.getTokenVersion());
        updateWrapper.set("password", newPasswordHash);
        updateWrapper.set("token_version", user.getTokenVersion() + 1);
        updateWrapper.set("update_time", new Date());
        int row = userMapper.update(null, updateWrapper);
        if (row != 1) {
            return ResponseResult.failure("更新失败");
        }
        return ResponseResult.success();
    }
}
