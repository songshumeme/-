package com.zuming.lujiashun.ai.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.zuming.lujiashun.ai.client.DeepSeekClient;
import com.zuming.lujiashun.ai.entity.AiMarkingRecord;
import com.zuming.lujiashun.ai.repository.AiMarkingRecordRepository;
import com.zuming.lujiashun.common.dto.EvaluationGenerateRequest;
import com.zuming.lujiashun.common.dto.SubjectiveMarkRequest;
import com.zuming.lujiashun.common.dto.SubjectiveMarkResponse;
import com.zuming.lujiashun.common.exception.BusinessException;
import com.zuming.lujiashun.common.result.ResultCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * AI 批改服务 - 封装与大模型的交互
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiMarkingService {

    private final DeepSeekClient deepSeekClient;
    private final AiMarkingRecordRepository markingRecordRepository;

    /**
     * 主观题 AI 批改
     */
    public SubjectiveMarkResponse correctSubjectiveQuestion(SubjectiveMarkRequest request) {
        log.info("AI 批改开始: homeworkId={}, answerRecordId={}, subject={}",
                request.getHomeworkId(), request.getAnswerRecordId(), request.getSubject());

        // 1. 构建 Prompt
        String systemPrompt = buildSystemPrompt(request);
        String userPrompt = buildUserPrompt(request);

        // 2. 调用大模型
        String aiRawResponse = deepSeekClient.chat(systemPrompt, userPrompt);
        log.info("AI 原始响应: {}", aiRawResponse);

        // 3. 解析 JSON 响应
        SubjectiveMarkResponse response = parseAiResponse(aiRawResponse, request.getMaxScore());
        response.setRawResponse(aiRawResponse);

        // 4. 持久化批改记录
        AiMarkingRecord record = AiMarkingRecord.builder()
                .answerRecordId(request.getAnswerRecordId())
                .homeworkId(request.getHomeworkId())
                .studentId(request.getStudentId())
                .questionContent(request.getQuestionContent())
                .studentAnswer(request.getStudentAnswer())
                .referenceAnswer(request.getReferenceAnswer())
                .maxScore(request.getMaxScore())
                .aiScore(response.getScore())
                .aiComment(response.getComment())
                .errorAnalysis(response.getErrorAnalysis())
                .aiRawResponse(aiRawResponse)
                .build();
        record = markingRecordRepository.save(record);
        response.setMarkingRecordId(record.getId());

        log.info("AI 批改完成: recordId={}, score={}/{}", record.getId(), response.getScore(), request.getMaxScore());
        return response;
    }

    /**
     * AI 生成作业综合评价
     */
    public String generateEvaluation(EvaluationGenerateRequest request) {
        log.info("AI 生成评价: homeworkId={}, studentId={}, 题目数={}",
                request.getHomeworkId(), request.getStudentId(),
                request.getAnswers() != null ? request.getAnswers().size() : 0);

        String systemPrompt = """
            你是一位经验丰富的%s教师，现在需要你对学生完成的一份作业进行综合评价。

            【评价要求】
            1. 根据每道题的作答情况，从整体上评价学生的表现。
            2. 评语应客观公正，既要肯定优点，也要指出可以改进的地方。
            3. 语气要鼓励性、建设性，让学生感到被关注和激励。
            4. 评语长度控制在100-300字之间。
            5. 纯文本输出，不要使用任何格式标记。
            """.formatted(request.getSubject() != null ? request.getSubject() : "学科");

        StringBuilder userPrompt = new StringBuilder();
        userPrompt.append("作业标题：").append(request.getHomeworkTitle() != null ? request.getHomeworkTitle() : "未命名作业").append("\n\n");
        userPrompt.append("以下是该学生的作答情况：\n\n");

        if (request.getAnswers() != null) {
            int index = 1;
            for (EvaluationGenerateRequest.AnswerItem item : request.getAnswers()) {
                userPrompt.append("第").append(index++).append("题：").append(item.getQuestionContent()).append("\n");
                if (item.getStudentAnswer() != null && !item.getStudentAnswer().isBlank()) {
                    userPrompt.append("学生答案：").append(item.getStudentAnswer()).append("\n");
                    if (item.getAiScore() != null) {
                        userPrompt.append("得分：").append(item.getAiScore()).append("/").append(item.getMaxScore()).append("\n");
                    }
                } else {
                    userPrompt.append("学生答案：（未作答）\n");
                }
                userPrompt.append("\n");
            }
        }

        userPrompt.append("请根据以上信息，为该学生生成一份综合评价。");

        try {
            String aiResponse = deepSeekClient.chat(systemPrompt, userPrompt.toString());
            log.info("AI 评价生成完成, 长度={}", aiResponse != null ? aiResponse.length() : 0);
            return aiResponse != null ? aiResponse.trim() : "AI 评价生成失败，请重试";
        } catch (Exception e) {
            log.error("AI 生成评价失败: {}", e.getMessage(), e);
            throw new BusinessException(ResultCode.AI_SERVICE_ERROR, "AI 评价生成失败：" + e.getMessage());
        }
    }

    /**
     * 构建系统提示词（评分标准）
     */
    private String buildSystemPrompt(SubjectiveMarkRequest request) {
        return """
                你是一位经验丰富的%s教师，现在需要你批改学生的主观题答案。

                【评分要求】
                1. 请根据参考答案（如有）和学生答案的语义、逻辑、完整性进行综合评分。
                2. 客观公正，既要指出优点，也要指出不足之处。
                3. 分数范围为 0 ~ %d 分。
                4. 如果学生答案完全正确，给予满分；如果部分正确，按点给分；如果完全错误或留空，给0分。

                【输出格式】
                必须严格返回以下 JSON 格式，不要包含其他任何内容：
                {
                    "score": <整数分数>,
                    "comment": "<评语，包含优点和不足>",
                    "error_analysis": "<错误分析，指出具体问题，若无错误可写"无">"
                }
                """.formatted(request.getSubject(), request.getMaxScore());
    }

    /**
     * 构建用户提示词（题目 + 答案）
     */
    private String buildUserPrompt(SubjectiveMarkRequest request) {
        StringBuilder sb = new StringBuilder();
        sb.append("【题目】\n").append(request.getQuestionContent()).append("\n\n");

        if (request.getReferenceAnswer() != null && !request.getReferenceAnswer().isBlank()) {
            sb.append("【参考答案】\n").append(request.getReferenceAnswer()).append("\n\n");
        }

        sb.append("【学生答案】\n").append(request.getStudentAnswer()).append("\n\n");
        sb.append("请根据以上信息进行批改评分。");
        return sb.toString();
    }

    /**
     * 解析 AI 返回的 JSON
     */
    private SubjectiveMarkResponse parseAiResponse(String aiResponse, int maxScore) {
        try {
            // 清洗可能的 markdown 代码块标记
            String json = aiResponse.trim();
            if (json.startsWith("```json")) {
                json = json.substring(7);
            }
            if (json.startsWith("```")) {
                json = json.substring(3);
            }
            if (json.endsWith("```")) {
                json = json.substring(0, json.length() - 3);
            }
            json = json.trim();

            JSONObject obj = JSON.parseObject(json);
            Integer score = obj.getInteger("score");
            String comment = obj.getString("comment");
            String errorAnalysis = obj.getString("error_analysis");

            // 分数合法性校验
            if (score == null || score < 0) score = 0;
            if (score > maxScore) score = maxScore;

            return SubjectiveMarkResponse.builder()
                    .score(score)
                    .comment(comment != null ? comment : "AI 评语生成失败")
                    .errorAnalysis(errorAnalysis != null ? errorAnalysis : "")
                    .build();
        } catch (Exception e) {
            log.error("解析 AI 响应失败: {}", aiResponse, e);
            throw new BusinessException(ResultCode.AI_SERVICE_ERROR, "AI 返回数据解析失败，请重试");
        }
    }
}
