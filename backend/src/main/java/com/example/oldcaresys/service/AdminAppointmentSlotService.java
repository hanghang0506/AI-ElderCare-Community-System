package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.AppointmentSlotStatus;
import com.example.oldcaresys.entity.AppointmentSlot;
import com.example.oldcaresys.entity.DTO.AppointmentSlotDTO;
import com.example.oldcaresys.entity.DTO.AppointmentTimeRangeDTO;
import com.example.oldcaresys.entity.DTO.BatchGenerateSlotsDTO;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.mapper.AppointmentPackageMapper;
import com.example.oldcaresys.mapper.AppointmentSlotMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** 管理端批量生成和维护预约时段。 */
@Service
public class AdminAppointmentSlotService {
    private static final DateTimeFormatter TIME=DateTimeFormatter.ofPattern("HH:mm");
    private final AppointmentSlotMapper slotMapper; private final AppointmentPackageMapper packageMapper;
    public AdminAppointmentSlotService(AppointmentSlotMapper s,AppointmentPackageMapper p){slotMapper=s;packageMapper=p;}

    @Transactional
    public int generate(Long packageId,BatchGenerateSlotsDTO dto,User current){
        requireAdmin(current);
        if(packageMapper.selectById(packageId,false)==null)throw new BizException("体检套餐不存在",404);
        if(dto.startDate().isBefore(LocalDate.now())||dto.endDate().isBefore(dto.startDate()))
            throw new BizException("时段日期范围不合法，不能生成过去日期",400);
        long days=java.time.temporal.ChronoUnit.DAYS.between(dto.startDate(),dto.endDate())+1;
        if(days>31||days*dto.timeRanges().size()>500)throw new BizException("单次最多生成31天且不超过500个时段",400);
        List<AppointmentTimeRangeDTO> ranges=new ArrayList<>(dto.timeRanges());
        ranges.sort(Comparator.comparing(AppointmentTimeRangeDTO::startTime));
        for(int i=0;i<ranges.size();i++){
            var r=ranges.get(i); if(!r.startTime().isBefore(r.endTime()))throw new BizException("时段开始时间必须早于结束时间",400);
            if(i>0&&!ranges.get(i-1).endTime().isBefore(r.startTime())
                    && !ranges.get(i-1).endTime().equals(r.startTime()))throw new BizException("同一天的时段不能重叠",400);
        }
        List<AppointmentSlot> slots=new ArrayList<>(); LocalDateTime now=LocalDateTime.now();
        for(LocalDate date=dto.startDate();!date.isAfter(dto.endDate());date=date.plusDays(1)){
            for(var r:ranges){AppointmentSlot s=new AppointmentSlot();s.setPackageId(packageId);s.setAppointDate(date);
                s.setTimeRange(r.startTime().format(TIME)+"-"+r.endTime().format(TIME));s.setMaxCount(dto.maxCount());
                s.setCurrentCount(0);s.setStatus(AppointmentSlotStatus.AVAILABLE);s.setCreateTime(now);s.setUpdateTime(now);s.setDeleted(0);slots.add(s);}
        }
        try{return slotMapper.insertBatch(slots);}catch(DuplicateKeyException e){throw new BizException("所选日期中已存在相同套餐和时间段，请勿重复生成",409);}
    }
    public List<AppointmentSlotDTO> list(Long packageId,LocalDate date,User current){requireAdmin(current);return slotMapper.selectByPackageAndDate(packageId,date,false);}
    @Transactional public boolean updateStatus(Long packageId,Long slotId,String status,User current){requireAdmin(current);String s=status==null?null:status.trim().toUpperCase();
        if(!AppointmentSlotStatus.AVAILABLE.equals(s)&&!AppointmentSlotStatus.CLOSED.equals(s))throw new BizException("时段只能手动设为 AVAILABLE 或 CLOSED",400);
        if(slotMapper.updateStatus(packageId,slotId,s)!=1)throw new BizException("时段不存在、不属于该套餐，或已满时不能重新开放",409);return true;}
    private void requireAdmin(User u){if(u==null||u.getId()==null||!"ADMIN".equals(u.getRole()))throw new BizException("仅管理员可以管理预约时段",403);}
}
