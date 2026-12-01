package com.zuming.lujiashun.teacher.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 教师发起备课请求 DTO
 */
@Data
public class LessonPrepGenerateRequest {

    @NotBlank(message = "年级不能为空")
    private String grade;

    @NotBlank(message = "学科不能为空")
    private String subject;

    @NotBlank(message = "课程主题不能为空")
    private String topic;

    @NotNull(message = "教师ID不能为空")
    private Long teacherId;

    /**
     * 生成类型（可选）：
     * SYLLABUS / LESSON_PLAN / QUESTIONS / COURSEWARE_OUTLINE / HOMEWORK / ALL
     * 不传或传 "ALL" 则一键生成全部
     */
    private String generateType;
}
