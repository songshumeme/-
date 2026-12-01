package com.zuming.lujiashun.teacher.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 作业评价表 - 教师对学生整份作业的综合评价
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "homework_evaluation", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"homework_id", "student_id"})
})
public class HomeworkEvaluation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 作业ID */
    @Column(name = "homework_id", nullable = false)
    private Long homeworkId;

    /** 学生ID */
    @Column(name = "student_id", nullable = false)
    private Long studentId;

    /** 评价教师ID */
    @Column(name = "teacher_id", nullable = false)
    private Long teacherId;

    /** 评价内容（TEXT） */
    @Column(name = "evaluation", columnDefinition = "TEXT")
    private String evaluation;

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
