package com.zuming.lujiashun.teacher.repository;

import com.zuming.lujiashun.teacher.entity.HomeworkEvaluation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface HomeworkEvaluationRepository extends JpaRepository<HomeworkEvaluation, Long> {

    Optional<HomeworkEvaluation> findByHomeworkIdAndStudentId(Long homeworkId, Long studentId);
}
