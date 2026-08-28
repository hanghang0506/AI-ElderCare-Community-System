package com.example.oldcaresys.entity.DTO;

import lombok.Data;

/** 管理端会员分页筛选条件。 */
@Data
public class MemberQueryDTO {
    private Long id;
    private String phone;
    private String realName;
    private String gender;
    private String status;
    private String memberLevel;
}
