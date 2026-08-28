package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.AiTaskType;
import com.example.oldcaresys.common.constant.QuestionType;
import com.example.oldcaresys.entity.AssessmentResult;
import com.example.oldcaresys.entity.DTO.AssessmentAnswerDTO;
import com.example.oldcaresys.entity.DTO.AssessmentResultDTO;
import com.example.oldcaresys.entity.DTO.AssessmentSubmitResultDTO;
import com.example.oldcaresys.entity.DTO.SubmitAssessmentDTO;
import com.example.oldcaresys.entity.Question;
import com.example.oldcaresys.entity.Questionnaire;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.entity.AiTask;
import com.example.oldcaresys.mapper.AssessmentMapper;
import com.example.oldcaresys.mapper.QuestionnaireMapper;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 会员提交答卷、答案快照、历史和本人详情。 */
@Service
public class MemberAssessmentService {
    private final AssessmentMapper assessmentMapper;
    private final QuestionnaireMapper questionnaireMapper;
    private final AiTaskService aiTaskService;
    private final ApplicationEventPublisher eventPublisher;
    private final ObjectMapper objectMapper;

    public MemberAssessmentService(AssessmentMapper assessmentMapper,
                                   QuestionnaireMapper questionnaireMapper,
                                   AiTaskService aiTaskService,
                                   ApplicationEventPublisher eventPublisher,
                                   ObjectMapper objectMapper) {
        this.assessmentMapper = assessmentMapper;
        this.questionnaireMapper = questionnaireMapper;
        this.aiTaskService = aiTaskService;
        this.eventPublisher = eventPublisher;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public AssessmentSubmitResultDTO submit(SubmitAssessmentDTO dto, User current) {
        Long userId = requireMember(current);
        String requestId = dto.requestId().trim();
        AssessmentResult existing = assessmentMapper.selectByUserAndRequest(userId, requestId);
        if (existing != null) {
            validateDuplicateRequest(existing, dto);
            return new AssessmentSubmitResultDTO(existing.getId(), existing.getStatus(), true);
        }

        Questionnaire questionnaire = questionnaireMapper.selectPublishedById(dto.questionnaireId());
        if (questionnaire == null) {
            throw new BizException("已发布问卷不存在", 404);
        }
        List<Question> questions = questionnaireMapper.selectQuestions(questionnaire.getId());
        if (questions.isEmpty()) {
            throw new BizException("问卷没有可回答题目", 400);
        }
        String snapshot = buildAndValidateSnapshot(questionnaire, questions, dto.answers());

        LocalDateTime now = LocalDateTime.now();
        AssessmentResult result = new AssessmentResult();
        result.setUserId(userId);
        result.setQuestionnaireId(questionnaire.getId());
        result.setRequestId(requestId);
        result.setAnswers(snapshot);
        result.setStatus("PENDING");
        result.setCreateTime(now);
        result.setUpdateTime(now);
        result.setDeleted(0);
        if (assessmentMapper.insertIgnore(result) != 1) {
            existing = assessmentMapper.selectByUserAndRequest(userId, requestId);
            if (existing == null) {
                throw new BizException("健康评测保存失败", 500);
            }
            validateDuplicateRequest(existing, dto);
            return new AssessmentSubmitResultDTO(existing.getId(), existing.getStatus(), true);
        }

        AiTask task = aiTaskService.enqueue(userId, AiTaskType.ASSESSMENT_SCORE, result.getId(),
                "ASSESSMENT_SCORE:" + result.getId());
        // AFTER_COMMIT 才调用外部 AI，保证无论 AI 是否可用，答卷都已提交成功。
        eventPublisher.publishEvent(new AiTaskCreatedEvent(task.getId()));
        return new AssessmentSubmitResultDTO(result.getId(), result.getStatus(), false);
    }

    public List<AssessmentResultDTO> history(User current) {
        Long userId = requireMember(current);
        return assessmentMapper.selectOwnedList(userId).stream().map(this::toDto).toList();
    }

    public AssessmentResultDTO detail(Long id, User current) {
        AssessmentResult result = assessmentMapper.selectOwnedById(id, requireMember(current));
        if (result == null) {
            // 不区分不存在和属于其他用户，避免泄露评测记录。
            throw new BizException("健康评测结果不存在", 404);
        }
        return toDto(result);
    }

    private String buildAndValidateSnapshot(Questionnaire questionnaire, List<Question> questions,
                                            List<AssessmentAnswerDTO> answers) {
        Map<Long, AssessmentAnswerDTO> answerMap = new HashMap<>();
        for (AssessmentAnswerDTO answer : answers) {
            if (answerMap.put(answer.questionId(), answer) != null) {
                throw new BizException("同一道题不能重复提交答案", 400);
            }
        }
        if (answerMap.size() != questions.size()) {
            throw new BizException("请完整回答问卷中的所有题目", 400);
        }

        ObjectNode root = objectMapper.createObjectNode();
        root.put("questionnaireId", questionnaire.getId());
        root.put("questionnaireTitle", questionnaire.getTitle());
        ArrayNode snapshotAnswers = root.putArray("answers");
        for (Question question : questions) {
            AssessmentAnswerDTO submitted = answerMap.remove(question.getId());
            if (submitted == null) {
                throw new BizException("缺少题目答案：" + question.getId(), 400);
            }
            validateAnswer(question, submitted.answer());
            ObjectNode item = snapshotAnswers.addObject();
            item.put("questionId", question.getId());
            item.put("questionContent", question.getContent());
            item.put("type", question.getType());
            if (question.getOptions() != null) {
                item.set("options", readTree(question.getOptions()));
            }
            item.set("answer", submitted.answer().deepCopy());
        }
        if (!answerMap.isEmpty()) {
            throw new BizException("提交了不属于当前问卷的题目", 400);
        }
        return writeJson(root);
    }

    private void validateAnswer(Question question, JsonNode answer) {
        QuestionType type = QuestionType.parse(question.getType());
        Set<String> options = new HashSet<>(readOptions(question.getOptions()));
        if (type == QuestionType.SINGLE) {
            if (!answer.isTextual() || answer.asText().isBlank() || !options.contains(answer.asText())) {
                throw new BizException("单选题答案必须是配置选项之一：" + question.getId(), 400);
            }
            return;
        }
        if (type == QuestionType.MULTIPLE) {
            if (!answer.isArray() || answer.isEmpty()) {
                throw new BizException("多选题至少选择一个选项：" + question.getId(), 400);
            }
            Set<String> selected = new HashSet<>();
            for (JsonNode node : answer) {
                if (!node.isTextual() || !options.contains(node.asText()) || !selected.add(node.asText())) {
                    throw new BizException("多选题包含无效或重复选项：" + question.getId(), 400);
                }
            }
            return;
        }
        if (!answer.isTextual() || answer.asText().isBlank() || answer.asText().length() > 2000) {
            throw new BizException("文本题答案不能为空且不能超过2000字：" + question.getId(), 400);
        }
    }

    private AssessmentResultDTO toDto(AssessmentResult value) {
        return new AssessmentResultDTO(value.getId(), value.getQuestionnaireId(),
                readTree(value.getAnswers()), value.getAiScore(), value.getAiSuggestion(),
                value.getStatus(), value.getLastError(), value.getCompletedTime(), value.getCreateTime());
    }

    /** 同一个 requestId 只能表示同一份答卷，防止误复用时静默返回旧结果。 */
    private void validateDuplicateRequest(AssessmentResult existing, SubmitAssessmentDTO dto) {
        if (!dto.questionnaireId().equals(existing.getQuestionnaireId())) {
            throw new BizException("相同requestId不能用于不同问卷或答案", 409);
        }
        JsonNode snapshotAnswers = readTree(existing.getAnswers()).get("answers");
        if (snapshotAnswers == null || !snapshotAnswers.isArray()) {
            throw new BizException("历史评测快照数据损坏", 500);
        }
        Map<Long, JsonNode> oldAnswers = new HashMap<>();
        for (JsonNode item : snapshotAnswers) {
            oldAnswers.put(item.get("questionId").asLong(), item.get("answer"));
        }
        Map<Long, JsonNode> incoming = new HashMap<>();
        for (AssessmentAnswerDTO item : dto.answers()) {
            if (incoming.put(item.questionId(), item.answer()) != null) {
                throw new BizException("同一道题不能重复提交答案", 400);
            }
        }
        if (!oldAnswers.equals(incoming)) {
            throw new BizException("相同requestId不能用于不同问卷或答案", 409);
        }
    }

    private List<String> readOptions(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() { });
        } catch (Exception e) {
            throw new BizException("题目选项数据损坏", 500);
        }
    }

    private JsonNode readTree(String json) {
        try {
            return objectMapper.readTree(json);
        } catch (Exception e) {
            throw new BizException("评测快照数据损坏", 500);
        }
    }

    private String writeJson(JsonNode node) {
        try {
            return objectMapper.writeValueAsString(node);
        } catch (Exception e) {
            throw new BizException("评测快照保存失败", 500);
        }
    }

    private Long requireMember(User current) {
        if (current == null || current.getId() == null || !"MEMBER".equals(current.getRole())) {
            throw new BizException("仅会员可以提交和查看自己的健康评测", 403);
        }
        return current.getId();
    }
}
