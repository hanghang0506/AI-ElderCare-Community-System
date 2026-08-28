package com.example.oldcaresys.entity.DTO;

import java.time.LocalDateTime;

/** 会员取消活动报名后的最新人数和取消时间。 */
public record ActivityCancellationResultDTO(Long registrationId, Long activityId,
                                            Integer currentParticipants, LocalDateTime cancelTime) {
}
