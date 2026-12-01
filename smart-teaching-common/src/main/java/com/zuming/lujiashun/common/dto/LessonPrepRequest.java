package com.zuming.lujiashun.common.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * AI 备课请求（公共 DTO，同时用于 teacher→ai 的 Feign 调用）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LessonPrepRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 年级，如 "高一"、"八年级" */
    private String grade;

    /** 学科，如 "数学"、"语文" */
    private String subject;

    /** 课程主题，如 "函数单调性" */
    private String topic;

    /**
     * 生成类型：
     * SYLLABUS — 教学大纲
     * LESSON_PLAN — 详细教案
     * QUESTIONS — 课堂提问
     * COURSEWARE_OUTLINE — 课件大纲
     * HOMEWORK — 课后作业
     */
    private String generateType;
}
