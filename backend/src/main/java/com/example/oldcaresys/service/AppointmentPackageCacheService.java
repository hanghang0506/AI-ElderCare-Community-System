package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.CacheName;
import com.example.oldcaresys.entity.AppointmentPackage;
import com.example.oldcaresys.entity.DTO.AppointmentPackageDTO;
import com.example.oldcaresys.mapper.AppointmentPackageMapper;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

/** 会员端套餐热点缓存；修改套餐时由管理服务清理。 */
@Service
public class AppointmentPackageCacheService {
    private final AppointmentPackageMapper mapper;
    private final ObjectMapper objectMapper;
    private final MissingResourceCacheService missingCacheService;

    public AppointmentPackageCacheService(AppointmentPackageMapper mapper,
                                          ObjectMapper objectMapper,
                                          MissingResourceCacheService missingCacheService) {
        this.mapper = mapper;
        this.objectMapper = objectMapper;
        this.missingCacheService = missingCacheService;
    }

    @Cacheable(cacheNames = CacheName.APPOINTMENT_PACKAGE_LIST,
            key = "#keyword == null ? 'ALL' : #keyword", sync = true)
    public List<AppointmentPackageDTO> list(String keyword) {
        // 空 List 是有效结果并会被缓存，相同无结果搜索不会持续穿透数据库。
        return mapper.selectList(keyword, null, true).stream().map(this::toDto).toList();
    }

    @Cacheable(cacheNames = CacheName.APPOINTMENT_PACKAGE_DETAIL, key = "#packageId", sync = true)
    public AppointmentPackageDTO detail(Long packageId) {
        if (missingCacheService.isPackageMissing(packageId)) {
            throw new BizException("体检套餐不存在或已停用", 404);
        }
        AppointmentPackage value = mapper.selectById(packageId, true);
        if (value == null) {
            missingCacheService.markPackageMissing(packageId);
            throw new BizException("体检套餐不存在或已停用", 404);
        }
        missingCacheService.clearPackageMissing(packageId);
        return toDto(value);
    }

    AppointmentPackageDTO toDto(AppointmentPackage value) {
        AppointmentPackageDTO dto = new AppointmentPackageDTO();
        dto.setId(value.getId()); dto.setName(value.getName()); dto.setCoverUrl(value.getCoverUrl());
        dto.setDescription(value.getDescription()); dto.setPrice(value.getPrice());
        dto.setSuitablePeople(value.getSuitablePeople()); dto.setStatus(value.getStatus());
        dto.setCreateTime(value.getCreateTime()); dto.setUpdateTime(value.getUpdateTime());
        try {
            dto.setItems(objectMapper.readValue(value.getItems(), new TypeReference<List<String>>() { }));
        } catch (Exception e) {
            throw new BizException("套餐项目数据格式错误", 500);
        }
        return dto;
    }
}
