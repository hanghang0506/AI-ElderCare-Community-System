package com.example.oldcaresys.mapper;

import com.example.oldcaresys.entity.DTO.NotificationTaskDTO;
import com.example.oldcaresys.entity.NotificationTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** 通知任务、失败补偿和接收会员查询。 */
@Mapper
public interface NotificationTaskMapper {

    NotificationTask selectByUserAndKey(@Param("userId") Long userId,
                                         @Param("idempotencyKey") String idempotencyKey);

    NotificationTask selectById(@Param("taskId") Long taskId);

    NotificationTask selectByIdForUpdate(@Param("taskId") Long taskId);

    int insertIgnore(NotificationTask task);

    int markSuccess(@Param("taskId") Long taskId);

    int markFailed(@Param("taskId") Long taskId,
                   @Param("lastError") String lastError,
                   @Param("nextRetryTime") LocalDateTime nextRetryTime);

    int resetForRetry(@Param("taskId") Long taskId);

    List<Long> selectDispatchableIds(@Param("now") LocalDateTime now,
                                     @Param("maxRetryCount") int maxRetryCount,
                                     @Param("limit") int limit);

    List<NotificationTaskDTO> selectTaskList(@Param("status") String status,
                                              @Param("userId") Long userId);

    Long selectEnabledMemberId(@Param("userId") Long userId);

    List<Long> selectAllEnabledMemberIds();

    List<Long> selectEnabledMemberIds(@Param("userIds") List<Long> userIds);
}
