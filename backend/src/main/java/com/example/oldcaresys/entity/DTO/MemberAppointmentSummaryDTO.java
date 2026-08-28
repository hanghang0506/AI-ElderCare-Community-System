package com.example.oldcaresys.entity.DTO;

import lombok.Data;

/** 会员详情中的预约状态数量摘要。 */
@Data
public class MemberAppointmentSummaryDTO {
    private Long totalCount;
    private Long pendingCount;
    private Long confirmedCount;
    private Long canceledCount;
    private Long completedCount;
}
