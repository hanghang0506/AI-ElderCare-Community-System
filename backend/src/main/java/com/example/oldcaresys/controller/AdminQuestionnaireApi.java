package com.example.oldcaresys.controller;

import com.example.oldcaresys.annotation.OperationLog;
import com.example.oldcaresys.common.JsonResult;
import com.example.oldcaresys.entity.DTO.AdminQuestionSaveDTO;
import com.example.oldcaresys.entity.DTO.AdminQuestionnaireSaveDTO;
import com.example.oldcaresys.entity.DTO.QuestionDTO;
import com.example.oldcaresys.entity.DTO.QuestionnaireDTO;
import com.example.oldcaresys.entity.DTO.QuestionnaireStatusDTO;
import com.example.oldcaresys.service.QuestionnaireService;
import com.example.oldcaresys.util.AudienceUtils;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/questionnaires")
public class AdminQuestionnaireApi {
    private final QuestionnaireService service;

    public AdminQuestionnaireApi(QuestionnaireService service) {
        this.service = service;
    }

    @GetMapping public JsonResult<List<QuestionnaireDTO>> list() { return JsonResult.ok(service.adminList(AudienceUtils.get())); }
    @GetMapping("/{id}") public JsonResult<QuestionnaireDTO> detail(@PathVariable Long id) { return JsonResult.ok(service.adminDetail(id, AudienceUtils.get())); }
    @OperationLog(value="创建健康问卷", logResult=true)
    @PostMapping public JsonResult<QuestionnaireDTO> create(@Valid @RequestBody AdminQuestionnaireSaveDTO dto) { return JsonResult.ok(service.create(dto, AudienceUtils.get())); }
    @OperationLog(value="修改健康问卷", targetIdEl="#id")
    @PutMapping("/{id}") public JsonResult<QuestionnaireDTO> update(@PathVariable Long id, @Valid @RequestBody AdminQuestionnaireSaveDTO dto) { return JsonResult.ok(service.update(id, dto, AudienceUtils.get())); }
    @OperationLog(value="修改问卷状态", targetIdEl="#id")
    @PatchMapping("/{id}/status") public JsonResult<QuestionnaireDTO> status(@PathVariable Long id, @Valid @RequestBody QuestionnaireStatusDTO dto) { return JsonResult.ok(service.updateStatus(id, dto.status(), AudienceUtils.get())); }
    @OperationLog(value="删除健康问卷", targetIdEl="#id")
    @DeleteMapping("/{id}") public JsonResult<Boolean> delete(@PathVariable Long id) { return JsonResult.ok(service.delete(id, AudienceUtils.get())); }
    @PostMapping("/{id}/questions") public JsonResult<QuestionDTO> addQuestion(@PathVariable Long id, @Valid @RequestBody AdminQuestionSaveDTO dto) { return JsonResult.ok(service.createQuestion(id, dto, AudienceUtils.get())); }
    @PutMapping("/{id}/questions/{questionId}") public JsonResult<QuestionDTO> updateQuestion(@PathVariable Long id, @PathVariable Long questionId, @Valid @RequestBody AdminQuestionSaveDTO dto) { return JsonResult.ok(service.updateQuestion(id, questionId, dto, AudienceUtils.get())); }
    @DeleteMapping("/{id}/questions/{questionId}") public JsonResult<Boolean> deleteQuestion(@PathVariable Long id, @PathVariable Long questionId) { return JsonResult.ok(service.deleteQuestion(id, questionId, AudienceUtils.get())); }
}
