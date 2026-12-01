package com.zuming.lujiashun.teacher.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 人工批改记录表 - 教师复核/修改 AI 批改结果的记录
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "manual_marking_record")
public class ManualMarkingRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 关联答题记录ID */
    @Column(name = "answer_record_id", nullable = false, unique = true)
    private Long answerRecordId;

    /** 复核教师ID */
    @Column(name = "teacher_id", nullable = false)
    private Long teacherId;

    /** AI 原始评分（记录当时AI给的分数，便于对比） */
    @Column(name = "ai_score")
    private Integer aiScore;

    /** AI 原始评语 */
    @Column(name = "ai_comment", columnDefinition = "TEXT")
    private String aiComment;

    /** 教师最终评分 */
    @Column(name = "manual_score", nullable = false)
    private Integer manualScore;

    /** 教师评语 */
    @Column(name = "manual_comment", columnDefinition = "TEXT")
    private String manualComment;

    /** 状态：PENDING-待复核，REVIEWED-已复核 */
    @Column(nullable = false, length = 32)
    @Builder.Default
    private String status = "REVIEWED";

    @Column(name = "create_time", updatable = false)
    private LocalDateTime createTime;

    @Column(name = "update_time")
    private LocalDateTime updateTime;

    @PrePersist
    protected void onCreate() {
        this.createTime = LocalDateTime.now();
        this.updateTime = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updateTime = LocalDateTime.now();
    }
}
