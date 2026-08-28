package com.example.oldcaresys.mapper;

import com.example.oldcaresys.entity.PointsBatch;
import com.example.oldcaresys.entity.PointsLedger;
import com.example.oldcaresys.entity.DTO.AppointmentPointsSourceDTO;
import com.example.oldcaresys.entity.DTO.PointsRecordDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** 积分余额、流水和批次数据访问。 */
@Mapper
public interface PointsMapper {

    Integer selectBalanceForUpdate(@Param("userId") Long userId);

    Integer selectBalance(@Param("userId") Long userId);

    int atomicAdd(@Param("userId") Long userId, @Param("amount") int amount);

    int atomicDeduct(@Param("userId") Long userId, @Param("amount") int amount);

    PointsLedger selectLedgerByIdempotencyKey(@Param("idempotencyKey") String idempotencyKey);

    int insertLedger(PointsLedger ledger);

    int insertBatch(PointsBatch batch);

    List<PointsBatch> selectAvailableBatchesForUpdate(@Param("userId") Long userId,
                                                       @Param("now") LocalDateTime now);

    List<PointsBatch> selectDueBatchesForUpdate(@Param("userId") Long userId,
                                                 @Param("now") LocalDateTime now);

    int consumeBatch(@Param("batchId") Long batchId, @Param("amount") int amount);

    int expireBatch(@Param("batchId") Long batchId);

    List<Long> selectUsersWithDueBatches(@Param("now") LocalDateTime now,
                                          @Param("afterUserId") Long afterUserId,
                                          @Param("limit") int limit);

    List<PointsRecordDTO> selectRecordsByUserId(@Param("userId") Long userId);

    Long selectCheckedInUserId(@Param("registrationId") Long registrationId);

    Long selectAssessmentUserId(@Param("resultId") Long resultId);

    AppointmentPointsSourceDTO selectAppointmentPointsSource(@Param("appointmentId") Long appointmentId);

    AppointmentPointsSourceDTO selectCanceledAppointmentPointsSource(@Param("appointmentId") Long appointmentId);
}
