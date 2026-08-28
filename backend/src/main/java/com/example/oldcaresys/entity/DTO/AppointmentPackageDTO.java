package com.example.oldcaresys.entity.DTO;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/** 体检套餐接口模型。 */
@Data
public class AppointmentPackageDTO implements Serializable {
    private Long id;
    private String name;
    private String coverUrl;
    private String description;
    private Integer price;
    private String suitablePeople;
    private List<String> items;
    private String status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
