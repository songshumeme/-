package com.zuming.lujiashun.teacher.service;

import com.zuming.lujiashun.common.dto.SubjectiveMarkRequest;
import com.zuming.lujiashun.common.dto.SubjectiveMarkResponse;
import com.zuming.lujiashun.common.exception.BusinessException;
import com.zuming.lujiashun.common.result.Result;
import com.zuming.lujiashun.common.result.ResultCode;
import com.zuming.lujiashun.teacher.dto.*;
import com.zuming.lujiashun.common.dto.EvaluationGenerateRequest;
import com.zuming.lujiashun.teacher.entity.AnswerRecord;
import com.zuming.lujiashun.teacher.entity.Homework;
import com.zuming.lujiashun.teacher.entity.HomeworkEvaluation;
import com.zuming.lujiashun.teacher.entity.ManualMarkingRecord;
import com.zuming.lujiashun.teacher.feign.AiServiceClient;
import com.zuming.lujiashun.teacher.feign.AuthServiceClient;
import com.zuming.lujiashun.teacher.repository.AnswerRecordRepository;
import com.zuming.lujiashun.teacher.repository.HomeworkEvaluationRepository;
import com.zuming.lujiashun.teacher.repository.HomeworkRepository;
import com.zuming.lujiashun.teacher.repository.ManualMarkingRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 作业服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HomeworkService {

    private final HomeworkRepository homeworkRepository;
    private final AnswerRecordRepository answerRecordRepository;
    private final ManualMarkingRecordRepository manualMarkingRecordRepository;
    private final HomeworkEvaluationRepository homeworkEvaluationRepository;
    private final AiServiceClient aiServiceClient;
    private final AuthServiceClient authServiceClient;

    // ==================== 作业管理 ====================

    /**
     * 获取所有已发布作业列表
     */
    public List<HomeworkResponse> listHomework() {
        List<Homework> homeworks = homeworkRepository.findByStatusOrderByCreateTimeDesc("PUBLISHED");
        refreshStaleTeacherNames(homeworks);
        return homeworks.stream()
                .map(h -> {
                    List<AnswerRecord> records = answerRecordRepository.findByHomeworkId(h.getId());
                    return toHomeworkResponse(h, records);
                })
                .collect(Collectors.toList());
    }

    /**
     * 学生端获取已发布作业列表（含教师名称 + 该学生的提交状态）
     * 状态：NOT_SUBMITTED-未交, SUBMITTED-已交, REVIEWING-审批中
     */
    public List<HomeworkResponse> listHomeworkForStudent(Long studentId) {
        List<Homework> homeworks = homeworkRepository.findByStatusOrderByCreateTimeDesc("PUBLISHED");
        refreshStaleTeacherNames(homeworks);
        return homeworks.stream()
                .map(h -> {
                    List<AnswerRecord> records = answerRecordRepository.findByHomeworkId(h.getId());
                    HomeworkResponse resp = toHomeworkResponse(h, records);
                    // 判断该学生的提交状态
                    resp.setSubmissionStatus(resolveSubmissionStatus(h.getId(), studentId));
                    return resp;
                })
                .collect(Collectors.toList());
    }

    /**
     * 根据作业ID和学生ID解析提交状态
     * NOT_SUBMITTED-未交, SUBMITTED-已交, REVIEWING-审批中, GRADED-已完成
     */
    private String resolveSubmissionStatus(Long homeworkId, Long studentId) {
        List<AnswerRecord> studentRecords = answerRecordRepository.findByHomeworkIdAndStudentId(homeworkId, studentId);
        if (studentRecords.isEmpty()) {
            return "NOT_SUBMITTED"; // 未交
        }
        // 检查是否全部题目都已批改（AI 或人工）
        boolean allMarked = studentRecords.stream()
                .allMatch(r -> Boolean.TRUE.equals(r.getIsAiMarked())
                        || Boolean.TRUE.equals(r.getIsManualMarked()));
        // 检查是否有至少一题被批改
        boolean hasMarked = studentRecords.stream()
                .anyMatch(r -> Boolean.TRUE.equals(r.getIsAiMarked())
                        || Boolean.TRUE.equals(r.getIsManualMarked()));
        if (allMarked) {
            return "GRADED"; // 已完成（全部题目已批改）
        }
        if (hasMarked) {
            return "REVIEWING"; // 审批中（部分题目已批改）
        }
        return "SUBMITTED"; // 已交（等待教师批改）
    }

    /**
     * 创建作业（教师布置）
     */
    public HomeworkResponse createHomework(HomeworkCreateRequest request) {
        int totalScore = request.getQuestions().stream()
                .mapToInt(HomeworkCreateRequest.QuestionItem::getMaxScore)
                .sum();

        // 获取教师名称
        String teacherName = "教师" + request.getTeacherId();
        try {
            var tr = authServiceClient.getTeacherInfo(request.getTeacherId());
            if (tr.getCode() == 200 && tr.getData() != null) {
                Object nameObj = tr.getData().getOrDefault("username", null);
                if (nameObj != null && !String.valueOf(nameObj).isBlank() && !"null".equals(String.valueOf(nameObj))) {
                    teacherName = String.valueOf(nameObj);
                }
            }
        } catch (Exception e) {
            log.warn("获取教师名称失败: teacherId={}, error={}", request.getTeacherId(), e.getMessage());
        }

        Homework homework = Homework.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .subject(request.getSubject())
                .teacherId(request.getTeacherId())
                .teacherName(teacherName)
                .grade(request.getGrade())
                .deadline(request.getDeadline())
                .totalScore(totalScore)
                .status("PUBLISHED")
                .build();
        homework = homeworkRepository.save(homework);

        // 为每道题创建答题记录模板（学生后续填写答案）
        List<AnswerRecord> records = new ArrayList<>();
        for (HomeworkCreateRequest.QuestionItem q : request.getQuestions()) {
            AnswerRecord record = AnswerRecord.builder()
                    .homeworkId(homework.getId())
                    .studentId(0L)  // 占位，提交时更新
                    .questionContent(q.getQuestionContent())
                    .referenceAnswer(q.getReferenceAnswer())
                    .questionType(q.getQuestionType())
                    .maxScore(q.getMaxScore())
                    .build();
            records.add(record);
        }
        answerRecordRepository.saveAll(records);

        log.info("作业创建成功: id={}, title={}, 题目数={}", homework.getId(), homework.getTitle(), records.size());

        return toHomeworkResponse(homework, records);
    }

    /**
     * 修改已发布的作业（元信息 + 题目列表）
     */
    @Transactional
    public HomeworkResponse updateHomework(Long homeworkId, UpdateHomeworkRequest request) {
        Homework homework = homeworkRepository.findById(homeworkId)
                .orElseThrow(() -> new BusinessException(ResultCode.NOT_FOUND, "作业不存在"));

        // 更新元信息（仅更新传入的非空字段）
        if (request.getTitle() != null && !request.getTitle().isBlank()) {
            homework.setTitle(request.getTitle());
        }
        if (request.getDescription() != null) {
            homework.setDescription(request.getDescription());
        }
        if (request.getSubject() != null && !request.getSubject().isBlank()) {
            homework.setSubject(request.getSubject());
        }
        if (request.getGrade() != null && !request.getGrade().isBlank()) {
            homework.setGrade(request.getGrade());
        }
        if (request.getDeadline() != null) {
            homework.setDeadline(request.getDeadline());
        }

        // 如果传入了题目列表，则更新题目：删除旧模板记录，创建新模板记录
        if (request.getQuestions() != null) {
            int newTotalScore = request.getQuestions().stream()
                    .mapToInt(q -> q.getMaxScore() != null ? q.getMaxScore() : 0)
                    .sum();
            homework.setTotalScore(newTotalScore);

            // 删除旧的模板答题记录（studentId=0），保留学生已提交的记录
            List<AnswerRecord> oldTemplates = answerRecordRepository
                    .findByHomeworkIdAndStudentId(homeworkId, 0L);
            if (!oldTemplates.isEmpty()) {
                answerRecordRepository.deleteAll(oldTemplates);
            }

            // 创建新的模板答题记录
            List<AnswerRecord> newRecords = new ArrayList<>();
            for (UpdateHomeworkRequest.QuestionItem q : request.getQuestions()) {
                AnswerRecord record = AnswerRecord.builder()
                        .homeworkId(homework.getId())
                        .studentId(0L)
                        .questionContent(q.getQuestionContent())
                        .referenceAnswer(q.getReferenceAnswer())
                        .questionType(q.getQuestionType())
                        .maxScore(q.getMaxScore())
                        .build();
                newRecords.add(record);
            }
            answerRecordRepository.saveAll(newRecords);
        }

        homeworkRepository.save(homework);
        log.info("作业修改成功: id={}, title={}", homework.getId(), homework.getTitle());

        // 返回更新后的详情（仅返回模板记录）
        List<AnswerRecord> templateRecords = answerRecordRepository
                .findByHomeworkIdAndStudentId(homeworkId, 0L);
        if (templateRecords.isEmpty()) {
            templateRecords = answerRecordRepository.findByHomeworkId(homeworkId);
        }
        return toHomeworkResponse(homework, templateRecords);
    }

    /**
     * 查询作业详情
     */
    public HomeworkResponse getHomeworkDetail(Long homeworkId) {
        Homework homework = homeworkRepository.findById(homeworkId)
                .orElseThrow(() -> new BusinessException(ResultCode.NOT_FOUND, "作业不存在"));
        refreshStaleTeacherName(homework);
        List<AnswerRecord> records = answerRecordRepository.findByHomeworkId(homeworkId);
        return toHomeworkResponse(homework, records);
    }

    /**
     * 学生查看作业详情（仅显示该学生的答题记录 + 教师评价）
     */
    public HomeworkResponse getHomeworkDetailForStudent(Long homeworkId, Long studentId) {
        Homework homework = homeworkRepository.findById(homeworkId)
                .orElseThrow(() -> new BusinessException(ResultCode.NOT_FOUND, "作业不存在"));
        refreshStaleTeacherName(homework);
        List<AnswerRecord> records = answerRecordRepository.findByHomeworkIdAndStudentId(homeworkId, studentId);
        HomeworkResponse resp = toHomeworkResponse(homework, records);

        // 附带教师综合评价
        Map<String, Object> eval = getEvaluation(homeworkId, studentId);
        if (eval != null && eval.get("evaluation") != null) {
            resp.setEvaluation(String.valueOf(eval.get("evaluation")));
        }
        return resp;
    }

    // ==================== 答题与批改 ====================

    /**
     * 学生提交答案（客观题自动批改，主观题留待 AI）
     * 每次提交创建新的答题记录，不覆盖模板记录或其他学生的答案
     */
    public List<AnswerRecord> submitAnswers(AnswerSubmitRequest request) {
        List<AnswerRecord> created = new ArrayList<>();

        for (AnswerSubmitRequest.AnswerItem item : request.getAnswers()) {
            // 查找模板记录以获取题目信息
            AnswerRecord template = answerRecordRepository.findById(item.getAnswerRecordId())
                    .orElseThrow(() -> new BusinessException(ResultCode.NOT_FOUND,
                            "答题记录不存在: " + item.getAnswerRecordId()));

            // 每次提交创建新的答题记录（避免多学生答案互相覆盖）
            AnswerRecord record = AnswerRecord.builder()
                    .homeworkId(request.getHomeworkId())
                    .studentId(request.getStudentId())
                    .questionContent(template.getQuestionContent())
                    .referenceAnswer(template.getReferenceAnswer())
                    .questionType(template.getQuestionType())
                    .maxScore(template.getMaxScore())
                    .studentAnswer(item.getStudentAnswer())
                    .build();

            // 客观题 / 填空题 / 选择题：自动判分
            String type = record.getQuestionType();
            if ("OBJECTIVE".equals(type) || "FILL_BLANK".equals(type) || "CHOICE".equals(type)) {
                autoMarkObjective(record);
            }

            created.add(answerRecordRepository.save(record));
        }

        log.info("学生提交答案: homeworkId={}, studentId={}, 题目数={}",
                request.getHomeworkId(), request.getStudentId(), created.size());
        return created;
    }

    /**
     * 主观题 AI 批改
     */
    public SubjectiveMarkResponse aiMarkSubjective(Long answerRecordId) {
        AnswerRecord record = answerRecordRepository.findById(answerRecordId)
                .orElseThrow(() -> new BusinessException(ResultCode.NOT_FOUND, "答题记录不存在"));

        if (!"SUBJECTIVE".equals(record.getQuestionType())) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "非主观题，无需 AI 批改");
        }

        Homework homework = homeworkRepository.findById(record.getHomeworkId())
                .orElseThrow(() -> new BusinessException(ResultCode.NOT_FOUND, "作业不存在"));

        // 远程调用 AI 服务
        SubjectiveMarkRequest aiRequest = SubjectiveMarkRequest.builder()
                .homeworkId(record.getHomeworkId())
                .answerRecordId(record.getId())
                .studentId(record.getStudentId())
                .questionContent(record.getQuestionContent())
                .referenceAnswer(record.getReferenceAnswer())
                .studentAnswer(record.getStudentAnswer())
                .maxScore(record.getMaxScore())
                .subject(homework.getSubject())
                .build();

        Result<SubjectiveMarkResponse> result = aiServiceClient.markSubjective(aiRequest);
        if (result.getCode() != 200 || result.getData() == null) {
            throw new BusinessException(ResultCode.RPC_ERROR, "AI 批改服务调用失败: " + result.getMessage());
        }

        SubjectiveMarkResponse response = result.getData();

        // 更新答题记录
        record.setAiScore(response.getScore());
        record.setAiComment(response.getComment());
        record.setErrorAnalysis(response.getErrorAnalysis());
        record.setIsAiMarked(true);
        record.setFinalScore(response.getScore());  // AI评分作为初始最终得分
        answerRecordRepository.save(record);

        log.info("AI 批改完成: answerRecordId={}, score={}/{}",
                answerRecordId, response.getScore(), record.getMaxScore());
        return response;
    }

    /**
     * 批量 AI 批改主观题
     */
    public int batchAiMark(Long homeworkId) {
        List<AnswerRecord> unmarkedRecords = answerRecordRepository
                .findByHomeworkIdAndIsAiMarked(homeworkId, false);

        int count = 0;
        for (AnswerRecord record : unmarkedRecords) {
            if ("SUBJECTIVE".equals(record.getQuestionType())
                    && record.getStudentAnswer() != null
                    && !record.getStudentAnswer().isBlank()) {
                try {
                    aiMarkSubjective(record.getId());
                    count++;
                } catch (Exception e) {
                    log.error("AI 批改失败: answerRecordId={}, {}", record.getId(), e.getMessage());
                }
            }
        }
        log.info("批量 AI 批改完成: homeworkId={}, 成功={}/{}", homeworkId, count, unmarkedRecords.size());
        return count;
    }

    /**
     * 教师人工复核批改
     */
    public ManualMarkingRecord manualMark(ManualMarkRequest request) {
        AnswerRecord record = answerRecordRepository.findById(request.getAnswerRecordId())
                .orElseThrow(() -> new BusinessException(ResultCode.NOT_FOUND, "答题记录不存在"));

        // 保存人工批改记录
        ManualMarkingRecord manualRecord = ManualMarkingRecord.builder()
                .answerRecordId(request.getAnswerRecordId())
                .teacherId(request.getTeacherId())
                .aiScore(record.getAiScore())
                .aiComment(record.getAiComment())
                .manualScore(request.getManualScore())
                .manualComment(request.getManualComment())
                .status("REVIEWED")
                .build();

        // 如果已有复核记录则更新
        ManualMarkingRecord existing = manualMarkingRecordRepository
                .findByAnswerRecordId(request.getAnswerRecordId()).orElse(null);
        if (existing != null) {
            manualRecord.setId(existing.getId());
            manualRecord.setCreateTime(existing.getCreateTime());
        }

        manualRecord = manualMarkingRecordRepository.save(manualRecord);

        // 更新答题记录的最终得分 + 教师逐题评语（回写，方便学生端直接读取）
        record.setFinalScore(request.getManualScore());
        record.setIsManualMarked(true);
        record.setManualComment(request.getManualComment());
        answerRecordRepository.save(record);

        log.info("教师人工复核完成: answerRecordId={}, aiScore={}, manualScore={}",
                request.getAnswerRecordId(), record.getAiScore(), request.getManualScore());
        return manualRecord;
    }

    /**
     * 删除作业（含关联的答题记录和人工批改记录）
     */
    @Transactional
    public void deleteHomework(Long homeworkId) {
        Homework homework = homeworkRepository.findById(homeworkId)
                .orElseThrow(() -> new BusinessException(ResultCode.NOT_FOUND, "作业不存在"));

        List<AnswerRecord> records = answerRecordRepository.findByHomeworkId(homeworkId);
        if (!records.isEmpty()) {
            List<Long> recordIds = records.stream()
                    .map(AnswerRecord::getId)
                    .collect(Collectors.toList());
            manualMarkingRecordRepository.deleteByAnswerRecordIdIn(recordIds);
            answerRecordRepository.deleteByHomeworkId(homeworkId);
        }
        homeworkRepository.delete(homework);
        log.info("作业已删除: id={}, title={}", homeworkId, homework.getTitle());
    }

    // ==================== 新增：教师专用查询 ====================

    /**
     * 获取指定教师布置的所有作业
     */
    public List<HomeworkResponse> listByTeacher(Long teacherId) {
        List<Homework> homeworks = homeworkRepository.findByTeacherIdOrderByCreateTimeDesc(teacherId);
        refreshStaleTeacherNames(homeworks);
        return homeworks.stream()
                .map(h -> {
                    List<AnswerRecord> records = answerRecordRepository.findByHomeworkId(h.getId());
                    return toHomeworkResponse(h, records);
                })
                .collect(Collectors.toList());
    }

    /**
     * 获取教师所有作业的学生提交（按班级和年级分组）
     */
    public List<Map<String, Object>> getSubmissionsByTeacher(Long teacherId) {
        List<Homework> homeworks = homeworkRepository.findByTeacherIdOrderByCreateTimeDesc(teacherId);
        List<Map<String, Object>> result = new ArrayList<>();

        for (Homework hw : homeworks) {
            List<AnswerRecord> records = answerRecordRepository.findByHomeworkIdAndStudentIdNot(hw.getId(), 0L);
            if (records.isEmpty()) continue;

            // 按学生ID分组
            Map<Long, List<AnswerRecord>> studentGroups = records.stream()
                    .collect(Collectors.groupingBy(AnswerRecord::getStudentId));

            // 批量获取学生信息（使用逗号分隔的 ID 字符串，避免 Feign List 序列化问题）
            List<Long> studentIds = new ArrayList<>(studentGroups.keySet());
            Map<Long, Map<String, Object>> studentInfoMap = new HashMap<>();
            try {
                String idsStr = studentIds.stream()
                        .map(String::valueOf)
                        .collect(Collectors.joining(","));
                log.debug("批量查询学生信息: ids={}", idsStr);
                var authRes = authServiceClient.getStudentInfoBatch(idsStr);
                if (authRes.getCode() == 200 && authRes.getData() != null) {
                    for (Map<String, Object> info : authRes.getData()) {
                        Long sid = ((Number) info.get("id")).longValue();
                        studentInfoMap.put(sid, info);
                    }
                    log.debug("批量查询学生信息成功: 查询{}个, 返回{}个", studentIds.size(), studentInfoMap.size());
                } else {
                    log.warn("批量查询学生信息返回异常: code={}, message={}", authRes.getCode(), authRes.getMessage());
                }
            } catch (Exception e) {
                log.warn("批量获取学生信息失败: teacherId={}, studentIds={}, error={}", teacherId, studentIds, e.getMessage(), e);
            }

            for (Map.Entry<Long, List<AnswerRecord>> entry : studentGroups.entrySet()) {
                Long sid = entry.getKey();
                List<AnswerRecord> sRecords = entry.getValue();
                Map<String, Object> info = studentInfoMap.getOrDefault(sid, new HashMap<>());

                // 学生姓名直接使用 username
                String studentName = String.valueOf(info.getOrDefault("username", String.valueOf(sid)));
                String username = studentName;

                // 班级名称：优先 className，兼容 class_name 和 className
                String className = String.valueOf(info.getOrDefault("className", ""));
                if (className == null || className.isBlank() || "null".equals(className)) {
                    className = String.valueOf(info.getOrDefault("class_name", ""));
                }

                Map<String, Object> item = new HashMap<>();
                item.put("homeworkId", hw.getId());
                item.put("homeworkTitle", hw.getTitle());
                item.put("subject", hw.getSubject());
                item.put("grade", hw.getGrade());
                item.put("studentId", sid);
                item.put("studentName", studentName);
                item.put("studentUsername", username);
                item.put("studentClassName", className);
                item.put("studentGrade", info.getOrDefault("grade", hw.getGrade()).toString());
                item.put("records", sRecords.stream().map(this::toAnswerRecordItem).collect(Collectors.toList()));

                result.add(item);
            }
        }

        // 按班级排序
        result.sort((a, b) -> {
            String ca = String.valueOf(a.getOrDefault("studentClassName", ""));
            String cb = String.valueOf(b.getOrDefault("studentClassName", ""));
            return ca.compareTo(cb);
        });

        return result;
    }

    /**
     * 获取教师所有作业中未AI批改的主观题
     */
    public List<Map<String, Object>> getUnmarkedForTeacher(Long teacherId) {
        List<Homework> homeworks = homeworkRepository.findByTeacherIdOrderByCreateTimeDesc(teacherId);
        List<Map<String, Object>> result = new ArrayList<>();

        for (Homework hw : homeworks) {
            List<AnswerRecord> records = answerRecordRepository.findByHomeworkIdAndIsAiMarkedAndQuestionType(hw.getId(), false, "SUBJECTIVE");
            for (AnswerRecord r : records) {
                if (r.getStudentId() == 0 || r.getStudentAnswer() == null || r.getStudentAnswer().isBlank()) {
                    continue;
                }
                Map<String, Object> item = new HashMap<>();
                item.put("id", r.getId());
                item.put("homeworkId", hw.getId());
                item.put("homeworkTitle", hw.getTitle());
                item.put("subject", hw.getSubject());
                item.put("grade", hw.getGrade());
                item.put("studentId", r.getStudentId());
                item.put("questionContent", r.getQuestionContent());
                item.put("studentAnswer", r.getStudentAnswer());
                item.put("referenceAnswer", r.getReferenceAnswer());
                item.put("maxScore", r.getMaxScore());
                result.add(item);
            }
        }

        // 批量获取学生信息（使用逗号分隔的 ID 字符串）
        if (!result.isEmpty()) {
            List<Long> studentIds = result.stream()
                    .map(m -> ((Number) m.get("studentId")).longValue())
                    .distinct()
                    .collect(Collectors.toList());
            Map<Long, String> usernameMap = new HashMap<>();
            Map<Long, String> nameMap = new HashMap<>();
            Map<Long, String> classMap = new HashMap<>();
            Map<Long, String> gradeMap = new HashMap<>();
            try {
                String idsStr = studentIds.stream()
                        .map(String::valueOf)
                        .collect(Collectors.joining(","));
                log.debug("未批改列表批量查询学生信息: ids={}", idsStr);
                var authRes = authServiceClient.getStudentInfoBatch(idsStr);
                if (authRes.getCode() == 200 && authRes.getData() != null) {
                    for (Map<String, Object> info : authRes.getData()) {
                        Long sid = ((Number) info.get("id")).longValue();
                        usernameMap.put(sid, String.valueOf(info.getOrDefault("username", "")));
                        nameMap.put(sid, String.valueOf(info.getOrDefault("name", "")));
                        classMap.put(sid, String.valueOf(info.getOrDefault("className", "")));
                        gradeMap.put(sid, String.valueOf(info.getOrDefault("grade", "")));
                    }
                }
            } catch (Exception e) {
                log.warn("批量获取学生信息失败(未批改列表): teacherId={}, studentIds={}, error={}", teacherId, studentIds, e.getMessage(), e);
            }
            for (Map<String, Object> item : result) {
                Long sid = ((Number) item.get("studentId")).longValue();
                // 学生姓名：优先真实姓名 → 用户名
                String name = nameMap.getOrDefault(sid, "");
                if (name.isBlank()) name = usernameMap.getOrDefault(sid, "");
                if (name.isBlank()) name = "学生" + sid;
                item.put("studentName", name);
                item.put("studentUsername", usernameMap.getOrDefault(sid, String.valueOf(sid)));
                item.put("studentClassName", classMap.getOrDefault(sid, "未知班级"));
                item.put("studentGrade", gradeMap.getOrDefault(sid, String.valueOf(item.get("grade"))));
            }
        }

        return result;
    }

    /**
     * 对选中的答题记录进行AI批改
     */
    public int aiMarkSelected(List<Long> answerRecordIds) {
        int count = 0;
        for (Long id : answerRecordIds) {
            try {
                aiMarkSubjective(id);
                count++;
            } catch (Exception e) {
                log.error("AI批改失败 answerRecordId={}: {}", id, e.getMessage());
            }
        }
        return count;
    }

    // ==================== 作业评价 ====================

    /**
     * AI 生成作业综合评价（不保存，仅返回文本供教师编辑）
     */
    public String generateEvaluation(Long homeworkId, Long studentId) {
        Homework homework = homeworkRepository.findById(homeworkId)
                .orElseThrow(() -> new BusinessException(ResultCode.NOT_FOUND, "作业不存在"));

        List<AnswerRecord> records = answerRecordRepository.findByHomeworkIdAndStudentId(homeworkId, studentId);
        if (records.isEmpty()) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR, "该学生尚未提交此作业");
        }

        // 构建请求
        List<EvaluationGenerateRequest.AnswerItem> answerItems = records.stream()
                .map(r -> EvaluationGenerateRequest.AnswerItem.builder()
                        .questionContent(r.getQuestionContent())
                        .referenceAnswer(r.getReferenceAnswer())
                        .studentAnswer(r.getStudentAnswer())
                        .maxScore(r.getMaxScore())
                        .aiScore(r.getAiScore())
                        .build())
                .collect(Collectors.toList());

        EvaluationGenerateRequest evalRequest = EvaluationGenerateRequest.builder()
                .homeworkId(homeworkId)
                .homeworkTitle(homework.getTitle())
                .subject(homework.getSubject())
                .studentId(studentId)
                .answers(answerItems)
                .build();

        Result<Map<String, String>> result = aiServiceClient.generateEvaluation(evalRequest);
        if (result.getCode() != 200 || result.getData() == null) {
            throw new BusinessException(ResultCode.RPC_ERROR, "AI 评价生成失败: " + result.getMessage());
        }

        String evaluation = result.getData().get("evaluation");
        log.info("AI 评价生成成功: homeworkId={}, studentId={}", homeworkId, studentId);
        return evaluation;
    }

    /**
     * 保存作业评价（教师可编辑后再保存）
     */
    public HomeworkEvaluation saveEvaluation(EvaluationSaveRequest request) {
        Homework homework = homeworkRepository.findById(request.getHomeworkId())
                .orElseThrow(() -> new BusinessException(ResultCode.NOT_FOUND, "作业不存在"));

        HomeworkEvaluation evaluation = homeworkEvaluationRepository
                .findByHomeworkIdAndStudentId(request.getHomeworkId(), request.getStudentId())
                .orElse(HomeworkEvaluation.builder()
                        .homeworkId(request.getHomeworkId())
                        .studentId(request.getStudentId())
                        .teacherId(request.getTeacherId())
                        .build());

        evaluation.setEvaluation(request.getEvaluation());
        evaluation.setTeacherId(request.getTeacherId()); // 更新为最新编辑教师

        evaluation = homeworkEvaluationRepository.save(evaluation);
        log.info("作业评价保存成功: homeworkId={}, studentId={}",
                request.getHomeworkId(), request.getStudentId());
        return evaluation;
    }

    /**
     * 查询作业评价
     */
    public Map<String, Object> getEvaluation(Long homeworkId, Long studentId) {
        return homeworkEvaluationRepository.findByHomeworkIdAndStudentId(homeworkId, studentId)
                .map(e -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("id", e.getId());
                    map.put("homeworkId", e.getHomeworkId());
                    map.put("studentId", e.getStudentId());
                    map.put("teacherId", e.getTeacherId());
                    map.put("evaluation", e.getEvaluation());
                    map.put("createTime", e.getCreateTime());
                    map.put("updateTime", e.getUpdateTime());
                    return map;
                })
                .orElse(null);
    }

    private HomeworkResponse.AnswerRecordItem toAnswerRecordItem(AnswerRecord r) {
        return HomeworkResponse.AnswerRecordItem.builder()
                .id(r.getId())
                .studentId(r.getStudentId())
                .questionContent(r.getQuestionContent())
                .referenceAnswer(r.getReferenceAnswer())
                .studentAnswer(r.getStudentAnswer())
                .questionType(r.getQuestionType())
                .maxScore(r.getMaxScore())
                .finalScore(r.getFinalScore())
                .aiScore(r.getAiScore())
                .aiComment(r.getAiComment())
                .errorAnalysis(r.getErrorAnalysis())
                .isAiMarked(r.getIsAiMarked())
                .isManualMarked(r.getIsManualMarked())
                .manualComment(r.getManualComment())
                .build();
    }

    // ==================== 内部方法 ====================

    /**
     * 客观题自动判分
     */
    private void autoMarkObjective(AnswerRecord record) {
        if (record.getReferenceAnswer() != null
                && record.getReferenceAnswer().equalsIgnoreCase(
                        record.getStudentAnswer() != null ? record.getStudentAnswer().trim() : "")) {
            record.setFinalScore(record.getMaxScore());
            record.setAiScore(record.getMaxScore());
            record.setAiComment("客观题自动批改：正确");
        } else {
            record.setFinalScore(0);
            record.setAiScore(0);
            record.setAiComment("客观题自动批改：错误，正确答案为 " + record.getReferenceAnswer());
        }
        record.setIsAiMarked(true);
    }

    // ==================== 教师名称刷新 ====================

    /**
     * 批量刷新过期的教师名称（如 "教师2" → auth 服务中的真实 username）
     * 在 stream 外部调用，避免 lambda 中 Feign 代理失效
     */
    private void refreshStaleTeacherNames(List<Homework> homeworks) {
        if (homeworks == null || homeworks.isEmpty()) return;

        // 收集需要刷新的教师 ID
        java.util.Set<Long> staleIds = homeworks.stream()
                .filter(h -> {
                    String name = h.getTeacherName();
                    return name == null || name.isBlank() || name.matches("^教师\\d+$");
                })
                .map(Homework::getTeacherId)
                .collect(Collectors.toSet());

        if (staleIds.isEmpty()) return;

        log.info("检测到 {} 个作业的教师名称为兜底值，开始从 auth 服务刷新: teacherIds={}", staleIds.size(), staleIds);

        // 逐个调用 auth 服务获取真实 username
        Map<Long, String> realNames = new HashMap<>();
        for (Long tid : staleIds) {
            try {
                var tr = authServiceClient.getTeacherInfo(tid);
                if (tr.getCode() == 200 && tr.getData() != null) {
                    Object nameObj = tr.getData().getOrDefault("username", null);
                    if (nameObj != null && !String.valueOf(nameObj).isBlank() && !"null".equals(String.valueOf(nameObj))) {
                        realNames.put(tid, String.valueOf(nameObj));
                        log.info("教师名称刷新成功: teacherId={}, username={}", tid, nameObj);
                    } else {
                        log.warn("auth 服务返回的 username 为空: teacherId={}, data={}", tid, tr.getData());
                    }
                } else {
                    log.warn("auth 服务返回异常: teacherId={}, code={}, message={}", tid, tr.getCode(), tr.getMessage());
                }
            } catch (Exception e) {
                log.warn("调用auth服务获取教师信息异常: teacherId={}, error={}", tid, e.getMessage(), e);
            }
        }

        // 更新 Homework 实体并持久化到数据库
        if (!realNames.isEmpty()) {
            for (Homework h : homeworks) {
                String realName = realNames.get(h.getTeacherId());
                if (realName != null) {
                    h.setTeacherName(realName);
                    homeworkRepository.save(h);
                }
            }
            log.info("已更新 {} 个作业的教师名称到数据库", realNames.size());
        }
    }

    /**
     * 刷新单个作业的教师名称
     */
    private void refreshStaleTeacherName(Homework homework) {
        if (homework == null) return;
        refreshStaleTeacherNames(List.of(homework));
    }

    // ==================== 内部转换方法 ====================

    private HomeworkResponse toHomeworkResponse(Homework homework, List<AnswerRecord> records) {
        List<HomeworkResponse.AnswerRecordItem> items = records.stream()
                .map(this::toAnswerRecordItem)
                .collect(Collectors.toList());

        // 教师名称：优先使用实体中已存储的真实名称，兜底 "教师"+ID
        String teacherName = homework.getTeacherName();
        if (teacherName == null || teacherName.isBlank()) {
            teacherName = "教师" + homework.getTeacherId();
        }

        return HomeworkResponse.builder()
                .id(homework.getId())
                .title(homework.getTitle())
                .description(homework.getDescription())
                .subject(homework.getSubject())
                .teacherId(homework.getTeacherId())
                .grade(homework.getGrade())
                .teacherName(teacherName)
                .deadline(homework.getDeadline())
                .totalScore(homework.getTotalScore())
                .status(homework.getStatus())
                .createTime(homework.getCreateTime())
                .answerRecords(items)
                .build();
    }
}
