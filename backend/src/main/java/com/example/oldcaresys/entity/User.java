package com.example.oldcaresys.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 用户表
 */
@Data
public class User {
    /** 用户 ID */
    private Long id;
    /** 手机号 */
    private String phone;
    /** 邮箱（用于找回密码） */
    private String email;
    /** 密码（Jasypt StrongPasswordEncryptor 加密） */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;
    /** 真实姓名 */
    private String realName;
    /** 性别 */
    private String gender;
    /** 出生日期 */
    private LocalDate birthDate;
    /** 身高（cm），用于计算 BMI */
    private BigDecimal height;
    /** 体重（kg），用于计算 BMI */
    private BigDecimal weight;
    /** 头像 OSS Object Key（访问时动态生成短期签名 URL） */
    private String avatar;
    /** 紧急联系人电话 */
    private String emergencyContact;
    /** 会员等级：NORMAL/SILVER/GOLD/PLATINUM/DIAMOND */
    private String memberLevel;
    /** 积分 */
    private Integer points;
    /** 状态：ENABLED/DISABLED */
    private String status;
    /** 角色：MEMBER/ADMIN */
    private String role;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 更新时间 */
    private LocalDateTime updateTime;
    /** 逻辑删除：0 未删除/1 已删除 */
    private Integer deleted;
}
