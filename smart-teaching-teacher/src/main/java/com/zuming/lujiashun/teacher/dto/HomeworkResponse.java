package com.zuming.lujiashun.teacher.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 作业详情响应
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HomeworkResponse {

    private Long id;
    private String title;
    private String description;
    private String subject;
    private Long teacherId;
    private String grade;
    private String teacherName;
    private LocalDateTime deadline;
    private Integer totalScore;
    private String status;
    private LocalDateTime createTime;
    private List<AnswerRecordItem> answerRecords;

    /** 学生提交状态：NOT_SUBMITTED-未交, SUBMITTED-已交, REVIEWING-审批中, GRADED-已批改 */
    private String submissionStatus;

    /** 教师综合评价（学生查看已完成作业时展示） */
    private String evaluation;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AnswerRecordItem {
        private Long id;
        private Long studentId;
        private String studentUsername;
        private String studentClassName;
        private String questionContent;
        private String referenceAnswer;
        private String studentAnswer;
        private String questionType;
        private Integer maxScore;
        private Integer finalScore;
        private Integer aiScore;
        private String aiComment;
        private String errorAnalysis;
        private Boolean isAiMarked;
        private Boolean isManualMarked;
        /** 教师逐题评语（人工复核时填写） */
        private String manualComment;
    }
}
