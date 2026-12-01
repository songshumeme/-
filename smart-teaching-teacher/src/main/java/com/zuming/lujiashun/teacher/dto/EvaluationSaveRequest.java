package com.zuming.lujiashun.teacher.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 保存作业评价请求
 */
@Data
public class EvaluationSaveRequest {

    @NotNull(message = "作业ID不能为空")
    private Long homeworkId;

    @NotNull(message = "学生ID不能为空")
    private Long studentId;

    @NotNull(message = "教师ID不能为空")
    private Long teacherId;

    @NotBlank(message = "评价内容不能为空")
    private String evaluation;
}
