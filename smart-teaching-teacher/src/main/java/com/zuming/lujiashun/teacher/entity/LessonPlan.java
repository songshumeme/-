package com.zuming.lujiashun.teacher.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 备课记录表 — 存储 AI 生成的完整备课内容，支持教师在线编辑
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "lesson_plan")
public class LessonPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 关联教师ID */
    @Column(name = "teacher_id", nullable = false)
    private Long teacherId;

    /** 年级 */
    @Column(nullable = false, length = 32)
    private String grade;

    /** 学科 */
    @Column(nullable = false, length = 64)
    private String subject;

    /** 课程主题 */
    @Column(nullable = false, length = 256)
    private String topic;

    /** 教学大纲（Markdown） */
    @Column(columnDefinition = "LONGTEXT")
    private String syllabus;

    /** 详细教案（Markdown） */
    @Column(name = "lesson_plan_content", columnDefinition = "LONGTEXT")
    private String lessonPlanContent;

    /** 课堂提问（Markdown） */
    @Column(name = "classroom_questions", columnDefinition = "LONGTEXT")
    private String classroomQuestions;

    /** 课件大纲（Markdown） */
    @Column(name = "courseware_outline", columnDefinition = "LONGTEXT")
    private String coursewareOutline;

    /** 课后作业（Markdown） */
    @Column(name = "homework_exercises", columnDefinition = "LONGTEXT")
    private String homeworkExercises;

    /**
     * 状态：
     * AI_GENERATED — AI 已生成，待教师确认
     * DRAFT — 教师编辑中
     * PUBLISHED — 已发布使用
     */
    @Column(nullable = false, length = 32)
    @Builder.Default
    private String status = "AI_GENERATED";

    /** AI 模型名称（记录由哪个模型生成） */
    @Column(name = "ai_model", length = 64)
    private String aiModel;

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
