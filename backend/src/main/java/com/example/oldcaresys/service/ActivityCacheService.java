package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.CacheName;
import com.example.oldcaresys.entity.DTO.ActivityDTO;
import com.example.oldcaresys.mapper.ActivityMapper;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

/**
 * 会员端活动热点缓存查询层。
 * 单独拆成 Bean，避免业务 Service 内部调用绕过 Spring Cache 代理。
 */
@Service
public class ActivityCacheService {

    private final ActivityMapper activityMapper;
    private final MissingResourceCacheService missingCacheService;

    public ActivityCacheService(ActivityMapper activityMapper,
                                MissingResourceCacheService missingCacheService) {
        this.activityMapper = activityMapper;
        this.missingCacheService = missingCacheService;
    }

    @Cacheable(cacheNames = CacheName.ACTIVITY_LIST,
            key = "(#keyword == null ? 'ALL' : #keyword) + ':' + "
                    + "(#status == null ? 'ALL' : #status) + ':' + #pageNum + ':' + #pageSize",
            sync = true)
    public PageInfo<ActivityDTO> list(String status, String keyword, int pageNum, int pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        // 空 PageInfo 是有效结果，会正常进入缓存，避免相同无结果搜索反复查询数据库。
        return new PageInfo<>(activityMapper.selectMemberList(status, keyword));
    }

    @Cacheable(cacheNames = CacheName.ACTIVITY_DETAIL, key = "#activityId", sync = true)
    public ActivityDTO detail(Long activityId) {
        if (missingCacheService.isActivityMissing(activityId)) {
            throw new BizException("活动不存在", 404);
        }
        ActivityDTO activity = activityMapper.selectMemberById(activityId);
        if (activity == null) {
            // 异常本身不会被 @Cacheable 保存，另写 5 分钟缺失标记以减少重复查库。
            missingCacheService.markActivityMissing(activityId);
            throw new BizException("活动不存在", 404);
        }
        // 管理员刚发布活动时可能存在旧缺失标记，查到真实数据后再做一次兜底清理。
        missingCacheService.clearActivityMissing(activityId);
        return activity;
    }
}
