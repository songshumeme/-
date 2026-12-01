package com.zuming.lujiashun.teacher.repository;

import com.zuming.lujiashun.teacher.entity.LessonPlan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 备课记录 Repository
 */
@Repository
public interface LessonPlanRepository extends JpaRepository<LessonPlan, Long> {

    /** 按教师ID查询备课记录（按更新时间倒序） */
    List<LessonPlan> findByTeacherIdOrderByUpdateTimeDesc(Long teacherId);

    /** 按年级和学科查询 */
    List<LessonPlan> findByGradeAndSubject(String grade, String subject);

    /** 按教师+年级+学科+主题查重 */
    boolean existsByTeacherIdAndGradeAndSubjectAndTopic(Long teacherId, String grade, String subject, String topic);
}
