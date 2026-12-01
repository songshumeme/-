package com.zuming.lujiashun.teacher.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 教师编辑/保存备课内容请求
 */
@Data
public class LessonPlanUpdateRequest {

    @NotNull(message = "备课记录ID不能为空")
    private Long id;

    /** 教学大纲（编辑后内容） */
    private String syllabus;

    /** 详细教案（编辑后内容） */
    private String lessonPlanContent;

    /** 课堂提问（编辑后内容） */
    private String classroomQuestions;

    /** 课件大纲（编辑后内容） */
    private String coursewareOutline;

    /** 课后作业（编辑后内容） */
    private String homeworkExercises;
}
