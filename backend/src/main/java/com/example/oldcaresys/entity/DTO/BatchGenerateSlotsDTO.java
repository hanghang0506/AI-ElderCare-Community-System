package com.example.oldcaresys.entity.DTO;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

/** 管理端批量生成预约时段参数。 */
public record BatchGenerateSlotsDTO(
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,
        @NotEmpty @Size(max = 20) List<@Valid AppointmentTimeRangeDTO> timeRanges,
        @NotNull @Min(1) @Max(10000) Integer maxCount) { }
