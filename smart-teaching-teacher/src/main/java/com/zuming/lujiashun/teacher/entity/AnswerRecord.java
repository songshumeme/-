package com.zuming.lujiashun.teacher.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 答题记录表 - 记录学生对每道题的作答
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "answer_record")
public class AnswerRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 关联作业ID */
    @Column(name = "homework_id", nullable = false)
    private Long homeworkId;

    /** 学生ID */
    @Column(name = "student_id", nullable = false)
    private Long studentId;

    /** 题目内容 */
    @Column(name = "question_content", columnDefinition = "TEXT", nullable = false)
    private String questionContent;

    /** 参考答案（客观题必填，主观题可选） */
    @Column(name = "reference_answer", columnDefinition = "TEXT")
    private String referenceAnswer;

    /** 学生答案 */
    @Column(name = "student_answer", columnDefinition = "TEXT")
    private String studentAnswer;

    /** 题目类型：OBJECTIVE-客观题，SUBJECTIVE-主观题，FILL_BLANK-填空题，CHOICE-选择题 */
    @Column(name = "question_type", nullable = false, length = 32)
    private String questionType;

    /** 分值 */
    @Column(name = "max_score", nullable = false)
    private Integer maxScore;

    // ========== 得分字段 ==========

    /** 最终得分（系统自动判分 or 人工确认后填入） */
    @Column(name = "final_score")
    private Integer finalScore;

    /** AI 评分 */
    @Column(name = "ai_score")
    private Integer aiScore;

    /** AI 评语 */
    @Column(name = "ai_comment", columnDefinition = "TEXT")
    private String aiComment;

    /** AI 错误分析 */
    @Column(name = "error_analysis", columnDefinition = "TEXT")
    private String errorAnalysis;

    /** AI 是否已批改 */
    @Column(name = "is_ai_marked", nullable = false)
    @Builder.Default
    private Boolean isAiMarked = false;

    /** 教师是否已复核 */
    @Column(name = "is_manual_marked", nullable = false)
    @Builder.Default
    private Boolean isManualMarked = false;

    /** 教师逐题评语（人工复核时填写） */
    @Column(name = "manual_comment", columnDefinition = "TEXT")
    private String manualComment;

    @Column(name = "create_time", updatable = false)
    private LocalDateTime createTime;

    @PrePersist
    protected void onCreate() {
        this.createTime = LocalDateTime.now();
    }
}
