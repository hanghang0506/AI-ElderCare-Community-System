package com.example.oldcaresys.mapper;

import com.example.oldcaresys.entity.HealthGuidance;
import com.example.oldcaresys.entity.DTO.HealthGuidanceDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface HealthGuidanceMapper {
    int insertIgnore(HealthGuidance guidance);
    HealthGuidance selectByDailyKey(@Param("userId") Long userId,
                                    @Param("indicator") String indicator,
                                    @Param("abnormalDate") java.time.LocalDate abnormalDate);
    HealthGuidance selectById(@Param("id") Long id);
    int markSuccess(@Param("id") Long id, @Param("content") String content);
    int markFailed(@Param("id") Long id, @Param("lastError") String lastError);
    List<HealthGuidanceDTO> selectOwnedList(@Param("userId") Long userId);
    HealthGuidanceDTO selectOwnedDetail(@Param("id") Long id, @Param("userId") Long userId);
    int markRead(@Param("id") Long id, @Param("userId") Long userId);
}
