package com.example.oldcaresys.controller;

import com.example.oldcaresys.annotation.OperationLog;
import com.example.oldcaresys.common.JsonResult;
import com.example.oldcaresys.entity.DTO.ActivityCheckInResultDTO;
import com.example.oldcaresys.entity.DTO.ActivityCancellationResultDTO;
import com.example.oldcaresys.entity.DTO.ActivityDTO;
import com.example.oldcaresys.entity.DTO.ActivityRegistrationResultDTO;
import com.example.oldcaresys.entity.DTO.ActivityRegistrationStatusDTO;
import com.example.oldcaresys.entity.DTO.MyActivityDTO;
import com.example.oldcaresys.service.MemberActivityService;
import com.example.oldcaresys.util.AudienceUtils;
import com.github.pagehelper.PageInfo;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 会员端活动浏览、报名和签到接口。 */
@Validated
@RestController
@RequestMapping("/api/member/activities")
public class MemberActivityApi {

    private final MemberActivityService activityService;

    public MemberActivityApi(MemberActivityService activityService) {
        this.activityService = activityService;
    }

    @GetMapping
    public JsonResult<PageInfo<ActivityDTO>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") @Min(1) int pageNum,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int pageSize) {
        return JsonResult.ok(activityService.list(AudienceUtils.get(), status, keyword, pageNum, pageSize));
    }

    @GetMapping("/mine")
    public JsonResult<PageInfo<MyActivityDTO>> mine(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") @Min(1) int pageNum,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int pageSize) {
        return JsonResult.ok(activityService.mine(AudienceUtils.get(), status, pageNum, pageSize));
    }

    @GetMapping("/{activityId}")
    public JsonResult<ActivityDTO> detail(@PathVariable Long activityId) {
        return JsonResult.ok(activityService.detail(AudienceUtils.get(), activityId));
    }

    @GetMapping("/{activityId}/registration")
    public JsonResult<ActivityRegistrationStatusDTO> registrationStatus(@PathVariable Long activityId) {
        return JsonResult.ok(activityService.registrationStatus(AudienceUtils.get(), activityId));
    }

    @OperationLog(value = "报名社区活动", targetIdEl = "#activityId", logArgs = false, logResult = true)
    @PostMapping("/{activityId}/register")
    public JsonResult<ActivityRegistrationResultDTO> register(@PathVariable Long activityId) {
        return JsonResult.ok(activityService.register(AudienceUtils.get(), activityId));
    }

    @OperationLog(value = "取消社区活动报名", targetIdEl = "#activityId", logArgs = false, logResult = true)
    @PostMapping("/{activityId}/cancel")
    public JsonResult<ActivityCancellationResultDTO> cancel(@PathVariable Long activityId) {
        return JsonResult.ok(activityService.cancel(AudienceUtils.get(), activityId));
    }

    @OperationLog(value = "社区活动签到", targetIdEl = "#activityId", logArgs = false, logResult = true)
    @PostMapping("/{activityId}/check-in")
    public JsonResult<ActivityCheckInResultDTO> checkIn(@PathVariable Long activityId) {
        return JsonResult.ok(activityService.checkIn(AudienceUtils.get(), activityId));
    }
}
