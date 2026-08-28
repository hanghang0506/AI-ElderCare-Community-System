package com.example.oldcaresys.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * 邮件发送服务：通过 QQ SMTP 发送找回密码验证码
 */
@Service
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String from;

    /** 发送找回密码验证码邮件 */
    public void sendCaptcha(String to, String code) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject("AI智能养老社区-找回密码验证码");
        message.setText("您的验证码是：" + code + "，5分钟内有效，请勿泄露给他人。");
        mailSender.send(message);
    }
}
