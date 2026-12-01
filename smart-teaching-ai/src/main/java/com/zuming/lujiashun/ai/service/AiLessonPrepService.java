package com.zuming.lujiashun.ai.service;

import com.zuming.lujiashun.ai.client.DeepSeekClient;
import com.zuming.lujiashun.common.dto.LessonPrepRequest;
import com.zuming.lujiashun.common.dto.LessonPrepResponse;
import com.zuming.lujiashun.common.exception.BusinessException;
import com.zuming.lujiashun.common.result.ResultCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * AI 备课服务 — 封装教学大纲、教案、提问、课件、作业的生成逻辑
 * 使用 PromptTemplate 思想，通过参数化 Prompt 调用大模型
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiLessonPrepService {

    private final DeepSeekClient deepSeekClient;

    /** 输出格式硬性约束（所有模板共用） */
    private static final String FORMAT_RULES = """

            【输出格式硬性约束（极其重要，必须遵守）】
            1. 禁止使用 Markdown：回答中严禁出现 #、**、*、---、` 等任何格式标记符号。
            2. 纯文本结构化：层级标题请用中文【方括号】包裹，例如【教学目标】；子条目请用数字序号加顿号，例如 1、 或 1.。
            3. 标点规范：内容之间用中文句号"。"或分号"；"分隔。
            4. 换行处理：允许使用换行符来分段，但严禁输出多余的制表符或连续多个空行。
            """;

    /** Prompt 模板注册表 */
    private static final Map<String, String> SYSTEM_PROMPTS = Map.of(
            "SYLLABUS", """
                    你是一位拥有20年教学经验的%s教研员，精通课程标准和教材编写。
                    请以专业、严谨的风格为教师生成教学大纲。

                    【输出要求】
                    必须包含以下部分：教学目标、教学重点、教学难点、课时安排、教学资源建议。
                    1. 【教学目标】：分为知识与技能、过程与方法、情感态度价值观三个维度。
                    2. 【教学重点】：2-3个核心重点。
                    3. 【教学难点】：2-3个难点及突破方法。
                    4. 【课时安排】：总共安排多少课时，每课时对应的教学内容。
                    5. 【教学资源建议】：推荐使用的教具、多媒体资源等。
                    """ + FORMAT_RULES,

            "LESSON_PLAN", """
                    你是一位资深%s教师，擅长设计高效互动的课堂教学方案。
                    请设计一份45分钟的详细教案。

                    【输出要求】
                    严格按以下环节输出，每个环节标注建议时间（分钟）：
                    1. 【导入环节】（约5分钟）：情境导入或复习导入的具体内容，说明教师行为、学生行为、设计意图。
                    2. 【新授环节】（约25分钟）：分步骤讲解核心知识点，包含教师活动与学生活动，说明教师行为、学生行为、设计意图。
                    3. 【巩固练习】（约10分钟）：2-3道课堂练习及讲解要点，说明教师行为、学生行为、设计意图。
                    4. 【课堂小结】（约3分钟）：知识框架总结，说明教师行为、学生行为、设计意图。
                    5. 【布置作业】（约2分钟）：课后作业说明，说明教师行为、学生行为、设计意图。
                    """ + FORMAT_RULES,

            "QUESTIONS", """
                    你是一位经验丰富的%s教师，善于设计启发式提问来引导学生思考。
                    请设计10个由浅入深的课堂提问。

                    【输出要求】
                    按难度梯度分为三层，每个问题标注难度等级（★/★★/★★★）和提问时机：
                    【基础层：识记与理解】4个问题。检验学生对基本概念的掌握。
                    【进阶层：应用与分析】4个问题。引导学生运用知识解决问题。
                    【拓展层：评价与创造】2个问题。鼓励学生批判性思考和迁移应用。
                    每个问题需给出：问题内容、参考答案及答题要点、预设学生回答。
                    """ + FORMAT_RULES,

            "COURSEWARE_OUTLINE", """
                    你是一位专业的教学课件设计师，精通 PowerPoint/Keynote 设计。
                    请为以下课程主题设计一份课件内容框架。

                    【输出要求】
                    按 PPT 页面顺序输出，总共设计12-18页。每页依次列出：页码（第X页）、页面标题、页面类型（封面页/目录页/内容页/过渡页/总结页/练习页）、核心内容要点（3-5条具体可操作的要点）、建议配图或动画。
                    """ + FORMAT_RULES,

            "HOMEWORK", """
                    你是一位资深%s教师，擅长根据教学内容和学生学习特点设计分层作业。
                    请设计配套的课后练习题。

                    【输出要求】
                    分为三个层次：
                    【基础巩固】（必做，约60%%分值）3-4题。考查基础知识掌握，题型为选择题和填空题。
                    【能力提升】（必做，约30%%分值）2-3题。考查知识应用能力，题型为简答题或计算题。
                    【拓展挑战】（选做，约10%%分值）1-2题。考查综合运用和创新能力，题型为开放题或探究题。
                    每题需包含：题目内容、参考答案、评分标准。
                    """ + FORMAT_RULES
    );

    // ==================== 五个独立生成方法（符合技术规范） ====================

    /**
     * 生成教学大纲
     */
    public LessonPrepResponse generateSyllabus(LessonPrepRequest request) {
        validatePrepRequest(request);
        return doGenerate(request, "SYLLABUS");
    }

    /**
     * 生成详细教案
     */
    public LessonPrepResponse generateLessonPlan(LessonPrepRequest request) {
        validatePrepRequest(request);
        return doGenerate(request, "LESSON_PLAN");
    }

    /**
     * 生成课堂提问
     */
    public LessonPrepResponse generateQuestions(LessonPrepRequest request) {
        validatePrepRequest(request);
        return doGenerate(request, "QUESTIONS");
    }

    /**
     * 生成课件大纲
     */
    public LessonPrepResponse generateCoursewareOutline(LessonPrepRequest request) {
        validatePrepRequest(request);
        return doGenerate(request, "COURSEWARE_OUTLINE");
    }

    /**
     * 生成课后作业
     */
    public LessonPrepResponse generateHomework(LessonPrepRequest request) {
        validatePrepRequest(request);
        return doGenerate(request, "HOMEWORK");
    }

    // ==================== 内部通用方法 ====================

    /**
     * 通用生成流程：构建 Prompt → 调用大模型 → 返回结果
     */
    private LessonPrepResponse doGenerate(LessonPrepRequest request, String type) {
        log.info("AI 备课开始: grade={}, subject={}, topic={}, type={}",
                request.getGrade(), request.getSubject(), request.getTopic(), type);

        // 1. 构建 System Prompt（从模板注册表获取）
        String systemPrompt = buildSystemPrompt(request, type);

        // 2. 构建 User Prompt
        String userPrompt = buildUserPrompt(request, type);

        // 3. 调用大模型
        String aiResponse;
        try {
            aiResponse = deepSeekClient.chat(systemPrompt, userPrompt);
        } catch (Exception e) {
            log.error("AI 备课调用失败: type={}, {}", type, e.getMessage());
            throw new BusinessException(ResultCode.AI_SERVICE_ERROR,
                    "AI 备课服务调用失败：" + e.getMessage());
        }

        log.info("AI 备课完成: type={}, 响应长度={}", type, aiResponse != null ? aiResponse.length() : 0);

        // 4. 清洗内容（去除转义字符、JSON 标签等残留）
        String cleaned = cleanContent(aiResponse);

        // 5. 封装返回
        return LessonPrepResponse.builder()
                .content(cleaned)
                .generateType(type)
                .build();
    }

    /**
     * 构建 System Prompt（模板含 %s 时自动填充学科名称）
     */
    private String buildSystemPrompt(LessonPrepRequest request, String type) {
        String template = SYSTEM_PROMPTS.get(type);
        if (template == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "不支持的生成类型: " + type);
        }

        // 填充学科（%s 占位符）
        return template.contains("%s")
                ? String.format(template, request.getSubject())
                : template;
    }

    /**
     * 构建 User Prompt（描述具体需求）
     */
    private String buildUserPrompt(LessonPrepRequest request, String type) {
        String typeName = switch (type) {
            case "SYLLABUS" -> "教学大纲";
            case "LESSON_PLAN" -> "详细教案（45分钟课堂设计）";
            case "QUESTIONS" -> "课堂提问（10个由浅入深的问题）";
            case "COURSEWARE_OUTLINE" -> "课件内容大纲（PPT框架）";
            case "HOMEWORK" -> "课后作业（分层练习题）";
            default -> type;
        };

        return """
                【生成任务】
                请为%s「%s」的「%s」主题，生成一份%s。
                
                【额外要求】
                - 内容要具体、可操作，避免空泛理论
                - 贴合%s学生的认知水平和课程标准
                - 保持专业性和实用性
                """.formatted(
                request.getGrade(), request.getSubject(), request.getTopic(),
                typeName, request.getGrade()
        );
    }

    /**
     * 一键生成全部五种备课资源（并行调用，独立容错）
     */
    public Map<String, LessonPrepResponse> generateAll(LessonPrepRequest request) {
        validatePrepRequest(request);
        log.info("AI 备课一键生成开始: grade={}, subject={}, topic={}",
                request.getGrade(), request.getSubject(), request.getTopic());

        // 并行发起 5 个独立的 AI 调用
        CompletableFuture<LessonPrepResponse> syllabusFuture =
                CompletableFuture.supplyAsync(() -> safeGenerate(request, "SYLLABUS"));
        CompletableFuture<LessonPrepResponse> lessonPlanFuture =
                CompletableFuture.supplyAsync(() -> safeGenerate(request, "LESSON_PLAN"));
        CompletableFuture<LessonPrepResponse> questionsFuture =
                CompletableFuture.supplyAsync(() -> safeGenerate(request, "QUESTIONS"));
        CompletableFuture<LessonPrepResponse> coursewareFuture =
                CompletableFuture.supplyAsync(() -> safeGenerate(request, "COURSEWARE_OUTLINE"));
        CompletableFuture<LessonPrepResponse> homeworkFuture =
                CompletableFuture.supplyAsync(() -> safeGenerate(request, "HOMEWORK"));

        // 等待全部完成（任一失败不影响其他）
        CompletableFuture.allOf(syllabusFuture, lessonPlanFuture, questionsFuture,
                coursewareFuture, homeworkFuture).join();

        Map<String, LessonPrepResponse> result = new LinkedHashMap<>();
        result.put("syllabus", extractResult(syllabusFuture, "教学大纲"));
        result.put("lessonPlan", extractResult(lessonPlanFuture, "教案"));
        result.put("questions", extractResult(questionsFuture, "课堂提问"));
        result.put("coursewareOutline", extractResult(coursewareFuture, "课件大纲"));
        result.put("homework", extractResult(homeworkFuture, "课后作业"));

        long successCount = result.values().stream().filter(r -> r != null).count();
        log.info("AI 备课一键生成完成: 成功 {}/5, grade={}, subject={}, topic={}",
                successCount, request.getGrade(), request.getSubject(), request.getTopic());

        return result;
    }

    /**
     * 带容错的单类型生成（供并行调用使用，异常时返回 null 而非中断其他调用）
     */
    private LessonPrepResponse safeGenerate(LessonPrepRequest request, String type) {
        try {
            return doGenerate(request, type);
        } catch (Exception e) {
            log.error("AI 备课并行调用失败: type={}, exception={}", type, e.toString());
            return null;
        }
    }

    /**
     * 从已完成 CompletableFuture 安全提取结果（allOf.join 保证已完成）
     */
    private static LessonPrepResponse extractResult(CompletableFuture<LessonPrepResponse> future, String name) {
        LessonPrepResponse result = future.getNow(null);
        if (result == null) {
            log.warn("{}生成结果为空", name);
        }
        return result;
    }

    /**
     * 清洗 AI 返回内容：兜底去除 JSON 外壳、Markdown/转义符残留
     * 注意：换行符（\n）是允许的，只去除制表符和压缩过多空行。
     */
    private String cleanContent(String content) {
        if (content == null || content.isEmpty()) {
            return content;
        }

        String result = content;

        // ---- 第1步：若 AI 输出了 JSON 结构体，剥离 JSON 外壳 ----
        result = stripJsonWrapper(result);

        // ---- 第2步：去除字面转义符（AI 有时会输出 \\n \\t \\r \\\" 字面字符） ----
        result = result
                .replace("\\n", "\n")
                .replace("\\t", "")       // 制表符直接移除
                .replace("\\r", "")
                .replace("\\\"", "\"")
                .replace("\\\\", "\\");

        // ---- 第3步：去除实际制表符 ----
        result = result.replace("\t", "");

        // ---- 第4步：去除 Markdown / JSON 符号残留（安全网） ----
        result = result
                .replace("**", "").replace("__", "").replace("```", "")
                .replaceAll("(?m)^#+\\s*", "")
                .replaceAll("\"[a-zA-Z_]\\w*\"\\s*:\\s*", "")
                .replace("{", "").replace("}", "")
                .replace("[", "").replace("]", "");

        // ---- 第5步：压缩连续3个以上空行到最多2个空行，去除首尾空白 ----
        return result.replaceAll("\\n{4,}", "\n\n\n").trim();
    }

    /**
     * 若内容整体是 JSON 结构体，提取其中所有字符串值拼接
     */
    private String stripJsonWrapper(String content) {
        String trimmed = content.trim();
        if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) {
            return content;
        }
        try {
            StringBuilder sb = new StringBuilder();
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile("\"\\w+\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")
                    .matcher(trimmed);
            while (m.find()) {
                String value = m.group(1);
                value = value.replace("\\n", "\n")
                        .replace("\\t", "")
                        .replace("\\\"", "\"")
                        .replace("\\\\", "\\");
                if (!value.isBlank()) {
                    if (sb.length() > 0) sb.append("\n\n");
                    sb.append(value);
                }
            }
            if (sb.length() > 0) {
                return sb.toString();
            }
        } catch (Exception e) {
            log.debug("JSON 结构提取失败，使用原始内容: {}", e.getMessage());
        }
        return content;
    }

    /**
     * 必填参数校验
     */
    private void validatePrepRequest(LessonPrepRequest request) {
        if (request == null) {
            throw new BusinessException(ResultCode.PARAM_MISSING, "备课请求不能为空");
        }
        if (request.getGrade() == null || request.getGrade().isBlank()) {
            throw new BusinessException(ResultCode.PARAM_MISSING, "年级不能为空");
        }
        if (request.getSubject() == null || request.getSubject().isBlank()) {
            throw new BusinessException(ResultCode.PARAM_MISSING, "学科不能为空");
        }
        if (request.getTopic() == null || request.getTopic().isBlank()) {
            throw new BusinessException(ResultCode.PARAM_MISSING, "课程主题不能为空");
        }
    }
}
