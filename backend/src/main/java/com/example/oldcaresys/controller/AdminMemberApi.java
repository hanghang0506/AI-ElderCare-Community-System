package com.example.oldcaresys.controller;

import com.example.oldcaresys.annotation.OperationLog;
import com.example.oldcaresys.common.JsonResult;
import com.example.oldcaresys.entity.DTO.AdminResetPasswordDTO;
import com.example.oldcaresys.entity.DTO.MemberDetailDTO;
import com.example.oldcaresys.entity.DTO.MemberListItemDTO;
import com.example.oldcaresys.entity.DTO.MemberQueryDTO;
import com.example.oldcaresys.entity.DTO.UpdateMemberLevelDTO;
import com.example.oldcaresys.entity.DTO.UpdateMemberStatusDTO;
import com.example.oldcaresys.service.MemberManagementService;
import com.example.oldcaresys.util.AudienceUtils;
import com.github.pagehelper.PageInfo;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 管理端会员管理接口。 */
@Validated
@RestController
@RequestMapping("/api/admin/members")
public class AdminMemberApi {

    private final MemberManagementService memberService;

    public AdminMemberApi(MemberManagementService memberService) {
        this.memberService = memberService;
    }

    @GetMapping
    public JsonResult<PageInfo<MemberListItemDTO>> list(MemberQueryDTO query,
                                                        @RequestParam(defaultValue = "1") @Min(1) int pageNum,
                                                        @RequestParam(defaultValue = "10") @Min(1) @Max(100) int pageSize) {
        return JsonResult.ok(memberService.list(query, pageNum, pageSize, AudienceUtils.get()));
    }

    @GetMapping("/{memberId}")
    public JsonResult<MemberDetailDTO> detail(@PathVariable Long memberId) {
        return JsonResult.ok(memberService.detail(memberId, AudienceUtils.get()));
    }

    @OperationLog(value = "修改会员状态", targetIdEl = "#memberId")
    @PatchMapping("/{memberId}/status")
    public JsonResult<Boolean> updateStatus(@PathVariable Long memberId,
                                            @Valid @RequestBody UpdateMemberStatusDTO request) {
        memberService.updateStatus(memberId, request.status(), AudienceUtils.get());
        return JsonResult.ok(true);
    }

    @OperationLog(value = "调整会员等级", targetIdEl = "#memberId")
    @PatchMapping("/{memberId}/level")
    public JsonResult<Boolean> updateLevel(@PathVariable Long memberId,
                                           @Valid @RequestBody UpdateMemberLevelDTO request) {
        memberService.updateLevel(memberId, request.memberLevel(), AudienceUtils.get());
        return JsonResult.ok(true);
    }

    @OperationLog(value = "管理员重置会员密码", targetIdEl = "#memberId", logArgs = false)
    @PostMapping("/{memberId}/reset-password")
    public JsonResult<Boolean> resetPassword(@PathVariable Long memberId,
                                             @Valid @RequestBody AdminResetPasswordDTO request) {
        memberService.resetPassword(memberId, request, AudienceUtils.get());
        return JsonResult.ok(true);
    }
}
