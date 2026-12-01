package com.zuming.lujiashun.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentInfo {
    private Long id;
    private String username;
    /** 真实姓名/显示名称 */
    private String name;
    private String school;
    private String className;
    /** 年级 */
    private String grade;
}
