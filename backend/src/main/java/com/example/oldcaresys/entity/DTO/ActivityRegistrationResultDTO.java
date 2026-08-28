package com.example.oldcaresys.entity.DTO;

/** 活动报名结果。 */
public record ActivityRegistrationResultDTO(Long registrationId, Long activityId,
                                            Integer currentParticipants, boolean duplicate) {
}
