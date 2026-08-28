package com.example.oldcaresys.entity.DTO;

import java.time.LocalDateTime;

/** 当前会员在某活动中的报名和签到状态；registered=false 表示尚未报名。 */
public record ActivityRegistrationStatusDTO(boolean registered, Long registrationId,
                                            String checkInStatus, LocalDateTime checkInTime) {
}
