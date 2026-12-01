package com.zuming.lujiashun.teacher.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 修改作业请求
 */
@Data
public class UpdateHomeworkRequest {

    /** 作业标题（不传则不更新） */
    private String title;

    /** 作业描述（不传则不更新） */
    private String description;

    /** 学科（不传则不更新） */
    private String subject;

    /** 年级（不传则不更新） */
    private String grade;

    /** 截止时间（不传则不更新） */
    private LocalDateTime deadline;

    /** 题目列表（不传则不更新题目，传空列表则清空题目） */
    private List<QuestionItem> questions;

    @Data
    public static class QuestionItem {
        private String questionContent;
        private String referenceAnswer;
        private String questionType;
        private Integer maxScore;
    }
}
