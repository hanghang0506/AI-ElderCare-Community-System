package com.example.oldcaresys.mapper;

import com.example.oldcaresys.entity.AssessmentResult;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface AssessmentMapper {
    int insertIgnore(AssessmentResult result);
    AssessmentResult selectByUserAndRequest(@Param("userId") Long userId,
                                             @Param("requestId") String requestId);
    AssessmentResult selectById(@Param("id") Long id);
    AssessmentResult selectOwnedById(@Param("id") Long id, @Param("userId") Long userId);
    List<AssessmentResult> selectOwnedList(@Param("userId") Long userId);
    int markSuccess(@Param("id") Long id, @Param("score") Integer score,
                    @Param("suggestion") String suggestion,
                    @Param("completedTime") LocalDateTime completedTime);
    int markFailed(@Param("id") Long id, @Param("lastError") String lastError);
}
