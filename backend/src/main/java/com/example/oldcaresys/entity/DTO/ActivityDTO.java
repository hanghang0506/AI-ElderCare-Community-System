package com.example.oldcaresys.entity.DTO;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 活动展示 DTO，不包含逻辑删除等内部字段。 */
@Data
public class ActivityDTO implements Serializable {
    private Long id;
    private String title;
    private String coverUrl;
    private String content;
    private String location;
    private LocalDateTime registrationStart;
    private LocalDateTime registrationEnd;
    private LocalDateTime activityStart;
    private LocalDateTime activityEnd;
    private Integer maxParticipants;
    private Integer currentParticipants;
    private String status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
