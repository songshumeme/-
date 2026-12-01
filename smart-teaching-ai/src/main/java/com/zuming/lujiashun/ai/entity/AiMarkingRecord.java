package com.zuming.lujiashun.ai.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * AI 批改记录表 - 记录每次大模型批改的原始数据
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "ai_marking_record")
public class AiMarkingRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 关联答题记录ID（teacher 模块的 answer_record.id） */
    @Column(name = "answer_record_id", nullable = false)
    private Long answerRecordId;

    /** 作业ID */
    @Column(name = "homework_id", nullable = false)
    private Long homeworkId;

    /** 学生ID */
    @Column(name = "student_id", nullable = false)
    private Long studentId;

    /** 题目内容（冗余存储，便于追溯） */
    @Column(name = "question_content", columnDefinition = "TEXT", nullable = false)
    private String questionContent;

    /** 学生答案 */
    @Column(name = "student_answer", columnDefinition = "TEXT", nullable = false)
    private String studentAnswer;

    /** 参考答案 */
    @Column(name = "reference_answer", columnDefinition = "TEXT")
    private String referenceAnswer;

    /** 满分 */
    @Column(name = "max_score", nullable = false)
    private Integer maxScore;

    /** AI 评分 */
    @Column(name = "ai_score", nullable = false)
    private Integer aiScore;

    /** AI 评语 */
    @Column(name = "ai_comment", columnDefinition = "TEXT")
    private String aiComment;

    /** 错误分析 */
    @Column(name = "error_analysis", columnDefinition = "TEXT")
    private String errorAnalysis;

    /** 使用的 AI 模型 */
    @Column(name = "ai_model", length = 64)
    private String aiModel;

    /** AI 原始响应（大模型返回的完整 JSON/文本） */
    @Column(name = "ai_raw_response", columnDefinition = "TEXT")
    private String aiRawResponse;

    /** 创建时间 */
    @Column(name = "create_time", updatable = false)
    private LocalDateTime createTime;

    @PrePersist
    protected void onCreate() {
        this.createTime = LocalDateTime.now();
    }
}
