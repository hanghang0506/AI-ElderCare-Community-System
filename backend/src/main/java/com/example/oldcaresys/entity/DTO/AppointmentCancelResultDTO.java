package com.example.oldcaresys.entity.DTO;

/** 取消预约和积分退还结果。 */
public record AppointmentCancelResultDTO(Long appointmentId, String status,
                                         Integer balanceAfter, Integer slotCurrentCount,
                                         boolean duplicate) { }
