package com.zuming.lujiashun.auth.repository;

import com.zuming.lujiashun.auth.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 学生用户 Repository
 */
@Repository
public interface StudentRepository extends JpaRepository<Student, Long> {

    /** 根据用户名查询 */
    Optional<Student> findByUsername(String username);

    /** 判断用户名是否已存在 */
    boolean existsByUsername(String username);

    /** 按班级查询所有学生 */
    List<Student> findByClassName(String className);
}
