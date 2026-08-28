package com.example.oldcaresys.controller;

import com.example.oldcaresys.annotation.OperationLog;
import com.example.oldcaresys.common.JsonResult;
import com.example.oldcaresys.entity.DTO.AdminAdjustPointsDTO;
import com.example.oldcaresys.entity.DTO.PointsBalanceDTO;
import com.example.oldcaresys.entity.DTO.PointsChangeResultDTO;
import com.example.oldcaresys.entity.DTO.PointsRecordDTO;
import com.example.oldcaresys.service.PointsService;
import com.example.oldcaresys.util.AudienceUtils;
import com.github.pagehelper.PageInfo;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 会员积分查询和管理员人工调整接口。 */
@RestController
@RequestMapping("/api")
public class PointsApi {

    private final PointsService pointsService;

    public PointsApi(PointsService pointsService) {
        this.pointsService = pointsService;
    }

    @GetMapping("/member/points/balance")
    public JsonResult<PointsBalanceDTO> balance() {
        return JsonResult.ok(pointsService.balance(AudienceUtils.get()));
    }

    @GetMapping("/member/points/records")
    public JsonResult<PageInfo<PointsRecordDTO>> records(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return JsonResult.ok(pointsService.records(AudienceUtils.get(), pageNum, pageSize));
    }

    @OperationLog(value = "管理员调整会员积分", targetIdEl = "#memberId", logResult = true)
    @PostMapping("/admin/members/{memberId}/points/adjust")
    public JsonResult<PointsChangeResultDTO> adjust(
            @PathVariable Long memberId,
            @Valid @RequestBody AdminAdjustPointsDTO dto) {
        return JsonResult.ok(pointsService.adjustByAdmin(memberId, dto, AudienceUtils.get()));
    }
}
