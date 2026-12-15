package xyz.kuailemao.service;

import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class MailService {

    @Resource
    private JavaMailSender javaMailSender;

    @Value("${spring.mail.username}")
    private String from;

    public void sendCommentNotice(String recipient, String articleTitle, String content)
    {
        // 避免其他调用方绕过消费者检查，向学习占位地址尝试投递。
        if (recipient == null || recipient.isBlank()
                || recipient.trim().toLowerCase(java.util.Locale.ROOT).endsWith(".invalid")) {
            throw new IllegalArgumentException("收件邮箱为空或是学习占位地址，禁止投递");
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(recipient);
        message.setSubject("你的博客收到新的评论");
        message.setText("文章：" + articleTitle + "\n\n收到新评论：\n" + content);
        javaMailSender.send(message);
    }
    public void sendRegisterCode(String recipient, String code)
    {
        if(recipient == null || recipient.isBlank()
                || recipient.trim().toLowerCase(java.util.Locale.ROOT).endsWith(".invalid"))
            throw new IllegalArgumentException("收件邮箱为空或是学习占位地址，禁止投递");
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(recipient);
        message.setSubject("你的博客注册验证码");
        message.setText("你的注册验证码是：" + code + "\n\n有效期为5分钟，请勿泄露给他人。");
        javaMailSender.send(message);
    }
    /*
    * 找回密码*/
    public void sendResetCode(String recipient, String code){
        if(recipient == null || recipient.isBlank()
                || recipient.trim().toLowerCase(java.util.Locale.ROOT).endsWith(".invalid"))
            throw new IllegalArgumentException("收件邮箱为空");

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(recipient);
        message.setSubject("你的博客找回密码验证码");
        message.setText("你的找回密码验证码是：" + code + "\n\n有效期为5分钟，请勿泄露给他人。");
        javaMailSender.send(message);
    }

}
