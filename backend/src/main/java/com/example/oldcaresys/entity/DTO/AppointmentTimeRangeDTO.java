package com.example.oldcaresys.entity.DTO;

import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;

/** 批量生成时段中的一段起止时间。 */
public record AppointmentTimeRangeDTO(@NotNull LocalTime startTime, @NotNull LocalTime endTime) { }
