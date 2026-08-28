package com.example.oldcaresys.entity.DTO;

import lombok.Data;

/** 预约扣分需要的最小关联数据。 */
@Data
public class AppointmentPointsSourceDTO {
    private Long userId;
    private Integer price;
}
