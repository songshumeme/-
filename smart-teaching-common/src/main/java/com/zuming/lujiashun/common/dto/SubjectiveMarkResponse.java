package com.zuming.lujiashun.common.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 主观题 AI 批改响应（ai → teacher）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubjectiveMarkResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 批改记录ID */
    private Long markingRecordId;

    /** AI 评分 */
    private Integer score;

    /** AI 评语 */
    private String comment;

    /** 错误分析 */
    private String errorAnalysis;

    /** AI 原始响应（大模型返回的完整 JSON） */
    private String rawResponse;
}
