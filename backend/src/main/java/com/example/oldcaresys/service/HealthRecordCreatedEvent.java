package com.example.oldcaresys.service;

/**
 * 健康记录创建事件。
 * 后续异常判断、健康指导和提醒模块可使用事务提交后监听器订阅该事件。
 */
public record HealthRecordCreatedEvent(Long recordId, Long userId) { }
