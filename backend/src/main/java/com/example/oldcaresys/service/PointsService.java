package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.PointsType;
import com.example.oldcaresys.common.constant.SysConfigKey;
import com.example.oldcaresys.entity.DTO.AdminAdjustPointsDTO;
import com.example.oldcaresys.entity.DTO.AppointmentPointsSourceDTO;
import com.example.oldcaresys.entity.DTO.PointsBalanceDTO;
import com.example.oldcaresys.entity.DTO.PointsChangeResultDTO;
import com.example.oldcaresys.entity.DTO.PointsRecordDTO;
import com.example.oldcaresys.entity.PointsBatch;
import com.example.oldcaresys.entity.PointsLedger;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.mapper.PointsMapper;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 积分领域服务。
 * 所有积分入口统一经过这里，保证余额、流水和积分批次在同一事务内完成。
 */
@Service
public class PointsService {

    private static final int MAX_SINGLE_CHANGE = 1_000_000;

    private final PointsMapper pointsMapper;
    private final SysConfigService sysConfigService;

    public PointsService(PointsMapper pointsMapper, SysConfigService sysConfigService) {
        this.pointsMapper = pointsMapper;
        this.sysConfigService = sysConfigService;
    }

    /** 注册赠送：同一用户无论重试多少次，只会成功记账一次。 */
    @Transactional
    public PointsChangeResultDTO grantRegisterBonus(Long userId) {
        int amount = configuredReward(SysConfigKey.REGISTER_BONUS_POINTS);
        return grant(userId, amount, PointsType.REGISTER, userId,
                "REGISTER:" + userId, "注册赠送积分", null, rewardExpiresAt());
    }

    /** 活动签到赠送；必须先存在已签到的报名记录。 */
    @Transactional
    public PointsChangeResultDTO grantCheckInBonus(Long registrationId) {
        Long userId = pointsMapper.selectCheckedInUserId(registrationId);
        if (userId == null) {
            throw new BizException("签到记录不存在或尚未签到", 404);
        }
        int amount = configuredReward(SysConfigKey.CHECKIN_BONUS_POINTS);
        return grant(userId, amount, PointsType.CHECKIN, registrationId,
                "CHECKIN:" + registrationId, "活动签到奖励", null, rewardExpiresAt());
    }

    /** 健康评测赠送；结果 ID 是天然的业务幂等键。 */
    @Transactional
    public PointsChangeResultDTO grantAssessmentBonus(Long resultId) {
        Long userId = pointsMapper.selectAssessmentUserId(resultId);
        if (userId == null) {
            throw new BizException("健康评测结果不存在", 404);
        }
        int amount = configuredReward(SysConfigKey.ASSESSMENT_BONUS_POINTS);
        return grant(userId, amount, PointsType.ASSESSMENT, resultId,
                "ASSESSMENT:" + resultId, "完成健康评测奖励", null, rewardExpiresAt());
    }

    /** 预约按套餐积分价格扣减；预约重复提交不会重复扣分。 */
    @Transactional
    public PointsChangeResultDTO deductAppointmentPoints(Long appointmentId) {
        AppointmentPointsSourceDTO source = pointsMapper.selectAppointmentPointsSource(appointmentId);
        if (source == null) {
            throw new BizException("预约或可用套餐不存在", 404);
        }
        requirePositiveAmount(source.getPrice());
        return deduct(source.getUserId(), source.getPrice(), PointsType.APPOINTMENT_DEDUCT,
                appointmentId, "APPOINTMENT:" + appointmentId, "体检预约扣减", null);
    }

    /**
     * 取消预约退分。退回积分形成一个新的可追踪批次，并使用当前配置的有效期；
     * appointmentId 同时是幂等键，重复取消不会重复退分。
     */
    @Transactional
    public PointsChangeResultDTO refundAppointmentPoints(Long appointmentId) {
        AppointmentPointsSourceDTO source = pointsMapper.selectCanceledAppointmentPointsSource(appointmentId);
        if (source == null) {
            throw new BizException("已取消的预约不存在", 404);
        }
        requirePositiveAmount(source.getPrice());
        return grant(source.getUserId(), source.getPrice(), PointsType.APPOINTMENT_REFUND,
                appointmentId, "APPOINTMENT_REFUND:" + appointmentId,
                "取消体检预约退还", null, rewardExpiresAt());
    }

    /** 管理员人工调整，requestId 由调用端生成，用于防止重复提交。 */
    @Transactional
    public PointsChangeResultDTO adjustByAdmin(Long memberId, AdminAdjustPointsDTO dto, User operator) {
        requireAdmin(operator);
        if (dto == null || dto.changeAmount() == null || dto.changeAmount() == 0) {
            throw new BizException("积分调整值不能为0", 400);
        }
        if (Math.abs((long) dto.changeAmount()) > MAX_SINGLE_CHANGE) {
            throw new BizException("单次积分调整不能超过" + MAX_SINGLE_CHANGE, 400);
        }
        if (dto.requestId() == null || dto.requestId().isBlank()
                || dto.reason() == null || dto.reason().isBlank()) {
            throw new BizException("请求幂等ID和积分调整原因不能为空", 400);
        }
        String key = "ADMIN:" + dto.requestId().trim();
        String reason = dto.reason().trim();
        if (dto.changeAmount() > 0) {
            return grant(memberId, dto.changeAmount(), PointsType.ADMIN_ADJUST, memberId,
                    key, reason, operator.getId(), rewardExpiresAt());
        }
        return deduct(memberId, -dto.changeAmount(), PointsType.ADMIN_ADJUST, memberId,
                key, reason, operator.getId());
    }

    public PointsBalanceDTO balance(User current) {
        Long userId = requireMember(current);
        Integer balance = pointsMapper.selectBalance(userId);
        if (balance == null) {
            throw new BizException("会员不存在", 404);
        }
        return new PointsBalanceDTO(userId, balance);
    }

    public PageInfo<PointsRecordDTO> records(User current, int pageNum, int pageSize) {
        Long userId = requireMember(current);
        if (pageNum < 1 || pageSize < 1 || pageSize > 100) {
            throw new BizException("分页参数不合法，pageSize范围为1-100", 400);
        }
        PageHelper.startPage(pageNum, pageSize);
        return new PageInfo<>(pointsMapper.selectRecordsByUserId(userId));
    }

    /**
     * 清理某个会员的到期批次。该方法由另一个 Spring Bean 调用，事务代理才会生效。
     */
    @Transactional
    public int expireDueForUser(Long userId, LocalDateTime now) {
        Integer balance = pointsMapper.selectBalanceForUpdate(userId);
        if (balance == null) {
            return 0;
        }
        return expireDueBatchesLocked(userId, now);
    }

    private PointsChangeResultDTO grant(Long userId, int amount, String type, Long bizId,
                                        String idempotencyKey, String reason, Long operatorId,
                                        LocalDateTime expiresAt) {
        requirePositiveAmount(amount);
        validateCommon(userId, type, idempotencyKey);
        lockMember(userId);

        PointsLedger existing = findDuplicate(userId, idempotencyKey);
        if (existing != null) {
            return duplicateResult(existing);
        }
        if (pointsMapper.atomicAdd(userId, amount) != 1) {
            throw new BizException("积分增加失败", 500);
        }
        int balanceAfter = requiredBalance(userId);
        LocalDateTime now = LocalDateTime.now();
        PointsLedger ledger = createLedger(userId, amount, balanceAfter, type, bizId,
                idempotencyKey, reason, operatorId, now);

        PointsBatch batch = new PointsBatch();
        batch.setUserId(userId);
        batch.setSourceLedgerId(ledger.getId());
        batch.setOriginalPoints(amount);
        batch.setRemainingPoints(amount);
        batch.setExpiresAt(expiresAt);
        batch.setStatus("ACTIVE");
        batch.setCreateTime(now);
        batch.setUpdateTime(now);
        if (pointsMapper.insertBatch(batch) != 1) {
            throw new BizException("积分批次创建失败", 500);
        }
        return new PointsChangeResultDTO(ledger.getId(), balanceAfter, false);
    }

    private PointsChangeResultDTO deduct(Long userId, int amount, String type, Long bizId,
                                         String idempotencyKey, String reason, Long operatorId) {
        requirePositiveAmount(amount);
        validateCommon(userId, type, idempotencyKey);
        lockMember(userId);

        PointsLedger existing = findDuplicate(userId, idempotencyKey);
        if (existing != null) {
            return duplicateResult(existing);
        }

        LocalDateTime now = LocalDateTime.now();
        // 先处理已过期批次，防止过期积分在本次请求中被消费。
        expireDueBatchesLocked(userId, now);
        if (pointsMapper.atomicDeduct(userId, amount) != 1) {
            throw new BizException("积分余额不足", 400);
        }
        consumeBatches(userId, amount, now);
        int balanceAfter = requiredBalance(userId);
        PointsLedger ledger = createLedger(userId, -amount, balanceAfter, type, bizId,
                idempotencyKey, reason, operatorId, now);
        return new PointsChangeResultDTO(ledger.getId(), balanceAfter, false);
    }

    /** 按“最早过期优先、永久积分最后”的顺序消费正向积分批次。 */
    private void consumeBatches(Long userId, int amount, LocalDateTime now) {
        int remaining = amount;
        List<PointsBatch> batches = pointsMapper.selectAvailableBatchesForUpdate(userId, now);
        for (PointsBatch batch : batches) {
            if (remaining == 0) {
                break;
            }
            int consumed = Math.min(remaining, batch.getRemainingPoints());
            if (pointsMapper.consumeBatch(batch.getId(), consumed) != 1) {
                throw new BizException("积分批次扣减失败", 500);
            }
            remaining -= consumed;
        }
        if (remaining != 0) {
            throw new BizException("积分余额与积分批次不一致", 500);
        }
    }

    /** 调度和扣分都会复用此逻辑；expiresAt=null 的历史永久批次不会被查出。 */
    private int expireDueBatchesLocked(Long userId, LocalDateTime now) {
        int count = 0;
        for (PointsBatch batch : pointsMapper.selectDueBatchesForUpdate(userId, now)) {
            int amount = batch.getRemainingPoints();
            String key = "EXPIRE:" + batch.getId();
            if (findDuplicate(userId, key) != null) {
                if (pointsMapper.expireBatch(batch.getId()) == 1) {
                    count++;
                }
                continue;
            }
            if (pointsMapper.atomicDeduct(userId, amount) != 1) {
                throw new BizException("到期积分余额校验失败", 500);
            }
            int balanceAfter = requiredBalance(userId);
            createLedger(userId, -amount, balanceAfter, PointsType.EXPIRE, batch.getId(),
                    key, "积分到期", null, now);
            if (pointsMapper.expireBatch(batch.getId()) != 1) {
                throw new BizException("到期积分批次更新失败", 500);
            }
            count++;
        }
        return count;
    }

    private PointsLedger createLedger(Long userId, int amount, int balanceAfter, String type,
                                      Long bizId, String key, String reason, Long operatorId,
                                      LocalDateTime now) {
        PointsLedger ledger = new PointsLedger();
        ledger.setUserId(userId);
        ledger.setChangeAmount(amount);
        ledger.setBalanceAfter(balanceAfter);
        ledger.setType(type);
        ledger.setBizId(bizId);
        ledger.setIdempotencyKey(key);
        ledger.setReason(reason);
        ledger.setOperatorId(operatorId);
        ledger.setCreateTime(now);
        if (pointsMapper.insertLedger(ledger) != 1 || ledger.getId() == null) {
            throw new BizException("积分流水写入失败", 500);
        }
        return ledger;
    }

    private PointsLedger findDuplicate(Long userId, String key) {
        PointsLedger existing = pointsMapper.selectLedgerByIdempotencyKey(key);
        if (existing != null && !Objects.equals(existing.getUserId(), userId)) {
            throw new BizException("积分请求标识已被其他业务使用", 409);
        }
        return existing;
    }

    private PointsChangeResultDTO duplicateResult(PointsLedger ledger) {
        return new PointsChangeResultDTO(ledger.getId(), ledger.getBalanceAfter(), true);
    }

    private void lockMember(Long userId) {
        if (pointsMapper.selectBalanceForUpdate(userId) == null) {
            throw new BizException("会员不存在", 404);
        }
    }

    private int requiredBalance(Long userId) {
        Integer balance = pointsMapper.selectBalance(userId);
        if (balance == null) {
            throw new BizException("会员不存在", 404);
        }
        return balance;
    }

    private int configuredReward(String key) {
        int amount = sysConfigService.getInt(key);
        requirePositiveAmount(amount);
        return amount;
    }

    private LocalDateTime rewardExpiresAt() {
        int days = sysConfigService.getInt(SysConfigKey.POINTS_VALIDITY_DAYS);
        if (days <= 0 || days > 3650) {
            throw new BizException("积分有效期配置必须在1-3650天之间", 500);
        }
        return LocalDateTime.now().plusDays(days);
    }

    private void requirePositiveAmount(Integer amount) {
        if (amount == null || amount <= 0 || amount > MAX_SINGLE_CHANGE) {
            throw new BizException("积分数量必须在1-" + MAX_SINGLE_CHANGE + "之间", 400);
        }
    }

    private void validateCommon(Long userId, String type, String key) {
        if (userId == null) {
            throw new BizException("会员ID不能为空", 400);
        }
        if (type == null || type.isBlank() || key == null || key.isBlank() || key.length() > 100) {
            throw new BizException("积分业务参数不合法", 400);
        }
    }

    private Long requireMember(User current) {
        if (current == null || current.getId() == null || !"MEMBER".equals(current.getRole())) {
            throw new BizException("仅会员可以查看自己的积分", 403);
        }
        return current.getId();
    }

    private void requireAdmin(User current) {
        if (current == null || current.getId() == null || !"ADMIN".equals(current.getRole())) {
            throw new BizException("仅管理员可以调整积分", 403);
        }
    }
}
