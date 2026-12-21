package xyz.kuailemao.service.impl;

import eu.bitwalker.useragentutils.UserAgent;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import xyz.kuailemao.domain.entity.LoginLog;
import xyz.kuailemao.mapper.LoginLogMapper;
import xyz.kuailemao.service.LoginLogService;

import java.util.Date;


@Slf4j
@Service
public class LoginLogServiceImpl implements LoginLogService {

    @Resource
    private LoginLogMapper loginLogMapper;

    @Resource
    private HttpServletRequest request;


    @Override
    public void recordLoginLog(String userName, int state, String message) {
        try {

            if (userName == null || userName.isBlank()) {
                userName = "未知用户";
            }

            String ip = request.getRemoteAddr();
            String browser = "未知";
            String os = "未知";

            String userAgent = request.getHeader("User-Agent");

            if (userAgent != null && !userAgent.isBlank()) {

                UserAgent agent = UserAgent.parseUserAgentString(userAgent);

                browser = agent.getBrowser().getName();

                os = agent.getOperatingSystem().getName();
            }

            String clientType = request.getHeader("X-Client-Type");

            int type = 2;

            if ("Frontend".equals(clientType)) {

                type = 0;

            } else if ("Backend".equals(clientType)) {

                type = 1;
            }
            LoginLog loginLog = new LoginLog();

            loginLog.setUserName(userName);
            loginLog.setIp(ip);
            loginLog.setBrowser(browser);
            loginLog.setOs(os);
            loginLog.setType(type);
            loginLog.setState(state);
            loginLog.setMessage(message);

            Date now = new Date();

            loginLog.setCreateTime(now);
            loginLog.setUpdateTime(now);
            loginLog.setIsDeleted(0);

            int rows = loginLogMapper.insert(loginLog);

            if (rows != 1) {
                log.warn("登录日志写入失败");
            }

        } catch (RuntimeException e) {

            log.warn("登录日志记录失败，异常类型为{}",
                    e.getClass().getSimpleName());
        }
    }
}

