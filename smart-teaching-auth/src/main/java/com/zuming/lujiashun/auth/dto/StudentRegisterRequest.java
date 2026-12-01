package com.zuming.lujiashun.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 学生注册请求
 */
@Data
public class StudentRegisterRequest {

    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 64, message = "用户名长度需在3-64之间")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 32, message = "密码长度需在6-32之间")
    private String password;

    @NotBlank(message = "学校不能为空")
    private String school;

    @NotBlank(message = "班级不能为空")
    private String className;

    /** 年级 */
    @NotBlank(message = "年级不能为空")
    private String grade;

    /** 真实姓名/显示名称（可选） */
    private String name;
}
