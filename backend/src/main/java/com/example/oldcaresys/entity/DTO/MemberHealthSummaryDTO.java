package com.example.oldcaresys.entity.DTO;

import lombok.Data;

import java.time.LocalDateTime;

/** 会员详情中的健康记录摘要，不返回具体健康隐私数据。 */
@Data
public class MemberHealthSummaryDTO {
    private Long recordCount;
    private LocalDateTime latestRecordedAt;
}
