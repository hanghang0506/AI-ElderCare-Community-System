package com.example.oldcaresys.mapper;

import com.example.oldcaresys.entity.AppointmentPackage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 体检套餐数据访问。 */
@Mapper
public interface AppointmentPackageMapper {
    List<AppointmentPackage> selectList(@Param("keyword") String keyword,
                                        @Param("status") String status,
                                        @Param("memberOnly") boolean memberOnly);
    AppointmentPackage selectById(@Param("id") Long id, @Param("memberOnly") boolean memberOnly);
    int insert(AppointmentPackage appointmentPackage);
    int update(AppointmentPackage appointmentPackage);
    int updateStatus(@Param("id") Long id, @Param("status") String status);
    int softDelete(@Param("id") Long id);
    int countAppointments(@Param("id") Long id);
}
