package com.example.oldcaresys.mapper;

import com.example.oldcaresys.entity.Question;
import com.example.oldcaresys.entity.Questionnaire;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface QuestionnaireMapper {
    int insertQuestionnaire(Questionnaire questionnaire);
    int updateQuestionnaire(Questionnaire questionnaire);
    int updateStatus(@Param("id") Long id, @Param("status") String status);
    int softDeleteQuestionnaire(@Param("id") Long id);
    int softDeleteQuestionsByQuestionnaire(@Param("questionnaireId") Long questionnaireId);
    Questionnaire selectById(@Param("id") Long id);
    Questionnaire selectPublishedById(@Param("id") Long id);
    List<Questionnaire> selectAll();
    List<Questionnaire> selectPublished();

    int insertQuestion(Question question);
    int updateQuestion(Question question);
    int softDeleteQuestion(@Param("id") Long id, @Param("questionnaireId") Long questionnaireId);
    Question selectQuestionById(@Param("id") Long id);
    List<Question> selectQuestions(@Param("questionnaireId") Long questionnaireId);
    int countQuestions(@Param("questionnaireId") Long questionnaireId);
}
