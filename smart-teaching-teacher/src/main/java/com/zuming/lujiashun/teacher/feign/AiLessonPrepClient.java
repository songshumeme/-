package com.zuming.lujiashun.teacher.feign;

import com.zuming.lujiashun.common.dto.LessonPrepRequest;
import com.zuming.lujiashun.common.dto.LessonPrepResponse;
import com.zuming.lujiashun.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

/**
 * AI 备课服务 Feign 客户端
 */
@FeignClient(name = "smart-teaching-ai", contextId = "aiLessonPrepClient", path = "/ai/lesson-prep")
public interface AiLessonPrepClient {

    /** 生成教学大纲 */
    @PostMapping("/syllabus")
    Result<LessonPrepResponse> generateSyllabus(@RequestBody LessonPrepRequest request);

    /** 生成详细教案 */
    @PostMapping("/lesson-plan")
    Result<LessonPrepResponse> generateLessonPlan(@RequestBody LessonPrepRequest request);

    /** 生成课堂提问 */
    @PostMapping("/questions")
    Result<LessonPrepResponse> generateQuestions(@RequestBody LessonPrepRequest request);

    /** 生成课件大纲 */
    @PostMapping("/courseware-outline")
    Result<LessonPrepResponse> generateCoursewareOutline(@RequestBody LessonPrepRequest request);

    /** 生成课后作业 */
    @PostMapping("/homework")
    Result<LessonPrepResponse> generateHomework(@RequestBody LessonPrepRequest request);

    /** 一键生成全部 */
    @PostMapping("/generate-all")
    Result<Map<String, LessonPrepResponse>> generateAll(@RequestBody LessonPrepRequest request);
}
