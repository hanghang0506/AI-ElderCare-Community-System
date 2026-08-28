package com.example.oldcaresys.controller;

import com.example.oldcaresys.common.JsonResult;
import com.example.oldcaresys.entity.DTO.AssessmentResultDTO;
import com.example.oldcaresys.entity.DTO.AssessmentSubmitResultDTO;
import com.example.oldcaresys.entity.DTO.SubmitAssessmentDTO;
import com.example.oldcaresys.service.MemberAssessmentService;
import com.example.oldcaresys.util.AudienceUtils;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/member/assessments")
public class MemberAssessmentApi {
    private final MemberAssessmentService service;

    public MemberAssessmentApi(MemberAssessmentService service) { this.service = service; }

    @PostMapping public JsonResult<AssessmentSubmitResultDTO> submit(@Valid @RequestBody SubmitAssessmentDTO dto) { return JsonResult.ok(service.submit(dto, AudienceUtils.get())); }
    @GetMapping public JsonResult<List<AssessmentResultDTO>> history() { return JsonResult.ok(service.history(AudienceUtils.get())); }
    @GetMapping("/{id}") public JsonResult<AssessmentResultDTO> detail(@PathVariable Long id) { return JsonResult.ok(service.detail(id, AudienceUtils.get())); }
}
