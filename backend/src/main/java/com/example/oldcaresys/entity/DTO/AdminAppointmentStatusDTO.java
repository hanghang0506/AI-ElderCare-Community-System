package com.example.oldcaresys.entity.DTO;

import jakarta.validation.constraints.NotBlank;

/** 管理端预约状态修改参数。 */
public record AdminAppointmentStatusDTO(@NotBlank String status) { }
