package com.example.oldcaresys.mapper;

import com.example.oldcaresys.entity.AiTask;
import com.example.oldcaresys.entity.DTO.AiTaskDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface AiTaskMapper {
    int insertIgnore(AiTask task);
    AiTask selectByKey(@Param("idempotencyKey") String idempotencyKey);
    AiTask selectById(@Param("id") Long id);
    int claim(@Param("id") Long id);
    int markSuccess(@Param("id") Long id);
    int markFailed(@Param("id") Long id, @Param("lastError") String lastError,
                   @Param("nextRetryTime") LocalDateTime nextRetryTime);
    int reset(@Param("id") Long id);
    int recoverStaleProcessing(@Param("cutoff") LocalDateTime cutoff);
    List<Long> selectDispatchableIds(@Param("now") LocalDateTime now,
                                     @Param("maxRetryCount") int maxRetryCount,
                                     @Param("limit") int limit);
    List<AiTaskDTO> selectList(@Param("status") String status);
}
