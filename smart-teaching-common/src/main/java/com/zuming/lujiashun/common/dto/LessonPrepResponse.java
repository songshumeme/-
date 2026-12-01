package com.zuming.lujiashun.common.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * AI 备课响应（公共 DTO）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LessonPrepResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 生成内容 */
    private String content;

    /** 生成类型 */
    private String generateType;

    /** AI 模型名称 */
    private String model;
}
