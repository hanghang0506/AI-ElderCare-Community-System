package com.example.oldcaresys.entity.DTO;

import jakarta.validation.constraints.NotBlank;

/** 管理员推进活动状态。 */
public record AdminActivityStatusDTO(@NotBlank(message = "活动状态不能为空") String status) {
}
