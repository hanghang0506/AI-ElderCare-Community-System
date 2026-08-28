package com.example.oldcaresys.service;

import com.example.oldcaresys.entity.DTO.NotificationCommand;

/** 主业务提交后才处理的通知事件。 */
public record NotificationEvent(NotificationCommand command) {
}
