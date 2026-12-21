package xyz.kuailemao.service;

public interface LoginLogService {
    /*
    * 记录登录日志*/
    void recordLoginLog(String userName , int state , String message);
}
