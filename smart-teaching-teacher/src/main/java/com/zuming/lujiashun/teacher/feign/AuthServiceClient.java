package com.zuming.lujiashun.teacher.feign;

import com.zuming.lujiashun.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

/**
 * 认证服务 Feign 客户端（查询用户信息）
 */
@FeignClient(name = "smart-teaching-auth", contextId = "authClient", path = "/auth")
public interface AuthServiceClient {

    /** 批量查询学生信息（ids 为逗号分隔的 ID 字符串，避免 Feign List 序列化问题） */
    @GetMapping("/students/batch")
    Result<List<Map<String, Object>>> getStudentInfoBatch(@RequestParam("ids") String ids);

    /** 搜索教师（按ID或名字） */
    @GetMapping("/teachers/search")
    Result<List<Map<String, Object>>> searchTeachers(@RequestParam("keyword") String keyword);

    /** 根据ID获取教师信息 */
    @GetMapping("/teachers/{id}")
    Result<Map<String, Object>> getTeacherInfo(@PathVariable("id") Long id);
}
