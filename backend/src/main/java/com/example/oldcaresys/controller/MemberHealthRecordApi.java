package com.example.oldcaresys.controller;

import com.example.oldcaresys.annotation.OperationLog;
import com.example.oldcaresys.common.JsonResult;
import com.example.oldcaresys.entity.DTO.CreateHealthRecordDTO;
import com.example.oldcaresys.entity.DTO.HealthRecordDTO;
import com.example.oldcaresys.entity.DTO.HealthTrendDTO;
import com.example.oldcaresys.service.MemberHealthRecordService;
import com.example.oldcaresys.util.AudienceUtils;
import com.github.pagehelper.PageInfo;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 会员健康数据接口：身份只从 JWT 请求上下文获取。 */
@Validated
@RestController
@RequestMapping("/api/member/health-records")
public class MemberHealthRecordApi {
    private final MemberHealthRecordService service;

    public MemberHealthRecordApi(MemberHealthRecordService service) {
        this.service = service;
    }

    @OperationLog(value = "录入健康记录", logResult = true)
    @PostMapping
    public JsonResult<HealthRecordDTO> create(@Valid @RequestBody CreateHealthRecordDTO dto) {
        return JsonResult.ok(service.create(dto, AudienceUtils.get()));
    }

    @GetMapping
    public JsonResult<PageInfo<HealthRecordDTO>> history(
            @RequestParam(defaultValue = "1") @Min(1) int pageNum,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int pageSize) {
        return JsonResult.ok(service.history(pageNum, pageSize, AudienceUtils.get()));
    }

    @GetMapping("/{recordId}")
    public JsonResult<HealthRecordDTO> detail(@PathVariable Long recordId) {
        return JsonResult.ok(service.detail(recordId, AudienceUtils.get()));
    }

    @GetMapping("/trends")
    public JsonResult<HealthTrendDTO> trend(@RequestParam String indicator) {
        return JsonResult.ok(service.trend(indicator, AudienceUtils.get()));
    }
}
