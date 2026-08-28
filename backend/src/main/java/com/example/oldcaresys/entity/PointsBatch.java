package com.example.oldcaresys.entity;

import lombok.Data;

import java.time.LocalDateTime;

/** 正向积分批次；remainingPoints 用于 FIFO 扣减和到期清理。 */
@Data
public class PointsBatch {
    private Long id;
    private Long userId;
    private Long sourceLedgerId;
    private Integer originalPoints;
    private Integer remainingPoints;
    private LocalDateTime expiresAt;
    private String status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
