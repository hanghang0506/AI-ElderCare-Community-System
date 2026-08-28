package com.example.oldcaresys.service;

import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.entity.DTO.Login;
import com.example.oldcaresys.entity.DTO.TokenDTO;

import java.time.LocalDateTime;

public interface LoginService {
    User selectByPhone(String phone);
    boolean register(Login login);
    void saveRefreshToken(Long userId, String token, LocalDateTime expireTime);
    TokenDTO refresh(String refreshToken);
    void logout(String accessToken, String refreshToken);
    void sendEmailCode(String phone, String email);
    boolean resetPassword(String email, String code, String newPassword);
}
