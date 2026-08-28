package com.example.oldcaresys.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Spring AI 基础配置。
 *
 * <p>这里只配置所有对话都需要的会话记忆能力。系统提示词来自数据库，
 * 必须在每次调用时由 AiService 动态设置，不能在 Bean 创建阶段写死。</p>
 */
@Configuration
public class AIConfig {

    /** 不自动拼接记忆，供评测、健康指导和自有会话表显式传入上下文。 */
    @Bean("plainAiChatClient")
    public ChatClient plainAiChatClient(ChatClient.Builder builder) {
        return builder.clone().build();
    }

    /** 阶段 24 的基础对话客户端，继续保留 Spring AI JDBC 记忆能力。 */
    @Bean("aiChatClient")
    public ChatClient aiChatClient(ChatClient.Builder builder, ChatMemory chatMemory) {
        // Advisor 会在调用前读取历史消息，调用成功后再把新消息写入 JDBC 记忆仓库。
        MessageChatMemoryAdvisor memoryAdvisor = MessageChatMemoryAdvisor.builder(chatMemory).build();
        return builder.clone()
                .defaultAdvisors(memoryAdvisor)
                .build();
    }
}
