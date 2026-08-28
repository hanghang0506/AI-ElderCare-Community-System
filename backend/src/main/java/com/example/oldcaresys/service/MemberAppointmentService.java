package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.AppointmentPackageStatus;
import com.example.oldcaresys.common.constant.AppointmentSlotStatus;
import com.example.oldcaresys.common.constant.AppointmentStatus;
import com.example.oldcaresys.entity.Appointment;
import com.example.oldcaresys.entity.DTO.*;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.mapper.AppointmentMapper;
import com.example.oldcaresys.mapper.AppointmentSlotMapper;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Objects;

/** 会员端套餐查询、下单、取消和本人预约查询。 */
@Service
public class MemberAppointmentService {
    private static final DateTimeFormatter TIME=DateTimeFormatter.ofPattern("HH:mm");
    private final AppointmentPackageCacheService packageCache;
    private final AppointmentSlotMapper slotMapper;
    private final AppointmentMapper appointmentMapper;
    private final PointsService pointsService;
    private final NotificationService notificationService;

    public MemberAppointmentService(AppointmentPackageCacheService packageCache, AppointmentSlotMapper slotMapper,
                                    AppointmentMapper appointmentMapper, PointsService pointsService,
                                    NotificationService notificationService) {
        this.packageCache=packageCache;this.slotMapper=slotMapper;this.appointmentMapper=appointmentMapper;
        this.pointsService=pointsService;this.notificationService=notificationService;
    }
    public List<AppointmentPackageDTO> packages(String keyword,User current){requireMember(current);return packageCache.list(normalizeKeyword(keyword));}
    public AppointmentPackageDTO packageDetail(Long id,User current){requireMember(current);return packageCache.detail(id);}
    public List<AppointmentSlotDTO> slots(Long packageId,LocalDate date,User current){
        requireMember(current);if(date==null||date.isBefore(LocalDate.now()))throw new BizException("只能查询今天及以后的预约时段",400);
        packageCache.detail(packageId);return slotMapper.selectByPackageAndDate(packageId,date,true);
    }

    /** 名额、积分和预约记录处于同一事务，任一步异常都会整体回滚。 */
    @Transactional
    public AppointmentCreateResultDTO create(CreateAppointmentDTO dto,User current){
        Long userId=requireMember(current);String requestId=dto.requestId().trim();
        Appointment existing=appointmentMapper.selectByUserAndRequest(userId,requestId);
        if(existing!=null)return existingCreateResult(existing,dto.slotId(),current);
        AppointmentBookingSourceDTO source=requiredBookableSource(dto.slotId());
        Appointment value=new Appointment();LocalDateTime now=LocalDateTime.now();
        value.setUserId(userId);value.setSlotId(source.getSlotId());value.setPackageId(source.getPackageId());
        value.setPointsCost(source.getPrice());value.setRequestId(requestId);value.setStatus(AppointmentStatus.PENDING);
        value.setCreateTime(now);value.setUpdateTime(now);value.setDeleted(0);
        if(appointmentMapper.insertIgnore(value)!=1){
            existing=appointmentMapper.selectByUserAndRequest(userId,requestId);
            if(existing!=null)return existingCreateResult(existing,dto.slotId(),current);
            if(appointmentMapper.selectActiveByUserAndSlot(userId,dto.slotId())!=null)
                throw new BizException("你已预约过该时段，请勿重复预约",409);
            throw new BizException("预约提交冲突，请刷新后重试",409);
        }
        if(slotMapper.atomicIncrease(source.getSlotId())!=1)throw new BizException("该时段名额已满或已关闭",409);
        PointsChangeResultDTO points=pointsService.deductAppointmentPoints(value.getId());
        notificationService.notifyAppointmentAfterCommit(userId,value.getId(),"CREATED","体检预约已提交",
                "你已预约“"+source.getPackageName()+"”的 "+source.getAppointDate()+" "+source.getTimeRange()+" 时段，请等待确认。");
        return new AppointmentCreateResultDTO(value.getId(),value.getStatus(),source.getPrice(),points.balanceAfter(),
                slotMapper.selectCurrentCount(source.getSlotId()),false);
    }

    @Transactional
    public AppointmentCancelResultDTO cancel(Long appointmentId,CancelAppointmentDTO dto,User current){
        Long userId=requireMember(current);
        Appointment value=appointmentMapper.selectOwnedForUpdate(appointmentId,userId);
        if(value==null)throw new BizException("预约不存在",404);
        if(AppointmentStatus.CANCELED.equals(value.getStatus())){
            PointsChangeResultDTO points=pointsService.refundAppointmentPoints(value.getId());
            return new AppointmentCancelResultDTO(value.getId(),value.getStatus(),points.balanceAfter(),
                    slotMapper.selectCurrentCount(value.getSlotId()),true);
        }
        if(!AppointmentStatus.PENDING.equals(value.getStatus())&&!AppointmentStatus.CONFIRMED.equals(value.getStatus()))
            throw new BizException("当前预约状态不能取消",409);
        AppointmentBookingSourceDTO source=slotMapper.selectBookingSource(value.getSlotId());
        if(source==null)throw new BizException("预约时段不存在",404);
        if(!appointmentTime(source).isAfter(LocalDateTime.now()))throw new BizException("体检时段已经开始，不能取消",409);
        if(appointmentMapper.cancel(value.getId(),dto.reason().trim(),LocalDateTime.now())!=1)
            throw new BizException("预约状态已变化，请刷新后重试",409);
        if(slotMapper.atomicRelease(value.getSlotId())!=1)throw new BizException("预约名额释放失败",500);
        PointsChangeResultDTO points=pointsService.refundAppointmentPoints(value.getId());
        notificationService.notifyAppointmentAfterCommit(userId,value.getId(),"CANCELED","体检预约已取消",
                "你的体检预约已取消，"+value.getPointsCost()+" 积分已退回账户。");
        return new AppointmentCancelResultDTO(value.getId(),AppointmentStatus.CANCELED,points.balanceAfter(),
                slotMapper.selectCurrentCount(value.getSlotId()),false);
    }

    public PageInfo<AppointmentDetailDTO> mine(String status,int pageNum,int pageSize,User current){
        return listMine(status,pageNum,pageSize,current,false);
    }
    public PageInfo<AppointmentDetailDTO> archived(String status,int pageNum,int pageSize,User current){
        return listMine(status,pageNum,pageSize,current,true);
    }
    public AppointmentDetailDTO detail(Long id,User current){AppointmentDetailDTO dto=appointmentMapper.selectMemberDetail(id,requireMember(current));
        if(dto==null)throw new BizException("预约不存在",404);return dto;}

    private PageInfo<AppointmentDetailDTO> listMine(String status,int pageNum,int pageSize,
                                                     User current,boolean archived){
        Long userId=requireMember(current);validatePage(pageNum,pageSize);String s=normalizeStatusNullable(status);
        PageHelper.startPage(pageNum,pageSize);
        return new PageInfo<>(appointmentMapper.selectMemberList(userId,s,archived));
    }

    private AppointmentCreateResultDTO existingCreateResult(Appointment value,Long requestedSlot,User current){
        if(!Objects.equals(value.getSlotId(),requestedSlot))throw new BizException("该 requestId 已用于其他预约，请生成新的 UUID",409);
        if(AppointmentStatus.CANCELED.equals(value.getStatus()))throw new BizException("该 requestId 对应的预约已取消，请生成新的 UUID",409);
        int balance=pointsService.balance(current).balance();
        return new AppointmentCreateResultDTO(value.getId(),value.getStatus(),value.getPointsCost(),balance,
                slotMapper.selectCurrentCount(value.getSlotId()),true);
    }
    private AppointmentBookingSourceDTO requiredBookableSource(Long slotId){AppointmentBookingSourceDTO s=slotMapper.selectBookingSource(slotId);
        if(s==null)throw new BizException("预约时段不存在",404);
        if(!AppointmentPackageStatus.ENABLED.equals(s.getPackageStatus()))throw new BizException("体检套餐已停用",409);
        if(!AppointmentSlotStatus.AVAILABLE.equals(s.getSlotStatus())||s.getCurrentCount()>=s.getMaxCount())throw new BizException("该时段名额已满或已关闭",409);
        if(!appointmentTime(s).isAfter(LocalDateTime.now()))throw new BizException("不能预约已经开始的时段",409);return s;}
    private LocalDateTime appointmentTime(AppointmentBookingSourceDTO s){try{return LocalDateTime.of(s.getAppointDate(),LocalTime.parse(s.getTimeRange().split("-")[0],TIME));}
        catch(DateTimeParseException|ArrayIndexOutOfBoundsException e){throw new BizException("预约时段数据格式错误",500);}}
    private String normalizeStatusNullable(String s){if(s==null||s.isBlank())return null;String v=s.trim().toUpperCase();if(!AppointmentStatus.isSupported(v))throw new BizException("不支持的预约状态",400);return v;}
    /** 搜索词先规范化再参与缓存 Key，避免空格差异产生重复缓存。 */
    private String normalizeKeyword(String value){
        if(value==null||value.isBlank())return null;
        String normalized=value.trim();
        if(normalized.length()>50)throw new BizException("套餐搜索关键词不能超过50个字符",400);
        return normalized;
    }
    private void validatePage(int n,int s){if(n<1||s<1||s>100)throw new BizException("分页参数不合法，pageSize范围为1-100",400);}
    private Long requireMember(User u){if(u==null||u.getId()==null||!"MEMBER".equals(u.getRole()))throw new BizException("仅会员可以操作自己的预约",403);return u.getId();}
}
