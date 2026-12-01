package com.zuming.lujiashun.ai.config;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * AI 模块配置
 * <p>
 * Spring AI 1.0.0-M5 自动配置了 OpenAiChatModel（实现 ChatModel 接口），
 * 无需手动创建 Bean。本配置类保留用于日后扩展。
 */
@Configuration
public class AiConfig {
    // ChatModel 由 spring-ai-openai-spring-boot-starter 自动配置，直接注入即可
}
