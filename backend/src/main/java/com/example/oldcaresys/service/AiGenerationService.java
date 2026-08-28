package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.SysConfigKey;
import com.example.oldcaresys.entity.DTO.AiAssessmentOutputDTO;
import com.example.oldcaresys.entity.DTO.AiContextMessageDTO;
import com.example.oldcaresys.util.SensitiveDataSanitizer;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.List;

/** 面向具体业务的无记忆 AI 调用，历史上下文由本项目数据库显式提供。 */
@Service
public class AiGenerationService {
    private final ChatClient chatClient;
    private final SysConfigService sysConfigService;
    private final SensitiveDataSanitizer sanitizer;

    public AiGenerationService(@Qualifier("plainAiChatClient") ChatClient chatClient,
                               SysConfigService sysConfigService,
                               SensitiveDataSanitizer sanitizer) {
        this.chatClient = chatClient;
        this.sysConfigService = sysConfigService;
        this.sanitizer = sanitizer;
    }

    public AiAssessmentOutputDTO scoreAssessment(String answerSnapshot) {
        AiAssessmentOutputDTO output = chatClient.prompt()
                .system(baseSystemPrompt() + "\n你正在执行健康问卷评测。请严格依据答卷内容和统一的0到100评分尺度给出整数评分；相同答卷必须使用相同判断标准。建议应简洁且不得作出疾病诊断。")
                .user("请评估以下匿名答卷：\n" + sanitizer.sanitize(answerSnapshot))
                .call()
                .entity(AiAssessmentOutputDTO.class);
        if (output == null || output.score() == null || output.score() < 0 || output.score() > 100
                || output.suggestion() == null || output.suggestion().isBlank()) {
            throw new BizException("AI 评测结果格式不正确", 502);
        }
        return new AiAssessmentOutputDTO(output.score(), output.suggestion().trim());
    }

    public String generateHealthGuidance(String triggerSnapshot) {
        String content = chatClient.prompt()
                .system(baseSystemPrompt() + "\n你正在生成健康指标异常提醒。只能给出日常健康建议，不得作出疾病诊断；紧急情况应建议及时就医。只输出纯文本，不使用Markdown标题、星号、列表符号或代码标记。")
                .user("请根据以下匿名健康指标生成简洁建议：\n"
                        + sanitizer.sanitize(triggerSnapshot))
                .call()
                .content();
        if (content == null || content.isBlank()) {
            throw new BizException("AI 健康指导为空", 502);
        }
        return content.trim();
    }

    public Flux<String> streamConversation(List<AiContextMessageDTO> history, String currentMessage) {
        List<Message> messages = new ArrayList<>();
        for (AiContextMessageDTO item : history) {
            String content = sanitizer.sanitize(item.message());
            messages.add("assistant".equalsIgnoreCase(item.role())
                    ? new AssistantMessage(content) : new UserMessage(content));
        }
        return chatClient.prompt()
                .system(baseSystemPrompt() + "\n你提供健康咨询但不替代医生诊断。不要索取姓名、手机号、邮箱或身份证号。")
                .messages(messages)
                .user(sanitizer.sanitize(currentMessage))
                .stream()
                .content();
    }

    private String baseSystemPrompt() {
        String prompt = sysConfigService.getString(SysConfigKey.AI_CHAT_SYSTEM_PROMPT);
        if (prompt == null || prompt.isBlank()) {
            throw new BizException("AI 系统提示词未配置", 500);
        }
        return prompt.trim();
    }
}
