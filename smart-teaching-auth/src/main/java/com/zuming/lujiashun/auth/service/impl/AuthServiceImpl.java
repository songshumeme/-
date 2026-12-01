package com.zuming.lujiashun.auth.service.impl;

import com.zuming.lujiashun.auth.dto.LoginRequest;
import com.zuming.lujiashun.auth.dto.LoginResponse;
import com.zuming.lujiashun.auth.dto.RegisterRequest;
import com.zuming.lujiashun.auth.dto.StudentInfo;
import com.zuming.lujiashun.auth.dto.StudentRegisterRequest;
import com.zuming.lujiashun.auth.dto.TeacherInfo;
import com.zuming.lujiashun.auth.entity.Student;
import com.zuming.lujiashun.auth.entity.Teacher;
import com.zuming.lujiashun.auth.repository.StudentRepository;
import com.zuming.lujiashun.auth.repository.TeacherRepository;
import com.zuming.lujiashun.auth.service.AuthService;
import com.zuming.lujiashun.common.exception.BusinessException;
import com.zuming.lujiashun.common.result.ResultCode;
import com.zuming.lujiashun.common.util.TokenParseUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 认证服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final TeacherRepository teacherRepository;
    private final StudentRepository studentRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Value("${jwt.expire:86400000}")
    private long jwtExpire;

    @Override
    public LoginResponse register(RegisterRequest request) {
        // 校验用户名是否已存在
        if (teacherRepository.existsByUsername(request.getUsername())) {
            throw new BusinessException(ResultCode.DUPLICATE_KEY, "用户名已被注册");
        }
        // 校验电话是否已存在
        if (teacherRepository.existsByPhone(request.getPhone())) {
            throw new BusinessException(ResultCode.DUPLICATE_KEY, "电话已被注册");
        }

        // 保存用户
        Teacher teacher = Teacher.builder()
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword()))
                .phone(request.getPhone())
                .school(request.getSchool())
                .subject(request.getSubject())
                .role("TEACHER")
                .build();
        teacher = teacherRepository.save(teacher);

        log.info("教师注册成功: username={}", teacher.getUsername());

        // 注册成功后自动签发 Token
        return buildLoginResponse(teacher);
    }

    @Override
    public LoginResponse studentRegister(StudentRegisterRequest request) {
        // 校验用户名是否已存在（跨表检查）
        if (teacherRepository.existsByUsername(request.getUsername())
                || studentRepository.existsByUsername(request.getUsername())) {
            throw new BusinessException(ResultCode.DUPLICATE_KEY, "用户名已被注册");
        }

        Student student = Student.builder()
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword()))
                .school(request.getSchool())
                .className(request.getClassName())
                .grade(request.getGrade())
                .name(request.getName() != null ? request.getName() : request.getUsername())
                .role("STUDENT")
                .build();
        student = studentRepository.save(student);

        log.info("学生注册成功: username={}, school={}, class={}", student.getUsername(), student.getSchool(), student.getClassName());

        return buildLoginResponse(student);
    }

    @Override
    public LoginResponse login(LoginRequest request) {
        // 先查教师表
        Optional<Teacher> teacherOpt = teacherRepository.findByUsername(request.getUsername());
        if (teacherOpt.isPresent()) {
            Teacher teacher = teacherOpt.get();
            if (!passwordEncoder.matches(request.getPassword(), teacher.getPassword())) {
                throw new BusinessException(ResultCode.UNAUTHORIZED, "用户名或密码错误");
            }
            log.info("教师登录成功: username={}", teacher.getUsername());
            return buildLoginResponse(teacher);
        }

        // 再查学生表
        Optional<Student> studentOpt = studentRepository.findByUsername(request.getUsername());
        if (studentOpt.isPresent()) {
            Student student = studentOpt.get();
            if (!passwordEncoder.matches(request.getPassword(), student.getPassword())) {
                throw new BusinessException(ResultCode.UNAUTHORIZED, "用户名或密码错误");
            }
            log.info("学生登录成功: username={}", student.getUsername());
            return buildLoginResponse(student);
        }

        throw new BusinessException(ResultCode.UNAUTHORIZED, "用户名或密码错误");
    }

    @Override
    public List<StudentInfo> getStudentInfoBatch(List<Long> ids) {
        return studentRepository.findAllById(ids).stream()
                .map(s -> StudentInfo.builder()
                        .id(s.getId())
                        .username(s.getUsername())
                        .name(s.getName())
                        .school(s.getSchool())
                        .className(s.getClassName())
                        .grade(s.getGrade())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    public List<TeacherInfo> searchTeachers(String keyword) {
        List<Teacher> results = new ArrayList<>();
        try {
            Long id = Long.parseLong(keyword);
            teacherRepository.findById(id).ifPresent(results::add);
        } catch (NumberFormatException ignored) {
        }
        results.addAll(teacherRepository.findByUsernameContaining(keyword));
        return results.stream()
                .distinct()
                .map(t -> TeacherInfo.builder()
                        .id(t.getId())
                        .username(t.getUsername())
                        .school(t.getSchool())
                        .subject(t.getSubject())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    public TeacherInfo getTeacherInfo(Long id) {
        Teacher t = teacherRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ResultCode.NOT_FOUND, "教师不存在"));
        return TeacherInfo.builder()
                .id(t.getId())
                .username(t.getUsername())
                .name(t.getName())
                .school(t.getSchool())
                .subject(t.getSubject())
                .build();
    }

    @Override
    public Map<String, Object> getProfile(Long userId, String role) {
        if ("TEACHER".equalsIgnoreCase(role)) {
            Teacher t = teacherRepository.findById(userId)
                    .orElseThrow(() -> new BusinessException(ResultCode.NOT_FOUND, "教师不存在"));
            Map<String, Object> map = new HashMap<>();
            map.put("id", t.getId());
            map.put("username", t.getUsername());
            map.put("role", t.getRole());
            map.put("name", t.getName());
            map.put("email", t.getEmail());
            map.put("avatar", t.getAvatar());
            map.put("phone", t.getPhone());
            map.put("school", t.getSchool());
            map.put("subject", t.getSubject());
            return map;
        } else if ("STUDENT".equalsIgnoreCase(role)) {
            Student s = studentRepository.findById(userId)
                    .orElseThrow(() -> new BusinessException(ResultCode.NOT_FOUND, "学生不存在"));
            Map<String, Object> map = new HashMap<>();
            map.put("id", s.getId());
            map.put("username", s.getUsername());
            map.put("role", s.getRole());
            map.put("name", s.getName());
            map.put("email", s.getEmail());
            map.put("avatar", s.getAvatar());
            map.put("phone", null);
            map.put("school", s.getSchool());
            map.put("className", s.getClassName());
            map.put("grade", s.getGrade());
            return map;
        }
        throw new BusinessException(ResultCode.PARAM_ERROR, "无效的角色类型");
    }

    @Override
    public Map<String, Object> updateProfile(Long userId, String role, Map<String, Object> updates) {
        if ("TEACHER".equalsIgnoreCase(role)) {
            Teacher t = teacherRepository.findById(userId)
                    .orElseThrow(() -> new BusinessException(ResultCode.NOT_FOUND, "教师不存在"));
            if (updates.containsKey("name")) t.setName((String) updates.get("name"));
            if (updates.containsKey("email")) t.setEmail((String) updates.get("email"));
            if (updates.containsKey("avatar")) t.setAvatar((String) updates.get("avatar"));
            if (updates.containsKey("phone")) t.setPhone((String) updates.get("phone"));
            if (updates.containsKey("school")) t.setSchool((String) updates.get("school"));
            if (updates.containsKey("subject")) t.setSubject((String) updates.get("subject"));
            t = teacherRepository.save(t);
            log.info("教师资料更新成功: userId={}", userId);
            Map<String, Object> map = new HashMap<>();
            map.put("id", t.getId());
            map.put("username", t.getUsername());
            map.put("name", t.getName());
            map.put("email", t.getEmail());
            map.put("avatar", t.getAvatar());
            map.put("phone", t.getPhone());
            map.put("school", t.getSchool());
            map.put("subject", t.getSubject());
            return map;
        } else if ("STUDENT".equalsIgnoreCase(role)) {
            Student s = studentRepository.findById(userId)
                    .orElseThrow(() -> new BusinessException(ResultCode.NOT_FOUND, "学生不存在"));
            if (updates.containsKey("name")) s.setName((String) updates.get("name"));
            if (updates.containsKey("email")) s.setEmail((String) updates.get("email"));
            if (updates.containsKey("avatar")) s.setAvatar((String) updates.get("avatar"));
            if (updates.containsKey("school")) s.setSchool((String) updates.get("school"));
            if (updates.containsKey("className")) s.setClassName((String) updates.get("className"));
            s = studentRepository.save(s);
            log.info("学生资料更新成功: userId={}", userId);
            Map<String, Object> map = new HashMap<>();
            map.put("id", s.getId());
            map.put("username", s.getUsername());
            map.put("name", s.getName());
            map.put("email", s.getEmail());
            map.put("avatar", s.getAvatar());
            map.put("school", s.getSchool());
            map.put("className", s.getClassName());
            return map;
        }
        throw new BusinessException(ResultCode.PARAM_ERROR, "无效的角色类型");
    }

    /**
     * 构建教师登录响应（生成 JWT Token）
     */
    private LoginResponse buildLoginResponse(Teacher teacher) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("username", teacher.getUsername());
        claims.put("role", teacher.getRole());

        long expireAt = System.currentTimeMillis() + jwtExpire;
        String token = TokenParseUtil.generate(jwtSecret, teacher.getId().toString(), claims, jwtExpire);

        return LoginResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .expireAt(expireAt)
                .userId(teacher.getId())
                .username(teacher.getUsername())
                .role(teacher.getRole())
                .subject(teacher.getSubject())
                .school(teacher.getSchool())
                .name(teacher.getName())
                .email(teacher.getEmail())
                .avatar(teacher.getAvatar())
                .phone(teacher.getPhone())
                .build();
    }

    /**
     * 构建学生登录响应（生成 JWT Token）
     */
    private LoginResponse buildLoginResponse(Student student) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("username", student.getUsername());
        claims.put("role", student.getRole());

        long expireAt = System.currentTimeMillis() + jwtExpire;
        String token = TokenParseUtil.generate(jwtSecret, student.getId().toString(), claims, jwtExpire);

        return LoginResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .expireAt(expireAt)
                .userId(student.getId())
                .username(student.getUsername())
                .role(student.getRole())
                .className(student.getClassName())
                .grade(student.getGrade())
                .school(student.getSchool())
                .name(student.getName())
                .email(student.getEmail())
                .avatar(student.getAvatar())
                .build();
    }
}
