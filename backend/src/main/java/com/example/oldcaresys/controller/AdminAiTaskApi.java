package com.example.oldcaresys.controller;

import com.example.oldcaresys.common.JsonResult;
import com.example.oldcaresys.entity.DTO.AiTaskDTO;
import com.example.oldcaresys.service.AiTaskProcessor;
import com.example.oldcaresys.service.AiTaskService;
import com.example.oldcaresys.util.AudienceUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/ai-tasks")
public class AdminAiTaskApi {
    private final AiTaskService taskService;
    private final AiTaskProcessor processor;

    public AdminAiTaskApi(AiTaskService taskService, AiTaskProcessor processor) {
        this.taskService = taskService;
        this.processor = processor;
    }

    @GetMapping
    public JsonResult<List<AiTaskDTO>> list(@RequestParam(required = false) String status) {
        return JsonResult.ok(taskService.list(status, AudienceUtils.get()));
    }

    @PostMapping("/{taskId}/retry")
    public JsonResult<Boolean> retry(@PathVariable Long taskId) {
        processor.manualRetry(taskId, AudienceUtils.get());
        return JsonResult.ok(true);
    }
}
