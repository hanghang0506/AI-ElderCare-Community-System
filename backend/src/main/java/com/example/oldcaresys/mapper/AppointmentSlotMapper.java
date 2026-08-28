package com.example.oldcaresys.mapper;

import com.example.oldcaresys.entity.AppointmentSlot;
import com.example.oldcaresys.entity.DTO.AppointmentBookingSourceDTO;
import com.example.oldcaresys.entity.DTO.AppointmentSlotDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

/** 预约时段和名额原子更新。 */
@Mapper
public interface AppointmentSlotMapper {
    int insertBatch(@Param("slots") List<AppointmentSlot> slots);
    List<AppointmentSlotDTO> selectByPackageAndDate(@Param("packageId") Long packageId,
                                                     @Param("appointDate") LocalDate appointDate,
                                                     @Param("memberOnly") boolean memberOnly);
    AppointmentBookingSourceDTO selectBookingSource(@Param("slotId") Long slotId);
    int atomicIncrease(@Param("slotId") Long slotId);
    int atomicRelease(@Param("slotId") Long slotId);
    Integer selectCurrentCount(@Param("slotId") Long slotId);
    int updateStatus(@Param("packageId") Long packageId, @Param("slotId") Long slotId,
                     @Param("status") String status);
    int countFutureSlots(@Param("packageId") Long packageId);
    int softDeleteByPackage(@Param("packageId") Long packageId);
}
