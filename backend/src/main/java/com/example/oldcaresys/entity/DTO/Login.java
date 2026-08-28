package com.example.oldcaresys.entity.DTO;

import com.example.oldcaresys.entity.User;
import lombok.Data;

@Data
public class Login extends User {
    private String loginMsg;
    private String captchaId;
    private String captcha;
}
