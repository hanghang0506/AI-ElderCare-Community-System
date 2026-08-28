package com.example.oldcaresys.mapper;

import com.example.oldcaresys.entity.HealthRecord;
import com.example.oldcaresys.entity.DTO.HealthMetricAggregateDTO;
import com.example.oldcaresys.entity.DTO.HealthRecordDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** 会员健康记录、归属详情和六个月趋势统计数据访问。 */
@Mapper
public interface HealthRecordMapper {
    int insert(HealthRecord record);

    HealthRecord selectEntityById(@Param("recordId") Long recordId,
                                  @Param("userId") Long userId);

    HealthRecordDTO selectOwnedById(@Param("recordId") Long recordId,
                                    @Param("userId") Long userId);

    List<HealthRecordDTO> selectHistory(@Param("userId") Long userId);

    HealthMetricAggregateDTO selectOverallStats(@Param("userId") Long userId,
                                                 @Param("indicator") String indicator,
                                                 @Param("startTime") LocalDateTime startTime,
                                                 @Param("endTime") LocalDateTime endTime);

    List<HealthMetricAggregateDTO> selectMonthlyStats(@Param("userId") Long userId,
                                                       @Param("indicator") String indicator,
                                                       @Param("startTime") LocalDateTime startTime,
                                                       @Param("endTime") LocalDateTime endTime);
}
