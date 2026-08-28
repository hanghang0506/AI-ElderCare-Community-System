package com.example.oldcaresys.service;

import com.example.oldcaresys.entity.AiTask;
import com.example.oldcaresys.entity.AssessmentResult;
import com.example.oldcaresys.entity.DTO.AssessmentAnswerDTO;
import com.example.oldcaresys.entity.DTO.AssessmentSubmitResultDTO;
import com.example.oldcaresys.entity.DTO.SubmitAssessmentDTO;
import com.example.oldcaresys.entity.Question;
import com.example.oldcaresys.entity.Questionnaire;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.mapper.AssessmentMapper;
import com.example.oldcaresys.mapper.QuestionnaireMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MemberAssessmentServiceTest {
    @Mock private AssessmentMapper assessmentMapper;
    @Mock private QuestionnaireMapper questionnaireMapper;
    @Mock private AiTaskService aiTaskService;
    @Mock private ApplicationEventPublisher eventPublisher;
    private MemberAssessmentService service;

    @BeforeEach
    void setUp() {
        service = new MemberAssessmentService(assessmentMapper, questionnaireMapper,
                aiTaskService, eventPublisher, JsonMapper.builder().build());
    }

    @Test
    void submissionStoresQuestionSnapshotBeforePublishingAiTask() throws Exception {
        Questionnaire questionnaire = new Questionnaire();
        questionnaire.setId(3L);
        questionnaire.setTitle("基础健康问卷");
        questionnaire.setStatus("PUBLISHED");
        Question question = new Question();
        question.setId(11L);
        question.setQuestionnaireId(3L);
        question.setContent("每天运动多久？");
        question.setType("SINGLE");
        question.setOptions("[\"30分钟以内\",\"30分钟以上\"]");
        question.setSortOrder(1);
        when(questionnaireMapper.selectPublishedById(3L)).thenReturn(questionnaire);
        when(questionnaireMapper.selectQuestions(3L)).thenReturn(List.of(question));
        when(assessmentMapper.insertIgnore(any())).thenAnswer(invocation -> {
            AssessmentResult value = invocation.getArgument(0);
            value.setId(21L);
            return 1;
        });
        AiTask task = new AiTask();
        task.setId(31L);
        when(aiTaskService.enqueue(eq(7L), any(), eq(21L), any())).thenReturn(task);
        var json = JsonMapper.builder().build();
        SubmitAssessmentDTO dto = new SubmitAssessmentDTO(3L, "request-001",
                List.of(new AssessmentAnswerDTO(11L, json.readTree("\"30分钟以上\""))));

        AssessmentSubmitResultDTO result = service.submit(dto, member(7L));

        assertFalse(result.duplicate());
        ArgumentCaptor<AssessmentResult> saved = ArgumentCaptor.forClass(AssessmentResult.class);
        verify(assessmentMapper).insertIgnore(saved.capture());
        assertTrue(saved.getValue().getAnswers().contains("每天运动多久"));
        assertTrue(saved.getValue().getAnswers().contains("30分钟以上"));
        verify(eventPublisher).publishEvent(new AiTaskCreatedEvent(31L));
    }

    private User member(Long id) {
        User user = new User();
        user.setId(id);
        user.setRole("MEMBER");
        return user;
    }
}
