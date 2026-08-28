package com.example.oldcaresys.controller;

import com.example.oldcaresys.annotation.OperationLog;
import com.example.oldcaresys.common.JsonResult;
import com.example.oldcaresys.entity.DTO.ActivityDTO;
import com.example.oldcaresys.entity.DTO.ActivityQueryDTO;
import com.example.oldcaresys.entity.DTO.ActivityRegistrationDTO;
import com.example.oldcaresys.entity.DTO.AdminActivitySaveDTO;
import com.example.oldcaresys.entity.DTO.AdminActivityStatusDTO;
import com.example.oldcaresys.service.AdminActivityService;
import com.example.oldcaresys.util.AudienceUtils;
import com.github.pagehelper.PageInfo;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 管理端社区活动接口。 */
@Validated
@RestController
@RequestMapping("/api/admin/activities")
public class AdminActivityApi {

    private final AdminActivityService activityService;

    public AdminActivityApi(AdminActivityService activityService) {
        this.activityService = activityService;
    }

    @GetMapping
    public JsonResult<PageInfo<ActivityDTO>> list(ActivityQueryDTO query,
                                                  @RequestParam(defaultValue = "1") @Min(1) int pageNum,
                                                  @RequestParam(defaultValue = "10") @Min(1) @Max(100) int pageSize) {
        return JsonResult.ok(activityService.list(query, pageNum, pageSize, AudienceUtils.get()));
    }

    @GetMapping("/{activityId}")
    public JsonResult<ActivityDTO> detail(@PathVariable Long activityId) {
        return JsonResult.ok(activityService.detail(activityId, AudienceUtils.get()));
    }

    @OperationLog(value = "创建社区活动", logResult = true)
    @PostMapping
    public JsonResult<ActivityDTO> create(@Valid @RequestBody AdminActivitySaveDTO dto) {
        return JsonResult.ok(activityService.create(dto, AudienceUtils.get()));
    }

    @OperationLog(value = "修改社区活动", targetIdEl = "#activityId")
    @PutMapping("/{activityId}")
    public JsonResult<ActivityDTO> update(@PathVariable Long activityId,
                                          @Valid @RequestBody AdminActivitySaveDTO dto) {
        return JsonResult.ok(activityService.update(activityId, dto, AudienceUtils.get()));
    }

    @OperationLog(value = "推进活动状态", targetIdEl = "#activityId", logResult = true)
    @PatchMapping("/{activityId}/status")
    public JsonResult<ActivityDTO> updateStatus(@PathVariable Long activityId,
                                                @Valid @RequestBody AdminActivityStatusDTO dto) {
        return JsonResult.ok(activityService.updateStatus(activityId, dto.status(), AudienceUtils.get()));
    }

    @OperationLog(value = "删除社区活动", targetIdEl = "#activityId")
    @DeleteMapping("/{activityId}")
    public JsonResult<Boolean> delete(@PathVariable Long activityId) {
        return JsonResult.ok(activityService.delete(activityId, AudienceUtils.get()));
    }

    @GetMapping("/{activityId}/registrations")
    public JsonResult<PageInfo<ActivityRegistrationDTO>> registrations(
            @PathVariable Long activityId,
            @RequestParam(required = false) String checkInStatus,
            @RequestParam(defaultValue = "1") @Min(1) int pageNum,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int pageSize) {
        return JsonResult.ok(activityService.registrations(
                activityId, checkInStatus, pageNum, pageSize, AudienceUtils.get()));
    }
}
