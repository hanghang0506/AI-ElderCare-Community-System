package com.example.oldcaresys.mapper;

import com.example.oldcaresys.entity.DTO.MemberAppointmentSummaryDTO;
import com.example.oldcaresys.entity.DTO.MemberHealthSummaryDTO;
import com.example.oldcaresys.entity.DTO.MemberLatestAppointmentDTO;
import com.example.oldcaresys.entity.DTO.MemberListItemDTO;
import com.example.oldcaresys.entity.DTO.MemberQueryDTO;
import com.example.oldcaresys.entity.DTO.UpdateProfileDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 阶段十八会员管理和个人中心专用数据访问。 */
@Mapper
public interface MemberManagementMapper {

    List<MemberListItemDTO> selectMemberList(MemberQueryDTO query);

    MemberHealthSummaryDTO selectHealthSummary(@Param("userId") Long userId);

    MemberAppointmentSummaryDTO selectAppointmentSummary(@Param("userId") Long userId);

    MemberLatestAppointmentDTO selectLatestAppointment(@Param("userId") Long userId);

    int updateMemberStatus(@Param("userId") Long userId, @Param("status") String status);

    int updateMemberLevel(@Param("userId") Long userId, @Param("memberLevel") String memberLevel);

    int updateProfile(@Param("userId") Long userId, @Param("profile") UpdateProfileDTO profile);
}
