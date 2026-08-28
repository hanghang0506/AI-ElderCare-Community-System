package com.example.oldcaresys.entity.DTO;

/** 通知受理结果；duplicate=true 表示相同业务通知已经受理过。 */
public record NotificationTaskResultDTO(Long taskId, String status, boolean duplicate) {
}
