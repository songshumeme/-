package com.zuming.lujiashun.auth.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 教师用户表
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "teacher")
public class Teacher {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 用户名 */
    @Column(nullable = false, unique = true, length = 64)
    private String username;

    /** 密码（BCrypt 加密后） */
    @Column(nullable = false, length = 256)
    private String password;

    /** 电话 */
    @Column(nullable = false, length = 32)
    private String phone;

    /** 学校 */
    @Column(nullable = false, length = 128)
    private String school;

    /** 任教学科 */
    @Column(nullable = false, length = 64)
    private String subject;

    /** 显示名称（真实姓名/昵称） */
    @Column(length = 64)
    private String name;

    /** 电子邮箱 */
    @Column(length = 128)
    private String email;

    /** 头像URL */
    @Column(length = 512)
    private String avatar;

    /** 角色（默认 "TEACHER"） */
    @Column(nullable = false, length = 32)
    @Builder.Default
    private String role = "TEACHER";

    /** 创建时间 */
    @Column(name = "create_time", updatable = false)
    private LocalDateTime createTime;

    /** 更新时间 */
    @Column(name = "update_time")
    private LocalDateTime updateTime;

    @PrePersist
    protected void onCreate() {
        this.createTime = LocalDateTime.now();
        this.updateTime = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updateTime = LocalDateTime.now();
    }
}
