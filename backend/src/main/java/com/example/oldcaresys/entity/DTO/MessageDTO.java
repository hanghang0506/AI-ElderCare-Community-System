package com.example.oldcaresys.entity.DTO;

import lombok.Data;

import java.time.LocalDateTime;

/** 会员端消息响应，不暴露通知任务等内部字段。 */
@Data
public class MessageDTO {
    private Long id;
    private String title;
    private String content;
    private String type;
    private Integer isRead;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
