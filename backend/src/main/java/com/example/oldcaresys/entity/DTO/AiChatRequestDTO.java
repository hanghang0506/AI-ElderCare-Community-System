package com.example.oldcaresys.entity.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** AI 对话请求；conversationId 由前端生成并在同一次对话中保持不变。 */
public record AiChatRequestDTO(
        @NotBlank(message = "消息不能为空")
        @Size(max = 4000, message = "消息长度不能超过 4000 个字符")
        String message,

        @NotBlank(message = "会话编号不能为空")
        @Size(max = 64, message = "会话编号长度不能超过 64 个字符")
        String conversationId
) {
}
