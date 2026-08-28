package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.ActivityStatus;
import com.example.oldcaresys.common.constant.CacheName;
import com.example.oldcaresys.common.constant.CheckInStatus;
import com.example.oldcaresys.entity.CommunityActivity;
import com.example.oldcaresys.entity.DTO.ActivityDTO;
import com.example.oldcaresys.entity.DTO.ActivityQueryDTO;
import com.example.oldcaresys.entity.DTO.ActivityRegistrationDTO;
import com.example.oldcaresys.entity.DTO.AdminActivitySaveDTO;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.mapper.ActivityMapper;
import com.example.oldcaresys.mapper.ActivityRegistrationMapper;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/** 管理端活动 CRUD、状态流转和报名名单查询。 */
@Service
public class AdminActivityService {

    private final ActivityMapper activityMapper;
    private final ActivityRegistrationMapper registrationMapper;
    private final MissingResourceCacheService missingCacheService;

    public AdminActivityService(ActivityMapper activityMapper,
                                ActivityRegistrationMapper registrationMapper,
                                MissingResourceCacheService missingCacheService) {
        this.activityMapper = activityMapper;
        this.registrationMapper = registrationMapper;
        this.missingCacheService = missingCacheService;
    }

    public PageInfo<ActivityDTO> list(ActivityQueryDTO query, int pageNum, int pageSize, User current) {
        requireAdmin(current);
        validatePage(pageNum, pageSize);
        ActivityQueryDTO normalized = normalizeQuery(query);
        PageHelper.startPage(pageNum, pageSize);
        return new PageInfo<>(activityMapper.selectAdminList(normalized));
    }

    public ActivityDTO detail(Long activityId, User current) {
        requireAdmin(current);
        return requiredActivity(activityId);
    }

    @Transactional
    @CacheEvict(cacheNames = CacheName.ACTIVITY_LIST, allEntries = true)
    public ActivityDTO create(AdminActivitySaveDTO dto, User current) {
        requireAdmin(current);
        String status = normalizeStatus(dto.status());
        if (!ActivityStatus.DRAFT.equals(status)) {
            throw new BizException("新建活动必须先保存为草稿", 400);
        }
        validateActivity(dto);
        CommunityActivity activity = toEntity(null, dto, status);
        if (activityMapper.insert(activity) != 1) {
            throw new BizException("活动创建失败", 500);
        }
        // 可能有人提前猜中过未来的自增 ID；事务提交后清除旧缺失标记。
        missingCacheService.clearActivityMissing(activity.getId());
        return requiredActivity(activity.getId());
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheName.ACTIVITY_LIST, allEntries = true),
            @CacheEvict(cacheNames = CacheName.ACTIVITY_DETAIL, key = "#activityId")
    })
    public ActivityDTO update(Long activityId, AdminActivitySaveDTO dto, User current) {
        requireAdmin(current);
        ActivityDTO existing = requiredActivity(activityId);
        if (!ActivityStatus.DRAFT.equals(existing.getStatus())
                && !ActivityStatus.REGISTRATING.equals(existing.getStatus())) {
            throw new BizException("进行中或已结束的活动不能修改", 409);
        }
        String requestStatus = normalizeStatus(dto.status());
        if (!existing.getStatus().equals(requestStatus)) {
            throw new BizException("请使用状态接口单独推进活动状态", 400);
        }
        validateActivity(dto);
        if (dto.maxParticipants() < existing.getCurrentParticipants()) {
            throw new BizException("人数上限不能小于当前报名人数", 400);
        }
        CommunityActivity activity = toEntity(activityId, dto, existing.getStatus());
        if (activityMapper.update(activity) != 1) {
            throw new BizException("活动修改失败，状态可能已经变化", 409);
        }
        missingCacheService.clearActivityMissing(activityId);
        return requiredActivity(activityId);
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheName.ACTIVITY_LIST, allEntries = true),
            @CacheEvict(cacheNames = CacheName.ACTIVITY_DETAIL, key = "#activityId")
    })
    public ActivityDTO updateStatus(Long activityId, String requestedStatus, User current) {
        requireAdmin(current);
        ActivityDTO activity = requiredActivity(activityId);
        String target = normalizeStatus(requestedStatus);
        if (!ActivityStatus.canTransit(activity.getStatus(), target)) {
            throw new BizException("活动状态只能向前推进，已结束活动不能重新开放", 409);
        }
        LocalDateTime now = LocalDateTime.now();
        if (ActivityStatus.REGISTRATING.equals(target) && now.isAfter(activity.getRegistrationEnd())) {
            throw new BizException("报名结束时间已过，不能发布活动", 400);
        }
        if (ActivityStatus.IN_PROGRESS.equals(target)
                && (now.isBefore(activity.getActivityStart()) || now.isAfter(activity.getActivityEnd()))) {
            throw new BizException("只有在活动时间内才能切换为进行中", 400);
        }
        if (ActivityStatus.REGISTRATING.equals(activity.getStatus())
                && ActivityStatus.ENDED.equals(target)
                && now.isBefore(activity.getActivityEnd())) {
            throw new BizException("活动尚未结束，不能跳过进行中状态", 400);
        }
        if (activityMapper.updateStatus(activityId, activity.getStatus(), target) != 1) {
            throw new BizException("活动状态修改失败，请刷新后重试", 409);
        }
        missingCacheService.clearActivityMissing(activityId);
        return requiredActivity(activityId);
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheName.ACTIVITY_LIST, allEntries = true),
            @CacheEvict(cacheNames = CacheName.ACTIVITY_DETAIL, key = "#activityId")
    })
    public boolean delete(Long activityId, User current) {
        requireAdmin(current);
        ActivityDTO activity = requiredActivity(activityId);
        if (!ActivityStatus.DRAFT.equals(activity.getStatus())
                || activity.getCurrentParticipants() != 0) {
            throw new BizException("只有无人报名的草稿活动可以删除", 409);
        }
        if (activityMapper.softDeleteDraft(activityId) != 1) {
            throw new BizException("活动删除失败，请刷新后重试", 409);
        }
        // 删除后直接留下短期缺失标记，后续猜 ID 请求无需再次访问数据库。
        missingCacheService.markActivityMissing(activityId);
        return true;
    }

    public PageInfo<ActivityRegistrationDTO> registrations(Long activityId, String checkInStatus,
                                                            int pageNum, int pageSize, User current) {
        requireAdmin(current);
        requiredActivity(activityId);
        validatePage(pageNum, pageSize);
        String normalized = normalizeCheckInStatus(checkInStatus);
        PageHelper.startPage(pageNum, pageSize);
        return new PageInfo<>(registrationMapper.selectByActivity(activityId, normalized));
    }

    private CommunityActivity toEntity(Long id, AdminActivitySaveDTO dto, String status) {
        LocalDateTime now = LocalDateTime.now();
        CommunityActivity activity = new CommunityActivity();
        activity.setId(id);
        activity.setTitle(dto.title().trim());
        activity.setCoverUrl(normalizeNullable(dto.coverUrl()));
        activity.setContent(normalizeNullable(dto.content()));
        activity.setLocation(dto.location().trim());
        activity.setRegistrationStart(dto.registrationStart());
        activity.setRegistrationEnd(dto.registrationEnd());
        activity.setActivityStart(dto.activityStart());
        activity.setActivityEnd(dto.activityEnd());
        activity.setMaxParticipants(dto.maxParticipants());
        activity.setCurrentParticipants(0);
        activity.setStatus(status);
        activity.setCreateTime(now);
        activity.setUpdateTime(now);
        activity.setDeleted(0);
        return activity;
    }

    private void validateActivity(AdminActivitySaveDTO dto) {
        if (!dto.registrationStart().isBefore(dto.registrationEnd())) {
            throw new BizException("报名开始时间必须早于报名结束时间", 400);
        }
        if (dto.registrationEnd().isAfter(dto.activityStart())) {
            throw new BizException("报名结束时间不能晚于活动开始时间", 400);
        }
        if (!dto.activityStart().isBefore(dto.activityEnd())) {
            throw new BizException("活动开始时间必须早于活动结束时间", 400);
        }
    }

    private ActivityDTO requiredActivity(Long activityId) {
        if (activityId == null || activityId <= 0) {
            throw new BizException("活动ID不合法", 400);
        }
        ActivityDTO activity = activityMapper.selectAdminById(activityId);
        if (activity == null) {
            throw new BizException("活动不存在", 404);
        }
        return activity;
    }

    private ActivityQueryDTO normalizeQuery(ActivityQueryDTO query) {
        ActivityQueryDTO normalized = new ActivityQueryDTO();
        if (query != null) {
            normalized.setTitle(normalizeNullable(query.getTitle()));
            normalized.setStatus(query.getStatus() == null || query.getStatus().isBlank()
                    ? null : normalizeStatus(query.getStatus()));
        }
        return normalized;
    }

    private String normalizeStatus(String status) {
        String normalized = status == null ? null : status.trim().toUpperCase();
        if (!ActivityStatus.isSupported(normalized)) {
            throw new BizException("不支持的活动状态", 400);
        }
        return normalized;
    }

    private String normalizeCheckInStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        String normalized = status.trim().toUpperCase();
        if (!CheckInStatus.NOT_CHECKED_IN.equals(normalized)
                && !CheckInStatus.CHECKED_IN.equals(normalized)) {
            throw new BizException("不支持的签到状态", 400);
        }
        return normalized;
    }

    private String normalizeNullable(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private void validatePage(int pageNum, int pageSize) {
        if (pageNum < 1 || pageSize < 1 || pageSize > 100) {
            throw new BizException("分页参数不合法，pageSize范围为1-100", 400);
        }
    }

    private void requireAdmin(User current) {
        if (current == null || current.getId() == null || !"ADMIN".equals(current.getRole())) {
            throw new BizException("仅管理员可以管理社区活动", 403);
        }
    }
}
