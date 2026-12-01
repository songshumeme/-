package com.zuming.lujiashun.teacher.repository;

import com.zuming.lujiashun.teacher.entity.Homework;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 作业 Repository
 */
@Repository
public interface HomeworkRepository extends JpaRepository<Homework, Long> {

    /** 按教师ID查询 */
    List<Homework> findByTeacherIdOrderByCreateTimeDesc(Long teacherId);

    /** 按状态查询 */
    List<Homework> findByStatus(String status);

    /** 按状态查询并按创建时间倒序 */
    List<Homework> findByStatusOrderByCreateTimeDesc(String status);
}
