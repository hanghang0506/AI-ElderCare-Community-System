package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.QuestionType;
import com.example.oldcaresys.common.constant.QuestionnaireStatus;
import com.example.oldcaresys.entity.DTO.AdminQuestionSaveDTO;
import com.example.oldcaresys.entity.DTO.AdminQuestionnaireSaveDTO;
import com.example.oldcaresys.entity.DTO.QuestionDTO;
import com.example.oldcaresys.entity.DTO.QuestionnaireDTO;
import com.example.oldcaresys.entity.Question;
import com.example.oldcaresys.entity.Questionnaire;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.mapper.QuestionnaireMapper;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/** 管理端问卷题目维护与会员端已发布问卷查询。 */
@Service
public class QuestionnaireService {
    private final QuestionnaireMapper mapper;
    private final ObjectMapper objectMapper;

    public QuestionnaireService(QuestionnaireMapper mapper, ObjectMapper objectMapper) {
        this.mapper = mapper;
        this.objectMapper = objectMapper;
    }

    public List<QuestionnaireDTO> adminList(User current) {
        requireAdmin(current);
        return mapper.selectAll().stream().map(value -> toDto(value, false)).toList();
    }

    public QuestionnaireDTO adminDetail(Long id, User current) {
        requireAdmin(current);
        return toDto(required(id), true);
    }

    @Transactional
    public QuestionnaireDTO create(AdminQuestionnaireSaveDTO dto, User current) {
        requireAdmin(current);
        LocalDateTime now = LocalDateTime.now();
        Questionnaire value = new Questionnaire();
        value.setTitle(dto.title().trim());
        value.setDescription(normalize(dto.description()));
        value.setStatus(QuestionnaireStatus.DRAFT);
        value.setCreateTime(now);
        value.setUpdateTime(now);
        value.setDeleted(0);
        if (mapper.insertQuestionnaire(value) != 1) {
            throw new BizException("问卷创建失败", 500);
        }
        return toDto(value, true);
    }

    @Transactional
    public QuestionnaireDTO update(Long id, AdminQuestionnaireSaveDTO dto, User current) {
        requireAdmin(current);
        Questionnaire value = requiredEditable(id);
        value.setTitle(dto.title().trim());
        value.setDescription(normalize(dto.description()));
        value.setUpdateTime(LocalDateTime.now());
        if (mapper.updateQuestionnaire(value) != 1) {
            throw new BizException("问卷修改失败", 409);
        }
        return toDto(required(id), true);
    }

    @Transactional
    public QuestionnaireDTO updateStatus(Long id, String status, User current) {
        requireAdmin(current);
        Questionnaire value = required(id);
        String target = status == null ? null : status.trim().toUpperCase();
        if (!QuestionnaireStatus.isSupported(target)) {
            throw new BizException("问卷状态仅支持 DRAFT、PUBLISHED、OFFLINE", 400);
        }
        if (QuestionnaireStatus.PUBLISHED.equals(target) && mapper.countQuestions(id) == 0) {
            throw new BizException("问卷至少包含一道题才能发布", 400);
        }
        if (QuestionnaireStatus.DRAFT.equals(target)
                && QuestionnaireStatus.PUBLISHED.equals(value.getStatus())) {
            throw new BizException("已发布问卷请先下架为 OFFLINE", 400);
        }
        if (mapper.updateStatus(id, target) != 1) {
            throw new BizException("问卷状态修改失败", 500);
        }
        return toDto(required(id), true);
    }

    @Transactional
    public boolean delete(Long id, User current) {
        requireAdmin(current);
        requiredEditable(id);
        if (mapper.softDeleteQuestionnaire(id) != 1) {
            throw new BizException("问卷删除失败", 500);
        }
        mapper.softDeleteQuestionsByQuestionnaire(id);
        return true;
    }

    @Transactional
    public QuestionDTO createQuestion(Long questionnaireId, AdminQuestionSaveDTO dto, User current) {
        requireAdmin(current);
        requiredEditable(questionnaireId);
        Question value = buildQuestion(null, questionnaireId, dto);
        if (mapper.insertQuestion(value) != 1) {
            throw new BizException("题目创建失败", 500);
        }
        return toQuestionDto(value);
    }

    @Transactional
    public QuestionDTO updateQuestion(Long questionnaireId, Long questionId,
                                      AdminQuestionSaveDTO dto, User current) {
        requireAdmin(current);
        requiredEditable(questionnaireId);
        Question old = mapper.selectQuestionById(questionId);
        if (old == null || !questionnaireId.equals(old.getQuestionnaireId())) {
            throw new BizException("题目不存在", 404);
        }
        Question value = buildQuestion(questionId, questionnaireId, dto);
        if (mapper.updateQuestion(value) != 1) {
            throw new BizException("题目修改失败", 500);
        }
        return toQuestionDto(value);
    }

    @Transactional
    public boolean deleteQuestion(Long questionnaireId, Long questionId, User current) {
        requireAdmin(current);
        requiredEditable(questionnaireId);
        if (mapper.softDeleteQuestion(questionId, questionnaireId) != 1) {
            throw new BizException("题目不存在", 404);
        }
        return true;
    }

    public List<QuestionnaireDTO> memberList(User current) {
        requireMember(current);
        return mapper.selectPublished().stream().map(value -> toDto(value, false)).toList();
    }

    public QuestionnaireDTO memberDetail(Long id, User current) {
        requireMember(current);
        Questionnaire value = mapper.selectPublishedById(id);
        if (value == null) {
            throw new BizException("已发布问卷不存在", 404);
        }
        return toDto(value, true);
    }

    private Question buildQuestion(Long id, Long questionnaireId, AdminQuestionSaveDTO dto) {
        QuestionType type;
        try {
            type = QuestionType.parse(dto.type());
        } catch (RuntimeException e) {
            throw new BizException("题型仅支持 SINGLE、MULTIPLE、TEXT", 400);
        }
        List<String> options = normalizeOptions(dto.options());
        if (type == QuestionType.TEXT && !options.isEmpty()) {
            throw new BizException("TEXT 题型不能设置选项", 400);
        }
        if (type != QuestionType.TEXT && options.size() < 2) {
            throw new BizException("单选和多选题至少需要两个不同选项", 400);
        }
        LocalDateTime now = LocalDateTime.now();
        Question value = new Question();
        value.setId(id);
        value.setQuestionnaireId(questionnaireId);
        value.setContent(dto.content().trim());
        value.setType(type.name());
        value.setOptions(type == QuestionType.TEXT ? null : writeJson(options));
        value.setSortOrder(dto.sortOrder());
        value.setCreateTime(now);
        value.setUpdateTime(now);
        value.setDeleted(0);
        return value;
    }

    private Questionnaire required(Long id) {
        if (id == null || id <= 0) {
            throw new BizException("问卷ID不合法", 400);
        }
        Questionnaire value = mapper.selectById(id);
        if (value == null) {
            throw new BizException("问卷不存在", 404);
        }
        return value;
    }

    private Questionnaire requiredEditable(Long id) {
        Questionnaire value = required(id);
        if (QuestionnaireStatus.PUBLISHED.equals(value.getStatus())) {
            throw new BizException("已发布问卷请先下架后再修改", 409);
        }
        return value;
    }

    private QuestionnaireDTO toDto(Questionnaire value, boolean withQuestions) {
        List<QuestionDTO> questions = withQuestions
                ? mapper.selectQuestions(value.getId()).stream().map(this::toQuestionDto).toList()
                : List.of();
        return new QuestionnaireDTO(value.getId(), value.getTitle(), value.getDescription(),
                value.getStatus(), value.getCreateTime(), value.getUpdateTime(), questions);
    }

    private QuestionDTO toQuestionDto(Question value) {
        return new QuestionDTO(value.getId(), value.getQuestionnaireId(), value.getContent(),
                value.getType(), readOptions(value.getOptions()), value.getSortOrder());
    }

    private List<String> normalizeOptions(List<String> options) {
        if (options == null) {
            return List.of();
        }
        LinkedHashSet<String> unique = new LinkedHashSet<>();
        for (String option : options) {
            if (option != null && !option.isBlank()) {
                unique.add(option.trim());
            }
        }
        return new ArrayList<>(unique);
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new BizException("题目选项序列化失败", 500);
        }
    }

    private List<String> readOptions(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(value, new TypeReference<>() { });
        } catch (Exception e) {
            throw new BizException("题目选项数据损坏", 500);
        }
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private void requireAdmin(User current) {
        if (current == null || current.getId() == null || !"ADMIN".equals(current.getRole())) {
            throw new BizException("仅管理员可以管理健康问卷", 403);
        }
    }

    private void requireMember(User current) {
        if (current == null || current.getId() == null || !"MEMBER".equals(current.getRole())) {
            throw new BizException("仅会员可以参与健康评测", 403);
        }
    }
}
