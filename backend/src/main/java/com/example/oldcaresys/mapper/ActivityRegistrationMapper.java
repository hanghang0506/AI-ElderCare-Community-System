package com.example.oldcaresys.mapper;

import com.example.oldcaresys.entity.ActivityRegistration;
import com.example.oldcaresys.entity.DTO.ActivityRegistrationDTO;
import com.example.oldcaresys.entity.DTO.MyActivityDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** 活动报名、签到和本人归属查询。 */
@Mapper
public interface ActivityRegistrationMapper {

    ActivityRegistration selectByUserAndActivity(@Param("userId") Long userId,
                                                  @Param("activityId") Long activityId);

    ActivityRegistration selectByUserAndActivityForUpdate(@Param("userId") Long userId,
                                                           @Param("activityId") Long activityId);

    /** 包含已取消状态的普通查询；报名时避免对不存在的唯一键范围产生间隙锁。 */
    ActivityRegistration selectAnyByUserAndActivity(@Param("userId") Long userId,
                                                     @Param("activityId") Long activityId);

    /** 查询包含已取消状态的唯一报名关系，并加行锁供取消/重新报名使用。 */
    ActivityRegistration selectAnyByUserAndActivityForUpdate(@Param("userId") Long userId,
                                                              @Param("activityId") Long activityId);

    int insert(ActivityRegistration registration);

    int reactivate(@Param("registrationId") Long registrationId,
                   @Param("now") LocalDateTime now);

    int cancel(@Param("registrationId") Long registrationId,
               @Param("now") LocalDateTime now);

    List<MyActivityDTO> selectMine(@Param("userId") Long userId,
                                   @Param("status") String status);

    List<ActivityRegistrationDTO> selectByActivity(@Param("activityId") Long activityId,
                                                    @Param("checkInStatus") String checkInStatus);

    /** 只有本人未签到且活动正在进行时才能把状态原子地改为已签到。 */
    int markCheckedIn(@Param("userId") Long userId,
                      @Param("activityId") Long activityId,
                      @Param("now") LocalDateTime now);
}
