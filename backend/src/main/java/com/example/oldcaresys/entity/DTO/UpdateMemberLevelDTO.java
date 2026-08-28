package com.example.oldcaresys.entity.DTO;

import jakarta.validation.constraints.NotBlank;

/** 管理员调整会员等级。 */
public record UpdateMemberLevelDTO(
        @NotBlank(message = "会员等级不能为空") String memberLevel) {
}
