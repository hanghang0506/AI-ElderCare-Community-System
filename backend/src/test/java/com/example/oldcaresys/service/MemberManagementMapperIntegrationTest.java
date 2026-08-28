package com.example.oldcaresys.service;

import com.example.oldcaresys.entity.DTO.MemberQueryDTO;
import com.example.oldcaresys.mapper.MemberManagementMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/** 只读连接开发库，验证会员列表和聚合 SQL 与当前表结构一致。 */
@SpringBootTest
class MemberManagementMapperIntegrationTest {

    @Autowired
    private MemberManagementMapper memberMapper;

    @Test
    void memberQueriesMatchCurrentDatabaseSchema() {
        var members = memberMapper.selectMemberList(new MemberQueryDTO());
        assertNotNull(members);

        if (!members.isEmpty()) {
            Long userId = members.getFirst().getId();
            assertNotNull(memberMapper.selectHealthSummary(userId));
            assertNotNull(memberMapper.selectAppointmentSummary(userId));
            // 最近预约允许为 null，调用本身用于验证关联 SQL 可以正常执行。
            memberMapper.selectLatestAppointment(userId);
        }
    }
}
