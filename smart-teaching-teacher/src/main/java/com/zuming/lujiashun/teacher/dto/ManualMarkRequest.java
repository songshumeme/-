package com.zuming.lujiashun.teacher.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 教师人工复核批改请求
 */
@Data
public class ManualMarkRequest {

    @NotNull(message = "答题记录ID不能为空")
    private Long answerRecordId;

    @NotNull(message = "教师ID不能为空")
    private Long teacherId;

    @NotNull(message = "最终评分不能为空")
    private Integer manualScore;

    /** 教师评语（可选） */
    private String manualComment;
}
