package com.zuming.lujiashun.teacher.feign;

import com.zuming.lujiashun.common.dto.EvaluationGenerateRequest;
import com.zuming.lujiashun.common.dto.SubjectiveMarkRequest;
import com.zuming.lujiashun.common.dto.SubjectiveMarkResponse;
import com.zuming.lujiashun.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

/**
 * AI 服务 Feign 客户端
 */
@FeignClient(name = "smart-teaching-ai", contextId = "aiMarkClient", path = "/ai/mark")
public interface AiServiceClient {

    /**
     * 调用 AI 服务批改主观题
     */
    @PostMapping("/subjective")
    Result<SubjectiveMarkResponse> markSubjective(@RequestBody SubjectiveMarkRequest request);

    /**
     * 调用 AI 服务生成作业综合评价
     */
    @PostMapping("/evaluate")
    Result<Map<String, String>> generateEvaluation(@RequestBody EvaluationGenerateRequest request);
}
