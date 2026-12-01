package com.zuming.lujiashun.teacher.repository;

import com.zuming.lujiashun.teacher.entity.ManualMarkingRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * 人工批改记录 Repository
 */
@Repository
public interface ManualMarkingRecordRepository extends JpaRepository<ManualMarkingRecord, Long> {

    /** 按答题记录ID查询 */
    Optional<ManualMarkingRecord> findByAnswerRecordId(Long answerRecordId);

    /** 按答题记录ID列表批量删除 */
    void deleteByAnswerRecordIdIn(java.util.List<Long> answerRecordIds);
}
