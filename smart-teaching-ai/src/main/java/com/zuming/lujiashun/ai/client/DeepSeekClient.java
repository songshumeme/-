package com.zuming.lujiashun.ai.client;

import com.zuming.lujiashun.common.exception.BusinessException;
import com.zuming.lujiashun.common.result.ResultCode;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * DeepSeek API 直连客户端
 * <p>
 * 绕过 Spring AI 的 OpenAiApi（其 RestClient 无法处理
 * DeepSeek 返回的 Content-Type: application/octet-stream），
 * 使用独立配置的 RestClient 直接调用。
 * <p>
 * 配置了连接超时（10s）、读取超时（120s）和自动重试机制，
 * 应对网络波动导致的 Connection reset / timeout 等瞬时故障。
 */
@Slf4j
@Component
public class DeepSeekClient {

    @Value("${spring.ai.openai.base-url}")
    private String baseUrl;

    @Value("${spring.ai.openai.api-key}")
    private String apiKey;

    @Value("${spring.ai.openai.chat.options.model:deepseek-chat}")
    private String model;

    @Value("${spring.ai.openai.chat.options.temperature:0.3}")
    private Double temperature;

    /** 最大重试次数 */
    private static final int MAX_RETRIES = 3;
    /** 初始退避毫秒 */
    private static final long RETRY_BACKOFF_MS = 1000;

    private RestClient restClient;

    @PostConstruct
    public void init() {
        // 配置 HTTP 连接超时和读取超时
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(10_000);  // 连接超时 10 秒
        requestFactory.setReadTimeout(120_000);    // 读取超时 120 秒（AI 生成可能较慢）

        MappingJackson2HttpMessageConverter converter = new MappingJackson2HttpMessageConverter();
        converter.setSupportedMediaTypes(List.of(
                MediaType.APPLICATION_JSON,
                MediaType.APPLICATION_OCTET_STREAM,
                new MediaType("application", "*+json")
        ));
        this.restClient = RestClient.builder()
                .requestFactory(requestFactory)
                .messageConverters(c -> {
                    c.clear();
                    c.add(converter);
                })
                .build();
        log.info("DeepSeekClient 初始化完成: baseUrl={}, model={}, 超时=(连接10s, 读取120s), 最大重试={}",
                baseUrl, model, MAX_RETRIES);
    }

    /**
     * 调用 DeepSeek Chat API（带自动重试）
     *
     * @param systemPrompt 系统提示词
     * @param userPrompt   用户提示词
     * @return AI 返回的文本内容
     */
    public String chat(String systemPrompt, String userPrompt) {
        Throwable lastError = null;
        for (int attempt = 0; attempt <= MAX_RETRIES; attempt++) {
            boolean isRetry = attempt > 0;
            if (isRetry) {
                long delay = RETRY_BACKOFF_MS * attempt;
                log.warn("DeepSeek 第{}次重试（{}ms后）...", attempt, delay);
                try {
                    Thread.sleep(delay);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new BusinessException(ResultCode.AI_SERVICE_ERROR, "重试被中断");
                }
            }
            try {
                return doChat(systemPrompt, userPrompt);
            } catch (BusinessException e) {
                lastError = e;
                if (attempt >= MAX_RETRIES || !isRetryable(e)) {
                    throw e;
                }
                log.warn("DeepSeek 调用失败，准备重试 ({}/{}): {}",
                        attempt + 1, MAX_RETRIES, e.getMessage());
            }
        }
        throw new BusinessException(ResultCode.AI_SERVICE_ERROR,
                "AI 服务调用失败，已达最大重试次数: " + lastError.getMessage());
    }

    /**
     * 判断异常是否可重试（仅网络瞬时故障可重试）
     */
    private boolean isRetryable(BusinessException e) {
        String msg = e.getMessage();
        if (msg == null) return false;
        String lower = msg.toLowerCase();
        return lower.contains("connection reset")
                || lower.contains("i/o error")
                || lower.contains("timeout")
                || lower.contains("timed out")
                || lower.contains("broken pipe")
                || lower.contains("connection refused")
                || lower.contains("no route to host");
    }

    /**
     * 执行单次 DeepSeek API 调用
     */
    @SuppressWarnings("unchecked")
    private String doChat(String systemPrompt, String userPrompt) {
        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("model", model);
        requestBody.put("temperature", temperature);
        requestBody.put("messages", List.of(
                Map.of("role", "system", "content", systemPrompt),
                Map.of("role", "user", "content", userPrompt)
        ));

        log.debug("DeepSeek 请求: model={}, promptLength={}", model, userPrompt.length());

        try {
            Map<String, Object> response = restClient.post()
                    .uri(baseUrl + "/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .onStatus(HttpStatusCode::is5xxServerError, (req, resp) -> {
                        throw new BusinessException(ResultCode.AI_SERVICE_ERROR,
                                "DeepSeek 服务端错误: HTTP " + resp.getStatusCode().value());
                    })
                    .onStatus(HttpStatusCode::is4xxClientError, (req, resp) -> {
                        throw new BusinessException(ResultCode.AI_SERVICE_ERROR,
                                "DeepSeek 请求错误: HTTP " + resp.getStatusCode().value());
                    })
                    .body(Map.class);

            if (response == null || !response.containsKey("choices")) {
                throw new BusinessException(ResultCode.AI_SERVICE_ERROR,
                        "DeepSeek 返回空响应或缺少 choices 字段");
            }

            List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
            if (choices.isEmpty()) {
                throw new BusinessException(ResultCode.AI_SERVICE_ERROR,
                        "DeepSeek 返回的 choices 为空");
            }

            Map<String, Object> choice = choices.get(0);
            Map<String, Object> message = (Map<String, Object>) choice.get("message");
            String content = (String) message.get("content");

            log.debug("DeepSeek 响应: length={}", content != null ? content.length() : 0);
            return content;

        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(ResultCode.AI_SERVICE_ERROR,
                    "AI 服务调用失败：" + e.getMessage());
        }
    }
}
