package com.zuming.lujiashun.teacher.service;

import com.zuming.lujiashun.common.dto.LessonPrepRequest;
import com.zuming.lujiashun.common.dto.LessonPrepResponse;
import com.zuming.lujiashun.common.exception.BusinessException;
import com.zuming.lujiashun.common.result.Result;
import com.zuming.lujiashun.common.result.ResultCode;
import com.zuming.lujiashun.teacher.dto.LessonPlanResponse;
import com.zuming.lujiashun.teacher.dto.LessonPlanUpdateRequest;
import com.zuming.lujiashun.teacher.dto.LessonPrepGenerateRequest;
import com.zuming.lujiashun.teacher.entity.LessonPlan;
import com.zuming.lujiashun.teacher.feign.AiLessonPrepClient;
import com.zuming.lujiashun.teacher.repository.LessonPlanRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 备课服务 — 编排 AI 生成与本地持久化
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LessonPrepService {

    private final AiLessonPrepClient aiLessonPrepClient;
    private final LessonPlanRepository lessonPlanRepository;

    // ==================== AI 生成 ====================

    /**
     * 生成备课资源（支持单一类型或全部）
     */
    public LessonPlanResponse generate(LessonPrepGenerateRequest request) {
        String type = request.getGenerateType() != null ? request.getGenerateType().toUpperCase() : "ALL";

        // 构建通用请求
        LessonPrepRequest aiRequest = LessonPrepRequest.builder()
                .grade(request.getGrade())
                .subject(request.getSubject())
                .topic(request.getTopic())
                .build();

        // 是否已存在同主题备课记录
        LessonPlan lessonPlan = lessonPlanRepository
                .findByTeacherIdOrderByUpdateTimeDesc(request.getTeacherId())
                .stream()
                .filter(lp -> lp.getGrade().equals(request.getGrade())
                        && lp.getSubject().equals(request.getSubject())
                        && lp.getTopic().equals(request.getTopic()))
                .findFirst()
                .orElse(null);

        if (lessonPlan == null) {
            lessonPlan = LessonPlan.builder()
                    .teacherId(request.getTeacherId())
                    .grade(request.getGrade())
                    .subject(request.getSubject())
                    .topic(request.getTopic())
                    .status("AI_GENERATED")
                    .build();
        }

        if ("ALL".equals(type)) {
            // 一键生成全部
            LessonPrepRequest allReq = aiRequest;
            allReq.setGenerateType("ALL");

            Result<Map<String, LessonPrepResponse>> result = aiLessonPrepClient.generateAll(allReq);
            validateResult(result);

            Map<String, LessonPrepResponse> data = result.getData();
            lessonPlan.setSyllabus(getContent(data, "syllabus"));
            lessonPlan.setLessonPlanContent(getContent(data, "lessonPlan"));
            lessonPlan.setClassroomQuestions(getContent(data, "questions"));
            lessonPlan.setCoursewareOutline(getContent(data, "coursewareOutline"));
            lessonPlan.setHomeworkExercises(getContent(data, "homework"));
            lessonPlan.setAiModel(data.values().stream()
                    .findFirst().map(LessonPrepResponse::getModel).orElse(null));
        } else {
            // 单一类型生成
            aiRequest.setGenerateType(type);
            LessonPrepResponse response = callGenerator(aiRequest);

            switch (type) {
                case "SYLLABUS"            -> lessonPlan.setSyllabus(response.getContent());
                case "LESSON_PLAN"         -> lessonPlan.setLessonPlanContent(response.getContent());
                case "QUESTIONS"           -> lessonPlan.setClassroomQuestions(response.getContent());
                case "COURSEWARE_OUTLINE"  -> lessonPlan.setCoursewareOutline(response.getContent());
                case "HOMEWORK"            -> lessonPlan.setHomeworkExercises(response.getContent());
            }
            lessonPlan.setAiModel(response.getModel());
        }

        lessonPlan = lessonPlanRepository.save(lessonPlan);
        log.info("备课记录已保存: id={}, topic={}, type={}", lessonPlan.getId(), lessonPlan.getTopic(), type);

        return toResponse(lessonPlan);
    }

    // ==================== 查询 ====================

    /**
     * 根据ID查询备课记录
     */
    public LessonPlanResponse getById(Long id) {
        LessonPlan lessonPlan = lessonPlanRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ResultCode.NOT_FOUND, "备课记录不存在"));
        return toResponse(lessonPlan);
    }

    /**
     * 查询备课记录（teacherId 为空时查询全部）
     */
    public List<LessonPlanResponse> listByTeacher(Long teacherId) {
        List<LessonPlan> plans;
        if (teacherId != null) {
            plans = lessonPlanRepository.findByTeacherIdOrderByUpdateTimeDesc(teacherId);
        } else {
            plans = lessonPlanRepository.findAll();
        }
        return plans.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /**
     * 按年级+学科筛选
     */
    public List<LessonPlanResponse> listByGradeAndSubject(String grade, String subject) {
        return lessonPlanRepository.findByGradeAndSubject(grade, subject)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    // ==================== 编辑保存 ====================

    /**
     * 教师编辑并保存备课内容（支持在线编辑后保存）
     */
    public LessonPlanResponse update(LessonPlanUpdateRequest request) {
        LessonPlan lessonPlan = lessonPlanRepository.findById(request.getId())
                .orElseThrow(() -> new BusinessException(ResultCode.NOT_FOUND, "备课记录不存在"));

        boolean hasUpdate = false;

        if (request.getSyllabus() != null) {
            lessonPlan.setSyllabus(request.getSyllabus());
            hasUpdate = true;
        }
        if (request.getLessonPlanContent() != null) {
            lessonPlan.setLessonPlanContent(request.getLessonPlanContent());
            hasUpdate = true;
        }
        if (request.getClassroomQuestions() != null) {
            lessonPlan.setClassroomQuestions(request.getClassroomQuestions());
            hasUpdate = true;
        }
        if (request.getCoursewareOutline() != null) {
            lessonPlan.setCoursewareOutline(request.getCoursewareOutline());
            hasUpdate = true;
        }
        if (request.getHomeworkExercises() != null) {
            lessonPlan.setHomeworkExercises(request.getHomeworkExercises());
            hasUpdate = true;
        }

        if (hasUpdate) {
            lessonPlan.setStatus("DRAFT");
            lessonPlan = lessonPlanRepository.save(lessonPlan);
            log.info("备课记录已更新: id={}", lessonPlan.getId());
        }

        return toResponse(lessonPlan);
    }

    /**
     * 发布备课计划
     */
    public void publish(Long id) {
        LessonPlan lessonPlan = lessonPlanRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ResultCode.NOT_FOUND, "备课记录不存在"));
        lessonPlan.setStatus("PUBLISHED");
        lessonPlanRepository.save(lessonPlan);
        log.info("备课记录已发布: id={}", id);
    }

    /**
     * 删除备课记录
     */
    public void deleteById(Long id) {
        if (!lessonPlanRepository.existsById(id)) {
            throw new BusinessException(ResultCode.NOT_FOUND, "备课记录不存在");
        }
        lessonPlanRepository.deleteById(id);
        log.info("备课记录已删除: id={}", id);
    }

    // ==================== 内部方法 ====================

    /**
     * 调用单一类型的 AI 生成
     */
    private LessonPrepResponse callGenerator(LessonPrepRequest request) {
        Result<LessonPrepResponse> result = switch (request.getGenerateType()) {
            case "SYLLABUS"            -> aiLessonPrepClient.generateSyllabus(request);
            case "LESSON_PLAN"         -> aiLessonPrepClient.generateLessonPlan(request);
            case "QUESTIONS"           -> aiLessonPrepClient.generateQuestions(request);
            case "COURSEWARE_OUTLINE"  -> aiLessonPrepClient.generateCoursewareOutline(request);
            case "HOMEWORK"            -> aiLessonPrepClient.generateHomework(request);
            default -> throw new BusinessException(ResultCode.PARAM_ERROR,
                    "不支持的生成类型: " + request.getGenerateType());
        };
        validateResult(result);
        return result.getData();
    }

    /**
     * 校验 Feign 调用结果
     */
    private <T> void validateResult(Result<T> result) {
        if (result == null || result.getCode() != 200 || result.getData() == null) {
            String msg = result != null ? result.getMessage() : "无响应";
            throw new BusinessException(ResultCode.RPC_ERROR, "AI 备课服务调用失败: " + msg);
        }
    }

    private String getContent(Map<String, LessonPrepResponse> data, String key) {
        LessonPrepResponse resp = data.get(key);
        return resp != null ? resp.getContent() : null;
    }

    private LessonPlanResponse toResponse(LessonPlan entity) {
        return LessonPlanResponse.builder()
                .id(entity.getId())
                .teacherId(entity.getTeacherId())
                .grade(entity.getGrade())
                .subject(entity.getSubject())
                .topic(entity.getTopic())
                .syllabus(cleanResponseContent(entity.getSyllabus()))
                .lessonPlanContent(cleanResponseContent(entity.getLessonPlanContent()))
                .classroomQuestions(cleanResponseContent(entity.getClassroomQuestions()))
                .coursewareOutline(cleanResponseContent(entity.getCoursewareOutline()))
                .homeworkExercises(cleanResponseContent(entity.getHomeworkExercises()))
                .status(entity.getStatus())
                .aiModel(entity.getAiModel())
                .createTime(entity.getCreateTime())
                .updateTime(entity.getUpdateTime())
                .build();
    }

    /**
     * 读取时清洗：去除转义字符、JSON 结构残留（兜底旧数据）
     */
    private String cleanResponseContent(String content) {
        if (content == null || content.isEmpty()) {
            return content;
        }
        // 1. 尝试拆 JSON 外壳
        String trimmed = content.trim();
        if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
            StringBuilder sb = new StringBuilder();
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile("\"\\w+\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")
                    .matcher(trimmed);
            while (m.find()) {
                String value = m.group(1)
                        .replace("\\n", "\n")
                        .replace("\\t", "")
                        .replace("\\\"", "\"")
                        .replace("\\\\", "\\");
                if (!value.isBlank()) {
                    if (sb.length() > 0) sb.append("\n\n");
                    sb.append(value);
                }
            }
            if (sb.length() > 0) {
                content = sb.toString();
            }
        }
        // 2. 去除残留转义符 + Markdown 符号 + JSON 语法（保留 \n 换行，去除 \t 制表符）
        return content
                .replace("\\n", "\n")
                .replace("\\t", "")
                .replace("\\r", "")
                .replace("\\\"", "\"")
                .replace("\\\\", "\\")
                .replace("\t", "")
                .replace("**", "")
                .replace("__", "")
                .replace("```", "")
                .replace("\"", "")
                .replace("{", "").replace("}", "")
                .replace("[", "").replace("]", "")
                .replaceAll("\"[a-zA-Z_]\\w*\"\\s*:\\s*", "")
                .replaceAll("(?m)^#+\\s*", "")
                .replaceAll("\\n{4,}", "\n\n\n")
                .trim();
    }
}
