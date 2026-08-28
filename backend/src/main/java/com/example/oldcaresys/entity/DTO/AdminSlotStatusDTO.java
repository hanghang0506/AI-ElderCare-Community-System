package com.example.oldcaresys.entity.DTO;

import jakarta.validation.constraints.NotBlank;

/** 管理端开放或关闭预约时段参数。 */
public record AdminSlotStatusDTO(@NotBlank String status) { }
