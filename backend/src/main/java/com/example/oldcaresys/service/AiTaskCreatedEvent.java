package com.example.oldcaresys.service;

/** 主业务事务提交后立即尝试执行 AI 任务。 */
public record AiTaskCreatedEvent(Long taskId) {
}
