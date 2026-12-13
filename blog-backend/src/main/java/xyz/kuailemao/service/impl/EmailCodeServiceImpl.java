package xyz.kuailemao.service.impl;

import org.springframework.mail.MailException;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import jakarta.annotation.Resource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import xyz.kuailemao.domain.entity.User;
import xyz.kuailemao.exceptions.BusinessException;
import xyz.kuailemao.mapper.UserMapper;
import xyz.kuailemao.service.EmailCodeService;
import xyz.kuailemao.service.MailService;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.Locale;


@Service
public class EmailCodeServiceImpl implements EmailCodeService {

    private final SecureRandom random = new SecureRandom();

    @Resource
    UserMapper userMapper;

    @Resource
    StringRedisTemplate stringRedisTemplate;

    @Resource
    MailService mailService;

    @Override
    public void sendRegisterCode(String email) {
    String address = email.trim().toLowerCase(Locale.ROOT);
        if (address.endsWith(".invalid")) {
            throw new BusinessException("请填写可接收邮件的邮箱");
        }
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("email", address);
        User user = userMapper.selectOne(queryWrapper);
        if (user != null) {
            throw new BusinessException("该邮箱已注册");
        }
        String cooldownKey = "auth:register:cooldown:" + address;
        Boolean onCooldown = stringRedisTemplate.opsForValue().setIfAbsent(cooldownKey, "1", Duration.ofSeconds(60));
        if (!Boolean.TRUE.equals(onCooldown)) {
            throw new BusinessException("请等待60秒后再试");
        }
        String code = String.format(Locale.ROOT, "%06d", random.nextInt(1000000));

        try {
            mailService.sendRegisterCode(address, code);
        } catch (MailException e) {
            throw new BusinessException("验证码发送失败，请稍后再试");
        }

        stringRedisTemplate.opsForValue().set("auth:register:code:" + address, code, Duration.ofMinutes(5));

    }
}
