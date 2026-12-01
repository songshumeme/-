package com.zuming.lujiashun.auth.service;

import com.zuming.lujiashun.auth.dto.LoginRequest;
import com.zuming.lujiashun.auth.dto.LoginResponse;
import com.zuming.lujiashun.auth.dto.RegisterRequest;
import com.zuming.lujiashun.auth.dto.StudentInfo;
import com.zuming.lujiashun.auth.dto.StudentRegisterRequest;
import com.zuming.lujiashun.auth.dto.TeacherInfo;

import java.util.List;
import java.util.Map;

/**
 * 认证服务接口
 */
public interface AuthService {

    /**
     * 教师注册
     */
    LoginResponse register(RegisterRequest request);

    /**
     * 学生注册
     */
    LoginResponse studentRegister(StudentRegisterRequest request);

    /**
     * 统一登录（教师+学生）
     */
    LoginResponse login(LoginRequest request);

    /**
     * 批量查询学生信息
     */
    List<StudentInfo> getStudentInfoBatch(List<Long> ids);

    /**
     * 搜索教师（按ID或名字）
     */
    List<TeacherInfo> searchTeachers(String keyword);

    /**
     * 根据ID获取教师信息
     */
    TeacherInfo getTeacherInfo(Long id);

    /**
     * 获取用户个人资料
     */
    Map<String, Object> getProfile(Long userId, String role);

    /**
     * 更新用户个人资料
     */
    Map<String, Object> updateProfile(Long userId, String role, Map<String, Object> updates);
}
