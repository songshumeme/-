package com.zuming.lujiashun.ai.controller;

import com.zuming.lujiashun.ai.service.AiLessonPrepService;
import com.zuming.lujiashun.common.dto.LessonPrepRequest;
import com.zuming.lujiashun.common.dto.LessonPrepResponse;
import com.zuming.lujiashun.common.result.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * AI 备课接口
 * 由 smart-teaching-teacher 通过 Feign 调用
 */
@RestController
@RequestMapping("/ai/lesson-prep")
@RequiredArgsConstructor
public class AiLessonPrepController {

    private final AiLessonPrepService aiLessonPrepService;

    /**
     * 生成教学大纲
     */
    @PostMapping("/syllabus")
    public Result<LessonPrepResponse> generateSyllabus(@RequestBody LessonPrepRequest request) {
        return Result.ok("教学大纲生成成功", aiLessonPrepService.generateSyllabus(request));
    }

    /**
     * 生成详细教案
     */
    @PostMapping("/lesson-plan")
    public Result<LessonPrepResponse> generateLessonPlan(@RequestBody LessonPrepRequest request) {
        return Result.ok("教案生成成功", aiLessonPrepService.generateLessonPlan(request));
    }

    /**
     * 生成课堂提问
     */
    @PostMapping("/questions")
    public Result<LessonPrepResponse> generateQuestions(@RequestBody LessonPrepRequest request) {
        return Result.ok("课堂提问生成成功", aiLessonPrepService.generateQuestions(request));
    }

    /**
     * 生成课件大纲
     */
    @PostMapping("/courseware-outline")
    public Result<LessonPrepResponse> generateCoursewareOutline(@RequestBody LessonPrepRequest request) {
        return Result.ok("课件大纲生成成功", aiLessonPrepService.generateCoursewareOutline(request));
    }

    /**
     * 生成课后作业
     */
    @PostMapping("/homework")
    public Result<LessonPrepResponse> generateHomework(@RequestBody LessonPrepRequest request) {
        return Result.ok("课后作业生成成功", aiLessonPrepService.generateHomework(request));
    }

    /**
     * 一键生成全部备课资源
     */
    @PostMapping("/generate-all")
    public Result<Map<String, LessonPrepResponse>> generateAll(@RequestBody LessonPrepRequest request) {
        return Result.ok("全部备课资源生成成功", aiLessonPrepService.generateAll(request));
    }
}
