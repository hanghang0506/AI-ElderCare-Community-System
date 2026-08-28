package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.ActivityStatus;
import com.example.oldcaresys.common.constant.CacheName;
import com.example.oldcaresys.common.constant.CheckInStatus;
import com.example.oldcaresys.common.constant.ActivityRegistrationStatus;
import com.example.oldcaresys.entity.ActivityRegistration;
import com.example.oldcaresys.entity.DTO.ActivityCheckInResultDTO;
import com.example.oldcaresys.entity.DTO.ActivityCancellationResultDTO;
import com.example.oldcaresys.entity.DTO.ActivityDTO;
import com.example.oldcaresys.entity.DTO.ActivityRegistrationResultDTO;
import com.example.oldcaresys.entity.DTO.ActivityRegistrationStatusDTO;
import com.example.oldcaresys.entity.DTO.MyActivityDTO;
import com.example.oldcaresys.entity.DTO.PointsChangeResultDTO;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.mapper.ActivityMapper;
import com.example.oldcaresys.mapper.ActivityRegistrationMapper;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/** 会员活动浏览、报名、本人活动和签到业务。 */
@Service
public class MemberActivityService {

    private final ActivityMapper activityMapper;
    private final ActivityRegistrationMapper registrationMapper;
    private final ActivityCacheService cacheService;
    private final PointsService pointsService;
    private final NotificationService notificationService;

    public MemberActivityService(ActivityMapper activityMapper,
                                 ActivityRegistrationMapper registrationMapper,
                                 ActivityCacheService cacheService,
                                 PointsService pointsService,
                                 NotificationService notificationService) {
        this.activityMapper = activityMapper;
        this.registrationMapper = registrationMapper;
        this.cacheService = cacheService;
        this.pointsService = pointsService;
        this.notificationService = notificationService;
    }

    public PageInfo<ActivityDTO> list(User current, String status, String keyword, int pageNum, int pageSize) {
        requireMember(current);
        validatePage(pageNum, pageSize);
        return cacheService.list(normalizeMemberStatus(status), normalizeKeyword(keyword), pageNum, pageSize);
    }

    public ActivityDTO detail(User current, Long activityId) {
        requireMember(current);
        validateActivityId(activityId);
        return cacheService.detail(activityId);
    }

    public PageInfo<MyActivityDTO> mine(User current, String status, int pageNum, int pageSize) {
        Long userId = requireMember(current);
        validatePage(pageNum, pageSize);
        PageHelper.startPage(pageNum, pageSize);
        return new PageInfo<>(registrationMapper.selectMine(userId, normalizeMemberStatus(status)));
    }

    public ActivityRegistrationStatusDTO registrationStatus(User current, Long activityId) {
        Long userId = requireMember(current);
        validateActivityId(activityId);
        cacheService.detail(activityId);
        ActivityRegistration registration = registrationMapper.selectByUserAndActivity(userId, activityId);
        if (registration == null) {
            return new ActivityRegistrationStatusDTO(false, null, null, null);
        }
        return new ActivityRegistrationStatusDTO(true, registration.getId(),
                registration.getCheckInStatus(), registration.getCheckInTime());
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheName.ACTIVITY_LIST, allEntries = true),
            @CacheEvict(cacheNames = CacheName.ACTIVITY_DETAIL, key = "#activityId")
    })
    public ActivityRegistrationResultDTO register(User current, Long activityId) {
        Long userId = requireMember(current);
        validateActivityId(activityId);
        ActivityDTO activity = requiredAnyActivity(activityId);
        LocalDateTime now = LocalDateTime.now();
        validateRegistrationOpen(activity, now);

        // 唯一约束不会因取消而删除；重新报名时复用原记录，保留取消历史并避免唯一键冲突。
        ActivityRegistration existing = registrationMapper.selectAnyByUserAndActivity(userId, activityId);
        if (existing != null && ActivityRegistrationStatus.REGISTERED.equals(existing.getRegistrationStatus())) {
            throw new BizException("不能重复报名同一活动", 409);
        }

        ActivityRegistration registration;
        if (existing != null) {
            if (registrationMapper.reactivate(existing.getId(), now) != 1) {
                throw new BizException("报名状态已变化，请刷新后重试", 409);
            }
            registration = existing;
        } else {
            registration = new ActivityRegistration();
            registration.setUserId(userId);
            registration.setActivityId(activityId);
            registration.setRegistrationStatus(ActivityRegistrationStatus.REGISTERED);
            registration.setCheckInStatus(CheckInStatus.NOT_CHECKED_IN);
            registration.setCreateTime(now);
            registration.setUpdateTime(now);
            registration.setDeleted(0);
            try {
                registrationMapper.insert(registration);
            } catch (DuplicateKeyException e) {
                // 唯一索引负责兜住两个并发的相同报名请求。
                throw new BizException("不能重复报名同一活动", 409);
            }
        }

        if (activityMapper.incrementParticipants(activityId, now) != 1) {
            // 抛出运行时异常后，刚插入的报名记录会与人数更新一起回滚。
            // FOR UPDATE 是当前读，可看见竞争请求提交后的最新人数，而不是事务早期快照。
            ActivityDTO latest = activityMapper.selectAdminByIdForUpdate(activityId);
            if (latest == null) {
                throw new BizException("活动不存在", 404);
            }
            diagnoseRegistrationFailure(latest, now);
            throw new BizException("活动报名失败，请稍后重试", 409);
        }

        String notificationAction = existing == null ? "REGISTER" : "REREGISTER";
        notificationService.notifyActivityAfterCommit(userId, registration.getId(), notificationAction,
                "活动报名成功", "您已成功报名“" + activity.getTitle() + "”，请按时参加。");
        return new ActivityRegistrationResultDTO(registration.getId(), activityId,
                activityMapper.selectCurrentParticipants(activityId), false);
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheName.ACTIVITY_LIST, allEntries = true),
            @CacheEvict(cacheNames = CacheName.ACTIVITY_DETAIL, key = "#activityId")
    })
    public ActivityCancellationResultDTO cancel(User current, Long activityId) {
        Long userId = requireMember(current);
        validateActivityId(activityId);
        ActivityRegistration registration = registrationMapper
                .selectAnyByUserAndActivityForUpdate(userId, activityId);
        if (registration == null || !ActivityRegistrationStatus.REGISTERED.equals(registration.getRegistrationStatus())) {
            throw new BizException("您尚未报名该活动或报名已经取消", 409);
        }
        if (CheckInStatus.CHECKED_IN.equals(registration.getCheckInStatus())) {
            throw new BizException("活动已经签到，不能取消报名", 409);
        }

        ActivityDTO activity = requiredAnyActivity(activityId);
        LocalDateTime now = LocalDateTime.now();
        validateCancellationOpen(activity, now);
        if (registrationMapper.cancel(registration.getId(), now) != 1) {
            throw new BizException("报名状态已变化，请刷新后重试", 409);
        }
        if (activityMapper.decrementParticipants(activityId) != 1) {
            // 抛出异常后报名状态也会回滚，保证报名关系和活动人数始终一致。
            throw new BizException("活动名额释放失败，请稍后重试", 409);
        }

        notificationService.notifyActivityAfterCommit(userId, registration.getId(), "CANCEL",
                "活动报名已取消", "您已取消“" + activity.getTitle() + "”的活动报名。已释放活动名额。" );
        return new ActivityCancellationResultDTO(registration.getId(), activityId,
                activityMapper.selectCurrentParticipants(activityId), now);
    }

    @Transactional
    public ActivityCheckInResultDTO checkIn(User current, Long activityId) {
        Long userId = requireMember(current);
        validateActivityId(activityId);
        // 行锁让同一报名的并发签到顺序执行，后到请求能直接看到已签到状态。
        ActivityRegistration registration = registrationMapper.selectByUserAndActivityForUpdate(userId, activityId);
        if (registration == null) {
            throw new BizException("未报名该活动，不能签到", 400);
        }
        ActivityDTO activity = requiredAnyActivity(activityId);

        // 已签到请求仍进入积分幂等入口，可修复“签到状态存在但积分未到账”的历史异常数据。
        if (CheckInStatus.CHECKED_IN.equals(registration.getCheckInStatus())) {
            PointsChangeResultDTO points = pointsService.grantCheckInBonus(registration.getId());
            return checkInResult(registration, points);
        }

        LocalDateTime now = LocalDateTime.now();
        validateCheckInOpen(activity, now);
        if (registrationMapper.markCheckedIn(userId, activityId, now) != 1) {
            // 并发请求中，后到的请求可能看到第一笔已经提交，按幂等签到处理。
            registration = registrationMapper.selectByUserAndActivity(userId, activityId);
            if (registration != null && CheckInStatus.CHECKED_IN.equals(registration.getCheckInStatus())) {
                PointsChangeResultDTO points = pointsService.grantCheckInBonus(registration.getId());
                return checkInResult(registration, points);
            }
            validateCheckInOpen(requiredAnyActivity(activityId), LocalDateTime.now());
            throw new BizException("签到状态已变化，请刷新后重试", 409);
        }

        registration = registrationMapper.selectByUserAndActivity(userId, activityId);
        PointsChangeResultDTO points = pointsService.grantCheckInBonus(registration.getId());
        notificationService.notifyActivityAfterCommit(userId, registration.getId(), "CHECK_IN",
                "活动签到成功", "您已完成“" + activity.getTitle() + "”签到，奖励积分已到账。");
        return checkInResult(registration, points);
    }

    private ActivityCheckInResultDTO checkInResult(ActivityRegistration registration,
                                                    PointsChangeResultDTO points) {
        return new ActivityCheckInResultDTO(registration.getId(), registration.getActivityId(),
                registration.getCheckInTime(), points.ledgerId(), points.balanceAfter(), points.duplicate());
    }

    private ActivityDTO requiredAnyActivity(Long activityId) {
        ActivityDTO activity = activityMapper.selectAdminById(activityId);
        if (activity == null) {
            throw new BizException("活动不存在", 404);
        }
        return activity;
    }

    private void validateRegistrationOpen(ActivityDTO activity, LocalDateTime now) {
        if (!ActivityStatus.REGISTRATING.equals(activity.getStatus())) {
            throw new BizException("当前活动不在报名状态", 409);
        }
        if (now.isBefore(activity.getRegistrationStart())) {
            throw new BizException("活动报名尚未开始", 400);
        }
        if (now.isAfter(activity.getRegistrationEnd())) {
            throw new BizException("活动报名已经结束", 400);
        }
        if (activity.getCurrentParticipants() >= activity.getMaxParticipants()) {
            throw new BizException("活动报名人数已满", 409);
        }
    }

    private void diagnoseRegistrationFailure(ActivityDTO activity, LocalDateTime now) {
        validateRegistrationOpen(activity, now);
    }

    private void validateCheckInOpen(ActivityDTO activity, LocalDateTime now) {
        if (!ActivityStatus.IN_PROGRESS.equals(activity.getStatus())) {
            throw new BizException("活动不在进行中，不能签到", 400);
        }
        if (now.isBefore(activity.getActivityStart())) {
            throw new BizException("活动尚未开始，不能签到", 400);
        }
        if (now.isAfter(activity.getActivityEnd())) {
            throw new BizException("活动已经结束，不能签到", 400);
        }
    }

    private void validateCancellationOpen(ActivityDTO activity, LocalDateTime now) {
        if (!ActivityStatus.REGISTRATING.equals(activity.getStatus())) {
            throw new BizException("活动已停止报名，不能取消", 409);
        }
        if (now.isAfter(activity.getRegistrationEnd()) || !now.isBefore(activity.getActivityStart())) {
            throw new BizException("已超过可取消时间", 409);
        }
    }

    private String normalizeMemberStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        String normalized = status.trim().toUpperCase();
        if (!ActivityStatus.isSupported(normalized) || ActivityStatus.DRAFT.equals(normalized)) {
            throw new BizException("会员端不支持该活动状态", 400);
        }
        return normalized;
    }

    /** 统一搜索词，避免前后空格生成多个等价缓存 Key，并限制恶意超长关键词。 */
    private String normalizeKeyword(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }
        String normalized = keyword.trim();
        if (normalized.length() > 50) {
            throw new BizException("活动搜索关键词不能超过50个字符", 400);
        }
        return normalized;
    }

    private void validateActivityId(Long activityId) {
        if (activityId == null || activityId <= 0) {
            throw new BizException("活动ID不合法", 400);
        }
    }

    private void validatePage(int pageNum, int pageSize) {
        if (pageNum < 1 || pageSize < 1 || pageSize > 100) {
            throw new BizException("分页参数不合法，pageSize范围为1-100", 400);
        }
    }

    private Long requireMember(User current) {
        if (current == null || current.getId() == null || !"MEMBER".equals(current.getRole())) {
            throw new BizException("仅会员可以使用社区活动服务", 403);
        }
        return current.getId();
    }
}
