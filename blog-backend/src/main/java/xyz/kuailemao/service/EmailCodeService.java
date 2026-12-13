package xyz.kuailemao.service;


import org.springframework.stereotype.Service;

public interface EmailCodeService {
    void sendRegisterCode(String email);
}
