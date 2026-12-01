package com.zuming.lujiashun.ai.repository;

import com.zuming.lujiashun.ai.entity.AiMarkingRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * AI 批改记录 Repository
 */
@Repository
public interface AiMarkingRecordRepository extends JpaRepository<AiMarkingRecord, Long> {

    /**
     * 按答题记录ID查询批改历史
     */
    List<AiMarkingRecord> findByAnswerRecordId(Long answerRecordId);

    /**
     * 按作业ID查询所有批改记录
     */
    List<AiMarkingRecord> findByHomeworkId(Long homeworkId);
}
