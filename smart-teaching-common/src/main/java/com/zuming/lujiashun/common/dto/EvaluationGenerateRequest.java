package com.zuming.lujiashun.common.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * AI 生成作业评语请求（teacher → ai）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EvaluationGenerateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 作业ID */
    private Long homeworkId;

    /** 作业标题 */
    private String homeworkTitle;

    /** 学科 */
    private String subject;

    /** 学生ID */
    private Long studentId;

    /** 学生答案列表 */
    private List<AnswerItem> answers;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AnswerItem implements Serializable {
        /** 题目内容 */
        private String questionContent;
        /** 参考答案 */
        private String referenceAnswer;
        /** 学生答案 */
        private String studentAnswer;
        /** 满分 */
        private Integer maxScore;
        /** AI评分（如有） */
        private Integer aiScore;
    }
}
