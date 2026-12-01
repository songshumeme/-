package com.zuming.lujiashun.teacher.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 备课记录响应 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LessonPlanResponse {

    private Long id;
    private Long teacherId;
    private String grade;
    private String subject;
    private String topic;
    private String syllabus;
    private String lessonPlanContent;
    private String classroomQuestions;
    private String coursewareOutline;
    private String homeworkExercises;
    private String status;
    private String aiModel;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
