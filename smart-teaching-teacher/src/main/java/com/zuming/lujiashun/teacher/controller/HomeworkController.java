package com.zuming.lujiashun.teacher.controller;

import com.zuming.lujiashun.common.dto.SubjectiveMarkResponse;
import com.zuming.lujiashun.common.result.Result;
import com.zuming.lujiashun.teacher.dto.*;
import com.zuming.lujiashun.teacher.entity.AnswerRecord;
import com.zuming.lujiashun.teacher.entity.HomeworkEvaluation;
import com.zuming.lujiashun.teacher.entity.ManualMarkingRecord;
import com.zuming.lujiashun.teacher.service.HomeworkService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 作业管理接口
 */
@RestController
@RequestMapping("/teacher/homework")
@RequiredArgsConstructor
public class HomeworkController {

    private final HomeworkService homeworkService;

    // ==================== 作业管理 ====================

    /**
     * 教师布置作业（含题目列表）
     */
    @PostMapping("/create")
    public Result<HomeworkResponse> createHomework(@Valid @RequestBody HomeworkCreateRequest request) {
        return Result.ok("作业布置成功", homeworkService.createHomework(request));
    }

    /**
     * 教师修改已发布的作业（元信息 + 题目列表）
     */
    @PutMapping("/{homeworkId}")
    public Result<HomeworkResponse> updateHomework(@PathVariable("homeworkId") Long homeworkId,
                                                    @RequestBody UpdateHomeworkRequest request) {
        return Result.ok("作业修改成功", homeworkService.updateHomework(homeworkId, request));
    }

    /**
     * 查看作业详情（含所有答题记录）
     */
    @GetMapping("/{homeworkId}")
    public Result<HomeworkResponse> getHomeworkDetail(@PathVariable("homeworkId") Long homeworkId) {
        return Result.ok(homeworkService.getHomeworkDetail(homeworkId));
    }

    /**
     * 学生查看作业详情（仅显示该学生自己的答题记录 + 教师评价）
     */
    @GetMapping("/{homeworkId}/student/{studentId}")
    public Result<HomeworkResponse> getHomeworkDetailForStudent(@PathVariable("homeworkId") Long homeworkId,
                                                                 @PathVariable("studentId") Long studentId) {
        return Result.ok(homeworkService.getHomeworkDetailForStudent(homeworkId, studentId));
    }

    /**
     * 获取所有已发布的作业列表（学生端浏览用）
     */
    @GetMapping("/list")
    public Result<List<HomeworkResponse>> listHomework() {
        return Result.ok(homeworkService.listHomework());
    }

    /**
     * 学生端获取已发布作业列表（含教师名称 + 该学生的提交状态）
     */
    @GetMapping("/student-list")
    public Result<List<HomeworkResponse>> listHomeworkForStudent(@RequestParam("studentId") Long studentId) {
        return Result.ok(homeworkService.listHomeworkForStudent(studentId));
    }

    // ==================== 答题提交 ====================

    /**
     * 学生提交答案（客观题自动批改）
     */
    @PostMapping("/submit")
    public Result<List<AnswerRecord>> submitAnswers(@Valid @RequestBody AnswerSubmitRequest request) {
        return Result.ok("提交成功", homeworkService.submitAnswers(request));
    }

    // ==================== AI 批改 ====================

    /**
     * 对单道主观题进行 AI 批改
     */
    @PostMapping("/ai-mark/{answerRecordId}")
    public Result<SubjectiveMarkResponse> aiMarkSubjective(@PathVariable("answerRecordId") Long answerRecordId) {
        return Result.ok("AI 批改完成", homeworkService.aiMarkSubjective(answerRecordId));
    }

    /**
     * 对整份作业的所有主观题批量 AI 批改
     */
    @PostMapping("/ai-mark/batch/{homeworkId}")
    public Result<Map<String, Object>> batchAiMark(@PathVariable("homeworkId") Long homeworkId) {
        int count = homeworkService.batchAiMark(homeworkId);
        return Result.ok(Map.of("homeworkId", homeworkId, "markedCount", count));
    }

    // ==================== 作业评价 ====================

    /**
     * AI 生成作业综合评价（不保存，仅返回文本供教师编辑）
     */
    @PostMapping("/generate-evaluation")
    public Result<String> generateEvaluation(@RequestParam("homeworkId") Long homeworkId,
                                             @RequestParam("studentId") Long studentId) {
        return Result.ok("评价生成成功", homeworkService.generateEvaluation(homeworkId, studentId));
    }

    /**
     * 保存作业评价（教师可AI生成后编辑，或自行撰写）
     */
    @PostMapping("/save-evaluation")
    public Result<HomeworkEvaluation> saveEvaluation(@Valid @RequestBody EvaluationSaveRequest request) {
        return Result.ok("评价已保存", homeworkService.saveEvaluation(request));
    }

    /**
     * 查询作业评价
     */
    @GetMapping("/evaluation")
    public Result<Map<String, Object>> getEvaluation(@RequestParam("homeworkId") Long homeworkId,
                                                      @RequestParam("studentId") Long studentId) {
        Map<String, Object> evaluation = homeworkService.getEvaluation(homeworkId, studentId);
        return evaluation != null ? Result.ok(evaluation) : Result.ok("暂无评价");
    }

    // ==================== 人工复核（保留兼容） ====================

    /**
     * 教师人工复核批改
     */
    @PostMapping("/manual-mark")
    public Result<ManualMarkingRecord> manualMark(@Valid @RequestBody ManualMarkRequest request) {
        return Result.ok("人工批改已保存", homeworkService.manualMark(request));
    }

    /**
     * 删除作业（含关联的答题记录和人工批改记录）
     */
    @DeleteMapping("/{homeworkId}")
    public Result<Void> deleteHomework(@PathVariable("homeworkId") Long homeworkId) {
        homeworkService.deleteHomework(homeworkId);
        return Result.ok("作业已删除");
    }

    /**
     * 获取教师自己的作业列表
     */
    @GetMapping("/my")
    public Result<List<HomeworkResponse>> listMyHomework(@RequestParam("teacherId") Long teacherId) {
        return Result.ok(homeworkService.listByTeacher(teacherId));
    }

    /**
     * 获取教师所有作业的学生提交（按班级分组排序）
     */
    @GetMapping("/submissions")
    public Result<List<Map<String, Object>>> getSubmissions(@RequestParam("teacherId") Long teacherId) {
        return Result.ok(homeworkService.getSubmissionsByTeacher(teacherId));
    }

    /**
     * 获取教师未AI批改的主观题列表
     */
    @GetMapping("/unmarked")
    public Result<List<Map<String, Object>>> getUnmarked(@RequestParam("teacherId") Long teacherId) {
        return Result.ok(homeworkService.getUnmarkedForTeacher(teacherId));
    }

    /**
     * 对选中的答题记录进行AI批改
     */
    @PostMapping("/ai-mark/selected")
    public Result<Map<String, Object>> aiMarkSelected(@RequestBody List<Long> answerRecordIds) {
        int count = homeworkService.aiMarkSelected(answerRecordIds);
        return Result.ok(Map.of("markedCount", count, "total", answerRecordIds.size()));
    }
}
