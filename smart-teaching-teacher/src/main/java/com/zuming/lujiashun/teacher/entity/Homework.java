package com.zuming.lujiashun.teacher.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 作业表
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "homework")
public class Homework {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 作业标题 */
    @Column(nullable = false, length = 256)
    private String title;

    /** 作业描述 */
    @Column(columnDefinition = "TEXT")
    private String description;

    /** 学科 */
    @Column(nullable = false, length = 64)
    private String subject;

    /** 布置教师ID */
    @Column(name = "teacher_id", nullable = false)
    private Long teacherId;

    /** 布置教师名称（冗余存储，避免每次查询都调 Feign） */
    @Column(name = "teacher_name", length = 128)
    private String teacherName;

    /** 年级 */
    @Column(length = 32)
    private String grade;

    /** 截止时间 */
    private LocalDateTime deadline;

    /** 总分 */
    @Column(name = "total_score", nullable = false)
    private Integer totalScore;

    /** 状态：DRAFT-草稿，PUBLISHED-已发布，CLOSED-已截止 */
    @Column(nullable = false, length = 32)
    @Builder.Default
    private String status = "DRAFT";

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
