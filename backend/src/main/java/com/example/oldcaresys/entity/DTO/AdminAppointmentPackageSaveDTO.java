package com.example.oldcaresys.entity.DTO;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** 管理端新增/修改体检套餐参数。 */
public record AdminAppointmentPackageSaveDTO(
        @NotBlank @Size(max = 100) String name,
        @Size(max = 500) String coverUrl,
        @Size(max = 5000) String description,
        @NotNull @Min(1) @Max(1_000_000) Integer price,
        @Size(max = 500) String suitablePeople,
        @NotEmpty @Size(max = 100) List<@NotBlank @Size(max = 100) String> items,
        @NotBlank String status) { }
