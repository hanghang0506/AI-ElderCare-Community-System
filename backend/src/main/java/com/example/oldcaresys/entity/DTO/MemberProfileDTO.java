package com.example.oldcaresys.entity.DTO;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/** 个人中心资料；账号、积分和等级只读。 */
@Data
public class MemberProfileDTO {
    private Long id;
    private String phone;
    private String email;
    private String realName;
    private String gender;
    private LocalDate birthDate;
    private BigDecimal height;
    private String emergencyContact;
    private String memberLevel;
    private Integer points;
    private String status;
    private FileAccessDTO avatar;
}
