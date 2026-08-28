package com.example.oldcaresys.entity.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 会员取消预约参数。 */
public record CancelAppointmentDTO(@NotBlank @Size(max = 255) String reason) { }
