package com.zuming.lujiashun.ai.controller;

import com.zuming.lujiashun.ai.service.AiMarkingService;
import com.zuming.lujiashun.common.dto.EvaluationGenerateRequest;
import com.zuming.lujiashun.common.dto.SubjectiveMarkRequest;
import com.zuming.lujiashun.common.dto.SubjectiveMarkResponse;
import com.zuming.lujiashun.common.result.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * AI 批改接口
 */
@RestController
@RequestMapping("/ai/mark")
@RequiredArgsConstructor
public class AiMarkingController {

    private final AiMarkingService aiMarkingService;

    /**
     * 主观题 AI 批改
     * 由 smart-teaching-teacher 通过 Feign 调用
     */
    @PostMapping("/subjective")
    public Result<SubjectiveMarkResponse> markSubjective(@RequestBody SubjectiveMarkRequest request) {
        SubjectiveMarkResponse response = aiMarkingService.correctSubjectiveQuestion(request);
        return Result.ok("AI 批改完成", response);
    }

    /**
     * AI 生成作业综合评价
     * 由 smart-teaching-teacher 通过 Feign 调用
     */
    @PostMapping("/evaluate")
    public Result<Map<String, String>> generateEvaluation(@RequestBody EvaluationGenerateRequest request) {
        String evaluation = aiMarkingService.generateEvaluation(request);
        return Result.ok("评价生成成功", Map.of("evaluation", evaluation));
    }
}
