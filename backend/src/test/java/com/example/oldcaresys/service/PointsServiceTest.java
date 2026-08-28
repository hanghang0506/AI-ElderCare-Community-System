package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.PointsType;
import com.example.oldcaresys.common.constant.SysConfigKey;
import com.example.oldcaresys.entity.DTO.AdminAdjustPointsDTO;
import com.example.oldcaresys.entity.DTO.PointsChangeResultDTO;
import com.example.oldcaresys.entity.PointsBatch;
import com.example.oldcaresys.entity.PointsLedger;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.mapper.PointsMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PointsServiceTest {

    @Mock
    private PointsMapper pointsMapper;
    @Mock
    private SysConfigService sysConfigService;

    @Test
    void registerBonusWritesBalanceLedgerAndExpiringBatch() {
        PointsService service = new PointsService(pointsMapper, sysConfigService);
        when(sysConfigService.getInt(SysConfigKey.REGISTER_BONUS_POINTS)).thenReturn(100);
        when(sysConfigService.getInt(SysConfigKey.POINTS_VALIDITY_DAYS)).thenReturn(365);
        when(pointsMapper.selectBalanceForUpdate(9L)).thenReturn(0);
        when(pointsMapper.atomicAdd(9L, 100)).thenReturn(1);
        when(pointsMapper.selectBalance(9L)).thenReturn(100);
        doAnswer(invocation -> {
            PointsLedger ledger = invocation.getArgument(0);
            ledger.setId(21L);
            return 1;
        }).when(pointsMapper).insertLedger(any(PointsLedger.class));
        when(pointsMapper.insertBatch(any(PointsBatch.class))).thenReturn(1);

        PointsChangeResultDTO result = service.grantRegisterBonus(9L);

        assertEquals(21L, result.ledgerId());
        assertEquals(100, result.balanceAfter());
        assertFalse(result.duplicate());
        ArgumentCaptor<PointsBatch> batchCaptor = ArgumentCaptor.forClass(PointsBatch.class);
        verify(pointsMapper).insertBatch(batchCaptor.capture());
        assertEquals(100, batchCaptor.getValue().getRemainingPoints());
        assertTrue(batchCaptor.getValue().getExpiresAt() != null);
    }

    @Test
    void repeatedBusinessKeyReturnsOriginalResultWithoutChangingBalance() {
        PointsService service = new PointsService(pointsMapper, sysConfigService);
        when(sysConfigService.getInt(SysConfigKey.REGISTER_BONUS_POINTS)).thenReturn(100);
        when(sysConfigService.getInt(SysConfigKey.POINTS_VALIDITY_DAYS)).thenReturn(365);
        when(pointsMapper.selectBalanceForUpdate(9L)).thenReturn(100);
        PointsLedger existing = new PointsLedger();
        existing.setId(21L);
        existing.setUserId(9L);
        existing.setBalanceAfter(100);
        when(pointsMapper.selectLedgerByIdempotencyKey("REGISTER:9")).thenReturn(existing);

        PointsChangeResultDTO result = service.grantRegisterBonus(9L);

        assertTrue(result.duplicate());
        assertEquals(21L, result.ledgerId());
        verify(pointsMapper, never()).atomicAdd(any(), eq(100));
        verify(pointsMapper, never()).insertLedger(any());
    }

    @Test
    void adminDeductionConsumesAvailableBatchAndNeverProducesNegativeBalance() {
        PointsService service = new PointsService(pointsMapper, sysConfigService);
        User admin = admin();
        PointsBatch batch = new PointsBatch();
        batch.setId(31L);
        batch.setRemainingPoints(100);
        when(pointsMapper.selectBalanceForUpdate(9L)).thenReturn(100);
        when(pointsMapper.selectDueBatchesForUpdate(eq(9L), any())).thenReturn(List.of());
        when(pointsMapper.atomicDeduct(9L, 30)).thenReturn(1);
        when(pointsMapper.selectAvailableBatchesForUpdate(eq(9L), any())).thenReturn(List.of(batch));
        when(pointsMapper.consumeBatch(31L, 30)).thenReturn(1);
        when(pointsMapper.selectBalance(9L)).thenReturn(70);
        doAnswer(invocation -> {
            PointsLedger ledger = invocation.getArgument(0);
            ledger.setId(22L);
            return 1;
        }).when(pointsMapper).insertLedger(any(PointsLedger.class));

        PointsChangeResultDTO result = service.adjustByAdmin(9L,
                new AdminAdjustPointsDTO(-30, "违规积分扣减", "request-0001"), admin);

        assertEquals(70, result.balanceAfter());
        ArgumentCaptor<PointsLedger> ledgerCaptor = ArgumentCaptor.forClass(PointsLedger.class);
        verify(pointsMapper).insertLedger(ledgerCaptor.capture());
        assertEquals(-30, ledgerCaptor.getValue().getChangeAmount());
        assertEquals(PointsType.ADMIN_ADJUST, ledgerCaptor.getValue().getType());
    }

    @Test
    void insufficientBalanceReturnsBusinessErrorBeforeBatchConsumption() {
        PointsService service = new PointsService(pointsMapper, sysConfigService);
        when(pointsMapper.selectBalanceForUpdate(9L)).thenReturn(10);
        when(pointsMapper.selectDueBatchesForUpdate(eq(9L), any())).thenReturn(List.of());
        when(pointsMapper.atomicDeduct(9L, 30)).thenReturn(0);

        BizException exception = assertThrows(BizException.class, () -> service.adjustByAdmin(9L,
                new AdminAdjustPointsDTO(-30, "测试余额不足", "request-0002"), admin()));

        assertEquals(400, exception.getCode());
        assertEquals("积分余额不足", exception.getMessage());
        verify(pointsMapper, never()).consumeBatch(any(), any(Integer.class));
    }

    private User admin() {
        User admin = new User();
        admin.setId(1L);
        admin.setRole("ADMIN");
        return admin;
    }
}
