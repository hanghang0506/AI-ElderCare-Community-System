package com.example.oldcaresys.controller;

import com.example.oldcaresys.common.JsonResult;
import com.example.oldcaresys.entity.DTO.QuestionnaireDTO;
import com.example.oldcaresys.service.QuestionnaireService;
import com.example.oldcaresys.util.AudienceUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/member/questionnaires")
public class MemberQuestionnaireApi {
    private final QuestionnaireService service;

    public MemberQuestionnaireApi(QuestionnaireService service) { this.service = service; }

    @GetMapping public JsonResult<List<QuestionnaireDTO>> list() { return JsonResult.ok(service.memberList(AudienceUtils.get())); }
    @GetMapping("/{id}") public JsonResult<QuestionnaireDTO> detail(@PathVariable Long id) { return JsonResult.ok(service.memberDetail(id, AudienceUtils.get())); }
}
