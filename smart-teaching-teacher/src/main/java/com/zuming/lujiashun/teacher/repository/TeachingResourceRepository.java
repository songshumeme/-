package com.zuming.lujiashun.teacher.repository;

import com.zuming.lujiashun.teacher.entity.TeachingResource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 备课资源 Repository
 */
@Repository
public interface TeachingResourceRepository extends JpaRepository<TeachingResource, Long> {

    /** 按备课记录ID查询所有资源 */
    List<TeachingResource> findByLessonPlanId(Long lessonPlanId);

    /** 按备课记录ID删除所有资源 */
    void deleteByLessonPlanId(Long lessonPlanId);
}
