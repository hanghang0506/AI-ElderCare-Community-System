package com.example.oldcaresys.entity.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** 管理员批量推送；指定会员和全部启用会员两种模式只能选择一种。 */
public record AdminBatchSendMessageDTO(
        @Size(max = 500, message = "单次最多指定500名会员")
        List<@NotNull(message = "会员ID不能为空") Long> userIds,
        Boolean allEnabledMembers,
        @NotBlank(message = "消息类型不能为空") String type,
        @NotBlank(message = "消息标题不能为空")
        @Size(max = 200, message = "消息标题不能超过200字") String title,
        @NotBlank(message = "消息内容不能为空")
        @Size(max = 5000, message = "消息内容不能超过5000字") String content,
        @NotBlank(message = "请求幂等ID不能为空")
        @Size(min = 8, max = 80, message = "请求幂等ID长度必须为8到80位") String requestId) {
}
