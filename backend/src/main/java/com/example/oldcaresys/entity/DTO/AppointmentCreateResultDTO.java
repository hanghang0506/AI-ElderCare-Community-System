package com.example.oldcaresys.entity.DTO;

/** 创建预约结果。 */
public record AppointmentCreateResultDTO(Long appointmentId, String status, Integer pointsCost,
                                         Integer balanceAfter, Integer slotCurrentCount,
                                         boolean duplicate) { }
