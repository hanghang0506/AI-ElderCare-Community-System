package com.example.oldcaresys.entity.DTO;

import lombok.Data;

import java.time.LocalDateTime;

/** 会员可查看的积分流水，不暴露内部幂等键。 */
@Data
public class PointsRecordDTO {
    private Long id;
    private Integer changeAmount;
    private Integer balanceAfter;
    private String type;
    private Long bizId;
    private String reason;
    private LocalDateTime createTime;
}
