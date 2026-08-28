package com.example.oldcaresys.entity.DTO;

import java.time.LocalDateTime;

/** 签到结果；pointsDuplicate=true 表示幂等重试，没有再次发放积分。 */
public record ActivityCheckInResultDTO(Long registrationId, Long activityId,
                                       LocalDateTime checkInTime, Long ledgerId,
                                       Integer balanceAfter, boolean pointsDuplicate) {
}
