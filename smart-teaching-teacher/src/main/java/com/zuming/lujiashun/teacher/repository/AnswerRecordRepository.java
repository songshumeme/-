package com.zuming.lujiashun.teacher.repository;

import com.zuming.lujiashun.teacher.entity.AnswerRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 答题记录 Repository
 */
@Repository
public interface AnswerRecordRepository extends JpaRepository<AnswerRecord, Long> {

    /** 按作业ID查询所有答题记录 */
    List<AnswerRecord> findByHomeworkId(Long homeworkId);

    /** 按作业ID和学生ID查询 */
    List<AnswerRecord> findByHomeworkIdAndStudentId(Long homeworkId, Long studentId);

    /** 按作业ID查询所有答题记录（排除指定学生ID） */
    List<AnswerRecord> findByHomeworkIdAndStudentIdNot(Long homeworkId, Long studentId);

    /** 按作业ID列表查询所有答题记录（排除指定学生ID） */
    List<AnswerRecord> findByHomeworkIdInAndStudentIdNot(List<Long> homeworkIds, Long studentId);

    /** 按作业ID和是否已AI批改查询 */
    List<AnswerRecord> findByHomeworkIdAndIsAiMarked(Long homeworkId, Boolean isAiMarked);

    /** 按作业ID、AI批改状态和题目类型查询 */
    List<AnswerRecord> findByHomeworkIdAndIsAiMarkedAndQuestionType(Long homeworkId, Boolean isAiMarked, String questionType);

    /** 批量根据ID查询 */
    List<AnswerRecord> findByIdIn(List<Long> ids);

    /** 按作业ID删除所有答题记录 */
    void deleteByHomeworkId(Long homeworkId);
}
