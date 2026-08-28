package com.example.oldcaresys.entity.DTO;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/** 管理员创建或修改活动；报名人数等系统字段禁止由前端提交。 */
public record AdminActivitySaveDTO(
        @NotBlank(message = "活动标题不能为空")
        @Size(max = 200, message = "活动标题不能超过200字") String title,
        @Size(max = 500, message = "封面地址不能超过500字") String coverUrl,
        @Size(max = 10000, message = "活动内容不能超过10000字") String content,
        @NotBlank(message = "活动地点不能为空")
        @Size(max = 255, message = "活动地点不能超过255字") String location,
        @NotNull(message = "报名开始时间不能为空") LocalDateTime registrationStart,
        @NotNull(message = "报名结束时间不能为空") LocalDateTime registrationEnd,
        @NotNull(message = "活动开始时间不能为空") LocalDateTime activityStart,
        @NotNull(message = "活动结束时间不能为空") LocalDateTime activityEnd,
        @NotNull(message = "人数上限不能为空")
        @Min(value = 1, message = "人数上限至少为1") Integer maxParticipants,
        @NotBlank(message = "活动状态不能为空") String status) {
}
