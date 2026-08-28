package com.example.oldcaresys.entity.DTO;

import jakarta.validation.constraints.NotBlank;

/** 套餐启用/停用参数。 */
public record AdminPackageStatusDTO(@NotBlank String status) { }
