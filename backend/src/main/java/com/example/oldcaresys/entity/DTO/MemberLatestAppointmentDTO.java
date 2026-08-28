package com.example.oldcaresys.entity.DTO;

import lombok.Data;

import java.time.LocalDate;

/** 最近一次预约的最小展示信息。 */
@Data
public class MemberLatestAppointmentDTO {
    private Long appointmentId;
    private String status;
    private LocalDate appointDate;
    private String timeRange;
    private String packageName;
}
