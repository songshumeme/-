package com.zuming.lujiashun.auth.controller;

import com.zuming.lujiashun.auth.dto.LoginRequest;
import com.zuming.lujiashun.auth.dto.LoginResponse;
import com.zuming.lujiashun.auth.dto.RegisterRequest;
import com.zuming.lujiashun.auth.dto.StudentInfo;
import com.zuming.lujiashun.auth.dto.StudentRegisterRequest;
import com.zuming.lujiashun.auth.dto.TeacherInfo;
import com.zuming.lujiashun.auth.service.AuthService;
import com.zuming.lujiashun.common.result.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 认证授权接口
 */
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * 教师注册
     */
    @PostMapping("/register")
    public Result<LoginResponse> register(@Valid @RequestBody RegisterRequest request) {
        LoginResponse response = authService.register(request);
        return Result.ok("注册成功", response);
    }

    /**
     * 学生注册
     */
    @PostMapping("/student/register")
    public Result<LoginResponse> studentRegister(@Valid @RequestBody StudentRegisterRequest request) {
        LoginResponse response = authService.studentRegister(request);
        return Result.ok("注册成功", response);
    }

    /**
     * 统一登录（教师+学生）
     */
    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = authService.login(request);
        return Result.ok("登录成功", response);
    }

    /**
     * 批量查询学生信息（ids 为逗号分隔的 ID 字符串，如 1,2,3）
     */
    @GetMapping("/students/batch")
    public Result<List<Map<String, Object>>> getStudentInfoBatch(@RequestParam("ids") String idsStr) {
        List<Long> ids = Arrays.stream(idsStr.split(","))
                .filter(s -> !s.isBlank())
                .map(Long::parseLong)
                .collect(Collectors.toList());
        if (ids.isEmpty()) {
            return Result.ok(List.of());
        }
        List<Map<String, Object>> list = authService.getStudentInfoBatch(ids).stream()
                .map(s -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("id", s.getId());
                    map.put("username", s.getUsername());
                    map.put("name", s.getName());
                    map.put("school", s.getSchool());
                    map.put("className", s.getClassName());
                    map.put("grade", s.getGrade());
                    return map;
                })
                .collect(Collectors.toList());
        return Result.ok(list);
    }

    /**
     * 搜索教师（按ID或名字）
     */
    @GetMapping("/teachers/search")
    public Result<List<Map<String, Object>>> searchTeachers(@RequestParam("keyword") String keyword) {
        List<Map<String, Object>> list = authService.searchTeachers(keyword).stream()
                .map(t -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("id", t.getId());
                    map.put("username", t.getUsername());
                    map.put("school", t.getSchool());
                    map.put("subject", t.getSubject());
                    return map;
                })
                .collect(Collectors.toList());
        return Result.ok(list);
    }

    /**
     * 根据ID获取教师信息（返回 Map，与 Feign 客户端声明类型一致）
     */
    @GetMapping("/teachers/{id}")
    public Result<Map<String, Object>> getTeacherInfo(@PathVariable("id") Long id) {
        TeacherInfo info = authService.getTeacherInfo(id);
        Map<String, Object> map = new HashMap<>();
        map.put("id", info.getId());
        map.put("username", info.getUsername());
        map.put("name", info.getName());
        map.put("school", info.getSchool());
        map.put("subject", info.getSubject());
        return Result.ok(map);
    }

    /**
     * 获取当前用户个人资料
     */
    @GetMapping("/profile")
    public Result<Map<String, Object>> getProfile(@RequestParam("userId") Long userId,
                                                   @RequestParam("role") String role) {
        Map<String, Object> profile = authService.getProfile(userId, role);
        return Result.ok(profile);
    }

    /**
     * 更新当前用户个人资料
     */
    @PutMapping("/profile")
    public Result<Map<String, Object>> updateProfile(@RequestParam("userId") Long userId,
                                                      @RequestParam("role") String role,
                                                      @RequestBody Map<String, Object> updates) {
        Map<String, Object> updated = authService.updateProfile(userId, role, updates);
        return Result.ok("资料更新成功", updated);
    }
}
