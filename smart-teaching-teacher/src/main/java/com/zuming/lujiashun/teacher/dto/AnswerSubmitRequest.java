package com.zuming.lujiashun.teacher.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 学生提交答案请求
 */
@Data
public class AnswerSubmitRequest {

    @NotNull(message = "作业ID不能为空")
    private Long homeworkId;

    @NotNull(message = "学生ID不能为空")
    private Long studentId;

    @NotEmpty(message = "答案列表不能为空")
    private List<AnswerItem> answers;

    @Data
    public static class AnswerItem {
        @NotNull(message = "答题记录ID不能为空")
        private Long answerRecordId;

        private String studentAnswer;
    }
}
