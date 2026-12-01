package com.zuming.lujiashun.auth.security;

import com.zuming.lujiashun.auth.entity.Student;
import com.zuming.lujiashun.auth.entity.Teacher;
import com.zuming.lujiashun.auth.repository.StudentRepository;
import com.zuming.lujiashun.auth.repository.TeacherRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Optional;

/**
 * Spring Security UserDetailsService 实现（同时支持教师和学生）
 */
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final TeacherRepository teacherRepository;
    private final StudentRepository studentRepository;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // 先查教师
        Optional<Teacher> teacherOpt = teacherRepository.findByUsername(username);
        if (teacherOpt.isPresent()) {
            Teacher teacher = teacherOpt.get();
            return new User(
                    teacher.getId().toString(),
                    teacher.getPassword(),
                    Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + teacher.getRole()))
            );
        }

        // 再查学生
        Optional<Student> studentOpt = studentRepository.findByUsername(username);
        if (studentOpt.isPresent()) {
            Student student = studentOpt.get();
            return new User(
                    student.getId().toString(),
                    student.getPassword(),
                    Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + student.getRole()))
            );
        }

        throw new UsernameNotFoundException("用户不存在: " + username);
    }
}
