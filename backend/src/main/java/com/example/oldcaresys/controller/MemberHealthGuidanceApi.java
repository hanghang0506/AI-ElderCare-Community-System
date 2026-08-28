package com.example.oldcaresys.controller;

import com.example.oldcaresys.common.JsonResult;
import com.example.oldcaresys.entity.DTO.HealthGuidanceDTO;
import com.example.oldcaresys.service.MemberHealthGuidanceService;
import com.example.oldcaresys.util.AudienceUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/member/health-guidance")
public class MemberHealthGuidanceApi {
    private final MemberHealthGuidanceService service;

    public MemberHealthGuidanceApi(MemberHealthGuidanceService service) { this.service = service; }

    @GetMapping public JsonResult<List<HealthGuidanceDTO>> list() { return JsonResult.ok(service.list(AudienceUtils.get())); }
    @GetMapping("/{id}") public JsonResult<HealthGuidanceDTO> detail(@PathVariable Long id) { return JsonResult.ok(service.detail(id, AudienceUtils.get())); }
    @PatchMapping("/{id}/read") public JsonResult<Boolean> read(@PathVariable Long id) { return JsonResult.ok(service.markRead(id, AudienceUtils.get())); }
}
