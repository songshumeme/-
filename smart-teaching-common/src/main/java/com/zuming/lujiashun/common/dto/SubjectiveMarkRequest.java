package com.zuming.lujiashun.common.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 主观题 AI 批改请求（teacher → ai）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubjectiveMarkRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 作业ID */
    private Long homeworkId;

    /** 答题记录ID */
    private Long answerRecordId;

    /** 学生ID */
    private Long studentId;

    /** 题目内容 */
    private String questionContent;

    /** 参考答案（可选） */
    private String referenceAnswer;

    /** 学生答案 */
    private String studentAnswer;

    /** 满分 */
    private Integer maxScore;

    /** 学科（数学/语文/英语等） */
    private String subject;
}
