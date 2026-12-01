package com.zuming.lujiashun.teacher.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 创建作业请求
 */
@Data
public class HomeworkCreateRequest {

    @NotBlank(message = "作业标题不能为空")
    private String title;

    private String description;

    @NotBlank(message = "学科不能为空")
    private String subject;

    @NotNull(message = "教师ID不能为空")
    private Long teacherId;

    /** 目标年级 */
    private String grade;

    private LocalDateTime deadline;

    /** 题目列表 */
    @NotEmpty(message = "题目列表不能为空")
    private List<QuestionItem> questions;

    /**
     * 题目项
     */
    @Data
    public static class QuestionItem {
        @NotBlank(message = "题目内容不能为空")
        private String questionContent;

        /** 参考答案（客观题必填） */
        private String referenceAnswer;

        /** OBJECTIVE / SUBJECTIVE / FILL_BLANK / CHOICE */
        @NotBlank(message = "题目类型不能为空")
        private String questionType;

        @NotNull(message = "分值不能为空")
        private Integer maxScore;
    }
}
