package com.zuming.lujiashun.auth.repository;

import com.zuming.lujiashun.auth.entity.Teacher;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 教师用户 Repository
 */
@Repository
public interface TeacherRepository extends JpaRepository<Teacher, Long> {

    /**
     * 根据用户名查询
     */
    Optional<Teacher> findByUsername(String username);

    /**
     * 判断用户名是否已存在
     */
    boolean existsByUsername(String username);

    /**
     * 判断电话是否已存在
     */
    boolean existsByPhone(String phone);

    /**
     * 模糊搜索教师（按用户名）
     */
    List<Teacher> findByUsernameContaining(String keyword);
}
