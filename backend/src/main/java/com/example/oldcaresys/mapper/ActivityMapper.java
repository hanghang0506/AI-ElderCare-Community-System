package com.example.oldcaresys.mapper;

import com.example.oldcaresys.entity.CommunityActivity;
import com.example.oldcaresys.entity.DTO.ActivityDTO;
import com.example.oldcaresys.entity.DTO.ActivityQueryDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** 社区活动数据访问。 */
@Mapper
public interface ActivityMapper {

    List<ActivityDTO> selectAdminList(ActivityQueryDTO query);

    ActivityDTO selectAdminById(@Param("activityId") Long activityId);

    ActivityDTO selectAdminByIdForUpdate(@Param("activityId") Long activityId);

    List<ActivityDTO> selectMemberList(@Param("status") String status,
                                       @Param("keyword") String keyword);

    ActivityDTO selectMemberById(@Param("activityId") Long activityId);

    int insert(CommunityActivity activity);

    int update(CommunityActivity activity);

    int updateStatus(@Param("activityId") Long activityId,
                     @Param("fromStatus") String fromStatus,
                     @Param("toStatus") String toStatus);

    int softDeleteDraft(@Param("activityId") Long activityId);

    /** 报名名额由数据库条件更新控制，不能先查人数再在 Java 中加一。 */
    int incrementParticipants(@Param("activityId") Long activityId,
                              @Param("now") LocalDateTime now);

    /** 取消报名时原子释放名额，人数不会减成负数。 */
    int decrementParticipants(@Param("activityId") Long activityId);

    Integer selectCurrentParticipants(@Param("activityId") Long activityId);
}
