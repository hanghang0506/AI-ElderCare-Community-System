package com.example.oldcaresys.entity.DTO;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 管理端会员详情及必要业务摘要。 */
@Data
public class MemberDetailDTO {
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
    private LocalDateTime createTime;
    private FileAccessDTO avatar;
    private MemberHealthSummaryDTO health;
    private MemberAppointmentSummaryDTO appointments;
    private MemberLatestAppointmentDTO latestAppointment;
}
