package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.AppointmentStatus;
import com.example.oldcaresys.entity.DTO.AppointmentDetailDTO;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.mapper.AppointmentMapper;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/** 管理端预约查询与状态流转。 */
@Service
public class AdminAppointmentService {
    private final AppointmentMapper mapper;private final NotificationService notificationService;
    public AdminAppointmentService(AppointmentMapper mapper,NotificationService n){this.mapper=mapper;notificationService=n;}
    public PageInfo<AppointmentDetailDTO> list(String keyword,String status,Long packageId,LocalDate date,int pageNum,int pageSize,User current){
        return listInternal(keyword,status,packageId,date,pageNum,pageSize,current,false);}
    public PageInfo<AppointmentDetailDTO> archived(String keyword,String status,Long packageId,LocalDate date,int pageNum,int pageSize,User current){
        return listInternal(keyword,status,packageId,date,pageNum,pageSize,current,true);}
    private PageInfo<AppointmentDetailDTO> listInternal(String keyword,String status,Long packageId,LocalDate date,
                                                         int pageNum,int pageSize,User current,boolean archived){
        requireAdmin(current);validatePage(pageNum,pageSize);String s=normalizeStatusNullable(status);PageHelper.startPage(pageNum,pageSize);
        return new PageInfo<>(mapper.selectAdminList(normalizeNullable(keyword),s,packageId,date,archived));}
    public AppointmentDetailDTO detail(Long id,User current){requireAdmin(current);return required(id);}
    @Transactional public AppointmentDetailDTO updateStatus(Long id,String requested,User current){requireAdmin(current);AppointmentDetailDTO value=required(id);
        String target=normalizeStatusNullable(requested);if(target==null||!AppointmentStatus.canAdminTransit(value.getStatus(),target))
            throw new BizException("预约状态只能 PENDING→CONFIRMED→COMPLETED",409);
        if(mapper.updateStatus(id,value.getStatus(),target)!=1)throw new BizException("预约状态已变化，请刷新后重试",409);
        String title=AppointmentStatus.CONFIRMED.equals(target)?"体检预约已确认":"体检已完成";
        String content=AppointmentStatus.CONFIRMED.equals(target)?"你的体检预约已确认，请按时到场。":"本次体检已完成，报告上传后将通知你。";
        notificationService.notifyAppointmentAfterCommit(value.getUserId(),id,target,title,content);return required(id);}
    private AppointmentDetailDTO required(Long id){AppointmentDetailDTO d=mapper.selectAdminDetail(id);if(d==null)throw new BizException("预约不存在",404);return d;}
    private String normalizeStatusNullable(String s){if(s==null||s.isBlank())return null;String v=s.trim().toUpperCase();if(!AppointmentStatus.isSupported(v))throw new BizException("不支持的预约状态",400);return v;}
    private String normalizeNullable(String s){return s==null||s.isBlank()?null:s.trim();}
    private void validatePage(int n,int s){if(n<1||s<1||s>100)throw new BizException("分页参数不合法，pageSize范围为1-100",400);}
    private void requireAdmin(User u){if(u==null||u.getId()==null||!"ADMIN".equals(u.getRole()))throw new BizException("仅管理员可以管理体检预约",403);}
}
