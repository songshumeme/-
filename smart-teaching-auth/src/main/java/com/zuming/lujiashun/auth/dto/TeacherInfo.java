package com.zuming.lujiashun.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TeacherInfo {
    private Long id;
    private String username;
    private String name;
    private String school;
    private String subject;
}
