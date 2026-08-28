package com.example.oldcaresys.mapper;

import com.example.oldcaresys.entity.Appointment;
import com.example.oldcaresys.entity.DTO.AppointmentDetailDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** 预约报告文件所需的最小数据访问能力。 */
@Mapper
public interface AppointmentMapper {

    Appointment selectById(Long id);

    Appointment selectByUserAndRequest(@Param("userId") Long userId,
                                       @Param("requestId") String requestId);

    Appointment selectActiveByUserAndSlot(@Param("userId") Long userId,
                                          @Param("slotId") Long slotId);

    int insertIgnore(Appointment appointment);

    Appointment selectOwnedForUpdate(@Param("appointmentId") Long appointmentId,
                                     @Param("userId") Long userId);

    int cancel(@Param("appointmentId") Long appointmentId,
               @Param("reason") String reason,
               @Param("cancelTime") LocalDateTime cancelTime);

    List<AppointmentDetailDTO> selectMemberList(@Param("userId") Long userId,
                                                 @Param("status") String status,
                                                 @Param("archived") boolean archived);

    AppointmentDetailDTO selectMemberDetail(@Param("appointmentId") Long appointmentId,
                                            @Param("userId") Long userId);

    List<AppointmentDetailDTO> selectAdminList(@Param("keyword") String keyword,
                                                @Param("status") String status,
                                                @Param("packageId") Long packageId,
                                                @Param("appointDate") LocalDate appointDate,
                                                @Param("archived") boolean archived);

    AppointmentDetailDTO selectAdminDetail(@Param("appointmentId") Long appointmentId);

    int updateStatus(@Param("appointmentId") Long appointmentId,
                     @Param("oldStatus") String oldStatus,
                     @Param("newStatus") String newStatus);

    List<AppointmentDetailDTO> selectConfirmedByDate(@Param("appointDate") LocalDate appointDate);

    int archiveDue(@Param("cutoffDate") LocalDate cutoffDate,
                   @Param("archivedAt") LocalDateTime archivedAt,
                   @Param("limit") int limit);

    int countStaleNonTerminal(@Param("cutoffDate") LocalDate cutoffDate);

    int updateReport(@Param("appointmentId") Long appointmentId,
                     @Param("reportObjectKey") String reportObjectKey,
                     @Param("originalName") String originalName,
                     @Param("uploadTime") LocalDateTime uploadTime,
                     @Param("adminUserId") Long adminUserId);
}
