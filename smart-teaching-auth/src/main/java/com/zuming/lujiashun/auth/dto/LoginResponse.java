package com.zuming.lujiashun.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 登录/注册响应
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponse {

    /** JWT Token */
    private String token;

    /** Token 类型 */
    @Builder.Default
    private String tokenType = "Bearer";

    /** 过期时间戳 */
    private long expireAt;

    /** 用户ID */
    private Long userId;

    /** 用户名 */
    private String username;

    /** 角色 */
    private String role;

    /** 学科（教师特有，学生为 null） */
    private String subject;

    /** 班级（学生特有，教师为 null） */
    private String className;

    /** 年级（学生特有，教师为 null） */
    private String grade;

    /** 学校 */
    private String school;

    /** 显示名称（真实姓名/昵称） */
    private String name;

    /** 电子邮箱 */
    private String email;

    /** 头像URL */
    private String avatar;

    /** 电话（教师特有，学生为 null） */
    private String phone;
}
