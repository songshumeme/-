package com.zuming.lujiashun.teacher.controller;

import com.zuming.lujiashun.common.result.Result;
import com.zuming.lujiashun.teacher.dto.LessonPlanResponse;
import com.zuming.lujiashun.teacher.dto.LessonPlanUpdateRequest;
import com.zuming.lujiashun.teacher.dto.LessonPrepGenerateRequest;
import com.zuming.lujiashun.teacher.service.LessonPrepService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * AI 辅助备课接口 — 教师端
 */
@RestController
@RequestMapping("/teacher/lesson-prep")
@RequiredArgsConstructor
public class LessonPrepController {

    private final LessonPrepService lessonPrepService;

    // ==================== AI 生成 ====================

    /**
     * 发起 AI 备课生成
     * generateType 可选值：ALL（默认）/ SYLLABUS / LESSON_PLAN / QUESTIONS / COURSEWARE_OUTLINE / HOMEWORK
     */
    @PostMapping("/generate")
    public Result<LessonPlanResponse> generate(@Valid @RequestBody LessonPrepGenerateRequest request) {
        return Result.ok("备课资源生成成功", lessonPrepService.generate(request));
    }

    // ==================== 查询 ====================

    /**
     * 查询备课记录详情（用于在线编辑预览）
     */
    @GetMapping("/{id}")
    public Result<LessonPlanResponse> getById(@PathVariable("id") Long id) {
        return Result.ok(lessonPrepService.getById(id));
    }

    /**
     * 查询备课记录列表（支持可选筛选条件）
     * 不传参数 → 查全部；传 grade+subject → 按年级学科筛选
     */
    @GetMapping("/list")
    public Result<List<LessonPlanResponse>> list(
            @RequestParam(name = "teacherId", required = false) Long teacherId,
            @RequestParam(name = "grade", required = false) String grade,
            @RequestParam(name = "subject", required = false) String subject) {
        if (teacherId != null) {
            return Result.ok(lessonPrepService.listByTeacher(teacherId));
        }
        if (grade != null && subject != null) {
            return Result.ok(lessonPrepService.listByGradeAndSubject(grade, subject));
        }
        return Result.ok(lessonPrepService.listByTeacher(null));
    }

    // ==================== 编辑保存 ====================

    /**
     * 保存教师编辑后的备课内容（支持在线编辑）
     */
    @PutMapping("/update")
    public Result<LessonPlanResponse> update(@Valid @RequestBody LessonPlanUpdateRequest request) {
        return Result.ok("备课内容已保存", lessonPrepService.update(request));
    }

    /**
     * 发布备课计划
     */
    @PutMapping("/publish/{id}")
    public Result<Void> publish(@PathVariable("id") Long id) {
        lessonPrepService.publish(id);
        return Result.ok();
    }

    /**
     * 删除备课记录
     */
    @PostMapping("/delete/{id}")
    public Result<Void> delete(@PathVariable("id") Long id) {
        lessonPrepService.deleteById(id);
        return Result.ok("备课记录已删除");
    }
}
