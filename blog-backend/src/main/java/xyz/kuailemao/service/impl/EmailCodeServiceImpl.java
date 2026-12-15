package xyz.kuailemao.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.script.DefaultRedisScript;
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
import java.util.Arrays;
import java.util.Locale;


@Slf4j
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
        Long count = userMapper.selectCount(queryWrapper);
        if (count > 0) {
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

    @Override
    public void sendResetCode(String email) {

        String address = email.trim().toLowerCase(Locale.ROOT);
        if(address.endsWith(".invalid"))
         return;
        String cooldownKey = "auth:reset:cooldown:" + address;

        Boolean acquired = stringRedisTemplate.opsForValue()
                .setIfAbsent(cooldownKey, "1", Duration.ofSeconds(60));

        if (!Boolean.TRUE.equals(acquired)) {
            return;
        }
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("email", address);
        queryWrapper.eq("is_deleted", 0);
        queryWrapper.eq("is_disable", 0);
        Long count = userMapper.selectCount(queryWrapper);
        if (count == 0) {
          return;
        }
        String code =
                String.format(Locale.ROOT, "%06d", random.nextInt(1000000));

        try {
            mailService.sendResetCode(address, code);
        } catch (MailException e) {
            log.warn("找回密码邮件发送失败，异常类型：{}",
                    e.getClass().getSimpleName());
            return;
        }
        String codeKey = "auth:reset:code:" + address;
        String attemptsKey = "auth:reset:attempts" + address;

        String lua = """
            redis.call('SET', KEYS[1], ARGV[1], 'EX', 300)
            redis.call('DEL', KEYS[2])
            return 1
            """;

        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptText(lua);
        script.setResultType(Long.class);

        stringRedisTemplate.execute(
                script,
                Arrays.asList(codeKey, attemptsKey),
                code
        );
    }

    @Override
    public void consumeResetCode(String email, String code) {

        String address = email.trim().toLowerCase(Locale.ROOT);

        String codeKey = "auth:reset:code:" + address;
        String attemptsKey = "auth:reset:attempts" + address;

        String lua = """
            local savedCode = redis.call('GET', KEYS[1])

            if not savedCode then
                return 0
            end

            if savedCode == ARGV[1] then
                redis.call('DEL', KEYS[1], KEYS[2])
                return 1
            end

            local attempts = redis.call('INCR', KEYS[2])
            local ttl = redis.call('PTTL', KEYS[1])

            if ttl > 0 then
                redis.call('PEXPIRE', KEYS[2], ttl)
            end

            if attempts >= 5 then
                redis.call('DEL', KEYS[1], KEYS[2])
            end

            return 0
            """;

        DefaultRedisScript<Long> script = new DefaultRedisScript<>(lua, Long.class);

        Long result = stringRedisTemplate.execute(
                script,
                Arrays.asList(codeKey, attemptsKey),
                code
        );

        if (!Long.valueOf(1L).equals(result)) {
            throw new BusinessException("验证码错误或已过期，请检查或重新获取");
        }

    }
}
