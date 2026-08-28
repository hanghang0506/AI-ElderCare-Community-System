package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.AppointmentPackageStatus;
import com.example.oldcaresys.common.constant.CacheName;
import com.example.oldcaresys.entity.AppointmentPackage;
import com.example.oldcaresys.entity.DTO.AdminAppointmentPackageSaveDTO;
import com.example.oldcaresys.entity.DTO.AppointmentPackageDTO;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.mapper.AppointmentPackageMapper;
import com.example.oldcaresys.mapper.AppointmentSlotMapper;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;

/** 管理端体检套餐 CRUD。 */
@Service
public class AdminAppointmentPackageService {
    private final AppointmentPackageMapper mapper;
    private final AppointmentPackageCacheService cacheService;
    private final ObjectMapper objectMapper;
    private final AppointmentSlotMapper slotMapper;
    private final MissingResourceCacheService missingCacheService;

    public AdminAppointmentPackageService(AppointmentPackageMapper mapper,
                                          AppointmentPackageCacheService cacheService,
                                          ObjectMapper objectMapper,
                                          AppointmentSlotMapper slotMapper,
                                          MissingResourceCacheService missingCacheService) {
        this.mapper=mapper; this.cacheService=cacheService; this.objectMapper=objectMapper; this.slotMapper=slotMapper;
        this.missingCacheService=missingCacheService;
    }

    public PageInfo<AppointmentPackageDTO> list(String keyword, String status, int pageNum, int pageSize, User current) {
        requireAdmin(current); validatePage(pageNum,pageSize);
        String normalizedStatus = normalizeStatusNullable(status);
        PageHelper.startPage(pageNum,pageSize);
        PageInfo<AppointmentPackage> page = new PageInfo<>(
                mapper.selectList(normalizeNullable(keyword), normalizedStatus, false));
        return convertPage(page);
    }

    public AppointmentPackageDTO detail(Long id, User current) {
        requireAdmin(current); return cacheService.toDto(required(id));
    }

    @Transactional
    @CacheEvict(cacheNames=CacheName.APPOINTMENT_PACKAGE_LIST, allEntries=true)
    public AppointmentPackageDTO create(AdminAppointmentPackageSaveDTO dto, User current) {
        requireAdmin(current);
        AppointmentPackage value=toEntity(null,dto);
        if(mapper.insert(value)!=1) throw new BizException("套餐创建失败",500);
        // 清除可能由提前猜测自增 ID 形成的旧负缓存，提交后新套餐即可被重新判断。
        missingCacheService.clearPackageMissing(value.getId());
        return cacheService.toDto(required(value.getId()));
    }

    @Transactional
    @Caching(evict={@CacheEvict(cacheNames=CacheName.APPOINTMENT_PACKAGE_LIST,allEntries=true),
            @CacheEvict(cacheNames=CacheName.APPOINTMENT_PACKAGE_DETAIL,key="#id")})
    public AppointmentPackageDTO update(Long id, AdminAppointmentPackageSaveDTO dto, User current) {
        requireAdmin(current); required(id);
        AppointmentPackage value=toEntity(id,dto);
        if(mapper.update(value)!=1) throw new BizException("套餐修改失败",409);
        missingCacheService.clearPackageMissing(id);
        return cacheService.toDto(required(id));
    }

    @Transactional
    @Caching(evict={@CacheEvict(cacheNames=CacheName.APPOINTMENT_PACKAGE_LIST,allEntries=true),
            @CacheEvict(cacheNames=CacheName.APPOINTMENT_PACKAGE_DETAIL,key="#id")})
    public AppointmentPackageDTO updateStatus(Long id,String status,User current){
        requireAdmin(current); required(id); String normalized=normalizeStatus(status);
        if(mapper.updateStatus(id,normalized)!=1) throw new BizException("套餐状态修改失败",409);
        // 启用后不能继续命中“已停用”标记；停用后首次会员查询会重新建立5分钟标记。
        missingCacheService.clearPackageMissing(id);
        return cacheService.toDto(required(id));
    }

    @Transactional
    @Caching(evict={@CacheEvict(cacheNames=CacheName.APPOINTMENT_PACKAGE_LIST,allEntries=true),
            @CacheEvict(cacheNames=CacheName.APPOINTMENT_PACKAGE_DETAIL,key="#id")})
    public boolean delete(Long id,User current){
        requireAdmin(current); required(id);
        if(mapper.countAppointments(id)>0) throw new BizException("已有预约记录的套餐不能删除，可将其停用",409);
        if(mapper.softDelete(id)!=1) throw new BizException("套餐删除失败",409);
        // 套餐和从未使用的时段一起逻辑删除，避免留下无法访问的孤儿时段。
        slotMapper.softDeleteByPackage(id);
        missingCacheService.markPackageMissing(id);
        return true;
    }

    private AppointmentPackage toEntity(Long id,AdminAppointmentPackageSaveDTO dto){
        AppointmentPackage value=new AppointmentPackage(); value.setId(id);
        value.setName(dto.name().trim()); value.setCoverUrl(normalizeNullable(dto.coverUrl()));
        value.setDescription(normalizeNullable(dto.description())); value.setPrice(dto.price());
        value.setSuitablePeople(normalizeNullable(dto.suitablePeople()));
        try { value.setItems(objectMapper.writeValueAsString(dto.items())); }
        catch(Exception e){ throw new BizException("套餐项目序列化失败",500); }
        value.setStatus(normalizeStatus(dto.status())); value.setCreateTime(LocalDateTime.now());
        value.setUpdateTime(LocalDateTime.now()); value.setDeleted(0); return value;
    }
    /** PageHelper 5.x 没有 convert，显式复制分页元数据，避免 DTO 转换后总条数丢失。 */
    private PageInfo<AppointmentPackageDTO> convertPage(PageInfo<AppointmentPackage> source) {
        PageInfo<AppointmentPackageDTO> target = new PageInfo<>();
        target.setList(source.getList().stream().map(cacheService::toDto).toList());
        target.setTotal(source.getTotal()); target.setPageNum(source.getPageNum());
        target.setPageSize(source.getPageSize()); target.setSize(source.getSize());
        target.setStartRow(source.getStartRow()); target.setEndRow(source.getEndRow());
        target.setPages(source.getPages()); target.setPrePage(source.getPrePage());
        target.setNextPage(source.getNextPage()); target.setIsFirstPage(source.isIsFirstPage());
        target.setIsLastPage(source.isIsLastPage()); target.setHasPreviousPage(source.isHasPreviousPage());
        target.setHasNextPage(source.isHasNextPage()); target.setNavigatePages(source.getNavigatePages());
        target.setNavigatepageNums(source.getNavigatepageNums());
        target.setNavigateFirstPage(source.getNavigateFirstPage());
        target.setNavigateLastPage(source.getNavigateLastPage());
        return target;
    }
    private AppointmentPackage required(Long id){
        if(id==null||id<=0) throw new BizException("套餐ID不合法",400);
        AppointmentPackage value=mapper.selectById(id,false);
        if(value==null) throw new BizException("体检套餐不存在",404); return value;
    }
    private String normalizeStatus(String status){ String value=status==null?null:status.trim().toUpperCase();
        if(!AppointmentPackageStatus.isSupported(value)) throw new BizException("套餐状态仅支持 ENABLED 或 DISABLED",400); return value; }
    private String normalizeStatusNullable(String value){return value==null||value.isBlank()?null:normalizeStatus(value);}
    private String normalizeNullable(String value){return value==null||value.isBlank()?null:value.trim();}
    private void validatePage(int n,int s){if(n<1||s<1||s>100)throw new BizException("分页参数不合法，pageSize范围为1-100",400);}
    private void requireAdmin(User u){if(u==null||u.getId()==null||!"ADMIN".equals(u.getRole()))throw new BizException("仅管理员可以管理体检套餐",403);}
}
