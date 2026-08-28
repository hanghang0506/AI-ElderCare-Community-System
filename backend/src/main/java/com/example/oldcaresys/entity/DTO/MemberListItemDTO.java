package com.example.oldcaresys.entity.DTO;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 会员列表项；刻意不包含密码、逻辑删除和 OSS Object Key。 */
@Data
public class MemberListItemDTO {
    private Long id;
    private String phone;
    private String email;
    private String realName;
    private String gender;
    private LocalDate birthDate;
    private String memberLevel;
    private Integer points;
    private String status;
    private LocalDateTime createTime;
}
