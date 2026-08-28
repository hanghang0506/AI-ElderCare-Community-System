package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.entity.AssessmentResult;
import com.example.oldcaresys.entity.DTO.AdminQuestionSaveDTO;
import com.example.oldcaresys.entity.DTO.AdminQuestionnaireSaveDTO;
import com.example.oldcaresys.entity.DTO.AiSessionCreateDTO;
import com.example.oldcaresys.entity.DTO.AiStreamRequestDTO;
import com.example.oldcaresys.entity.DTO.QuestionnaireDTO;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.mapper.AssessmentMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** 使用真实 MySQL 验证新增表字段、问卷生命周期和 AI 会话本人归属。 */
@SpringBootTest
class AiHealthModulesIntegrationTest {
    private static final AtomicInteger SEQUENCE = new AtomicInteger();

    @Autowired private QuestionnaireService questionnaireService;
    @Autowired private AiConversationService conversationService;
    @Autowired private AssessmentMapper assessmentMapper;
    @Autowired private JdbcTemplate jdbcTemplate;

    private Long questionnaireId;
    private Long resultId;
    private Long sessionId;

    @AfterEach
    void cleanup() {
        if (sessionId != null) {
            jdbcTemplate.update("delete from ai_conversation_message where session_id=?", sessionId);
            jdbcTemplate.update("delete from ai_conversation_session where id=?", sessionId);
        }
        if (resultId != null) {
            jdbcTemplate.update("delete from assessment_result where id=?", resultId);
        }
        if (questionnaireId != null) {
            jdbcTemplate.update("delete from question where questionnaire_id=?", questionnaireId);
            jdbcTemplate.update("delete from questionnaire where id=?", questionnaireId);
        }
    }

    @Test
    void questionnaireAssessmentColumnsAndConversationOwnershipWork() {
        User admin = user(900_000L + SEQUENCE.incrementAndGet(), "ADMIN");
        User member = user(910_000L + SEQUENCE.incrementAndGet(), "MEMBER");
        User other = user(920_000L + SEQUENCE.incrementAndGet(), "MEMBER");

        QuestionnaireDTO questionnaire = questionnaireService.create(
                new AdminQuestionnaireSaveDTO("集成测试问卷", "测试"), admin);
        questionnaireId = questionnaire.id();
        questionnaireService.createQuestion(questionnaireId,
                new AdminQuestionSaveDTO("每天是否运动？", "SINGLE",
                        List.of("是", "否"), 1), admin);
        questionnaireService.updateStatus(questionnaireId, "PUBLISHED", admin);
        assertEquals(1, questionnaireService.memberDetail(questionnaireId, member).questions().size());

        AssessmentResult assessment = new AssessmentResult();
        assessment.setUserId(member.getId());
        assessment.setQuestionnaireId(questionnaireId);
        assessment.setRequestId("integration-" + System.nanoTime());
        assessment.setAnswers("{\"answers\":[]}");
        assessment.setStatus("PENDING");
        assessment.setCreateTime(LocalDateTime.now());
        assessment.setUpdateTime(LocalDateTime.now());
        assessment.setDeleted(0);
        assertEquals(1, assessmentMapper.insertIgnore(assessment));
        resultId = assessment.getId();
        assertNotNull(assessmentMapper.selectOwnedById(resultId, member.getId()));

        sessionId = conversationService.create(new AiSessionCreateDTO("集成测试会话"), member).id();
        conversationService.prepareStream(sessionId, new AiStreamRequestDTO("你好"), member);
        assertEquals(2, conversationService.messages(sessionId, member).size());
        BizException notOwned = assertThrows(BizException.class,
                () -> conversationService.messages(sessionId, other));
        assertEquals(404, notOwned.getCode());
    }

    private User user(Long id, String role) {
        User user = new User();
        user.setId(id);
        user.setRole(role);
        user.setStatus("ENABLED");
        return user;
    }
}
