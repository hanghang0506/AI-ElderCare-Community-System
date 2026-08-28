package com.example.oldcaresys.entity;

import lombok.Data;

import java.time.LocalDateTime;

/** 积分流水；写入后不再修改。 */
@Data
public class PointsLedger {
    private Long id;
    private Long userId;
    private Integer changeAmount;
    private Integer balanceAfter;
    private String type;
    private Long bizId;
    private String idempotencyKey;
    private String reason;
    private Long operatorId;
    private LocalDateTime createTime;
}
