-- ==================================================================
-- 智慧教学平台 — 数据库初始化脚本
-- MySQL 8.0+
-- 连接信息: 127.0.0.1:3306  root / 密码由环境变量 DB_PASSWORD 提供
-- ==================================================================

-- ==================================================================
-- 1. smart_teaching_auth — 认证授权服务
-- ==================================================================
CREATE DATABASE IF NOT EXISTS smart_teaching_auth
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE smart_teaching_auth;

CREATE TABLE IF NOT EXISTS teacher (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    username     VARCHAR(64)  NOT NULL COMMENT '用户名',
    password     VARCHAR(256) NOT NULL COMMENT 'BCrypt 加密密码',
    phone        VARCHAR(32)  NOT NULL COMMENT '电话',
    school       VARCHAR(128) NOT NULL COMMENT '学校',
    subject      VARCHAR(64)  NOT NULL COMMENT '任教学科',
    role         VARCHAR(32)  NOT NULL DEFAULT 'TEACHER' COMMENT '角色',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time  DATETIME     NULL     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='教师表';


-- 1.2 学生表
CREATE TABLE IF NOT EXISTS student (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    username     VARCHAR(64)  NOT NULL COMMENT '用户名',
    password     VARCHAR(256) NOT NULL COMMENT 'BCrypt 加密密码',
    school       VARCHAR(128) NOT NULL COMMENT '学校',
    class_name   VARCHAR(64)  NOT NULL COMMENT '班级',
    role         VARCHAR(32)  NOT NULL DEFAULT 'STUDENT' COMMENT '角色',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time  DATETIME     NULL     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='学生表';


-- ==================================================================
-- 2. smart_teaching_teacher — 教师核心业务服务
-- ==================================================================
CREATE DATABASE IF NOT EXISTS smart_teaching_teacher
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE smart_teaching_teacher;

-- 2.1 备课记录表
CREATE TABLE IF NOT EXISTS lesson_plan (
    id                 BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    teacher_id         BIGINT       NOT NULL COMMENT '关联教师ID',
    grade              VARCHAR(32)  NOT NULL COMMENT '年级',
    subject            VARCHAR(64)  NOT NULL COMMENT '学科',
    topic              VARCHAR(256) NOT NULL COMMENT '课程主题',
    syllabus           LONGTEXT     NULL COMMENT '教学大纲(Markdown)',
    lesson_plan_content LONGTEXT    NULL COMMENT '详细教案(Markdown)',
    classroom_questions LONGTEXT    NULL COMMENT '课堂提问(Markdown)',
    courseware_outline  LONGTEXT    NULL COMMENT '课件大纲(Markdown)',
    homework_exercises  LONGTEXT    NULL COMMENT '课后作业(Markdown)',
    status             VARCHAR(32)  NOT NULL DEFAULT 'AI_GENERATED' COMMENT 'AI_GENERATED/DRAFT/PUBLISHED',
    ai_model           VARCHAR(64)  NULL COMMENT 'AI模型名称',
    create_time        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time        DATETIME     NULL     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    INDEX idx_teacher_id (teacher_id),
    INDEX idx_grade_subject (grade, subject)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='备课记录表';

-- 2.2 人工批改记录表
CREATE TABLE IF NOT EXISTS manual_marking_record (
    id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    answer_record_id BIGINT       NOT NULL COMMENT '关联答题记录ID',
    teacher_id       BIGINT       NOT NULL COMMENT '复核教师ID',
    ai_score         INT          NULL COMMENT 'AI原始评分',
    ai_comment       TEXT         NULL COMMENT 'AI原始评语',
    manual_score     INT          NOT NULL COMMENT '教师最终评分',
    manual_comment   TEXT         NULL COMMENT '教师评语',
    status           VARCHAR(32)  NOT NULL DEFAULT 'REVIEWED' COMMENT 'PENDING/REVIEWED',
    create_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time      DATETIME     NULL     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_answer_record_id (answer_record_id),
    INDEX idx_teacher_id (teacher_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='人工批改记录表';

-- 2.3 备课资源表
CREATE TABLE IF NOT EXISTS teaching_resource (
    id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    lesson_plan_id   BIGINT       NOT NULL COMMENT '关联备课记录ID',
    resource_type    VARCHAR(32)  NOT NULL COMMENT 'PPT/DOC/PDF/IMAGE/VIDEO/OTHER',
    resource_name    VARCHAR(256) NOT NULL COMMENT '资源名称',
    resource_content LONGTEXT     NULL COMMENT '资源内容(文本/JSON)',
    file_url         VARCHAR(1024) NULL COMMENT '文件URL(OSS链接)',
    create_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    INDEX idx_lesson_plan_id (lesson_plan_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='备课资源表';

-- 2.4 作业表
CREATE TABLE IF NOT EXISTS homework (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    title       VARCHAR(256) NOT NULL COMMENT '作业标题',
    description TEXT         NULL COMMENT '作业描述',
    subject     VARCHAR(64)  NOT NULL COMMENT '学科',
    teacher_id  BIGINT       NOT NULL COMMENT '布置教师ID',
    deadline    DATETIME     NULL COMMENT '截止时间',
    total_score INT          NOT NULL COMMENT '总分',
    status      VARCHAR(32)  NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT/PUBLISHED/CLOSED',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME     NULL     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    INDEX idx_teacher_id (teacher_id),
    INDEX idx_subject (subject),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='作业表';

-- 2.5 答题记录表
CREATE TABLE IF NOT EXISTS answer_record (
    id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    homework_id      BIGINT       NOT NULL COMMENT '关联作业ID',
    student_id       BIGINT       NOT NULL COMMENT '学生ID',
    question_content TEXT         NOT NULL COMMENT '题目内容',
    reference_answer TEXT         NULL COMMENT '参考答案',
    student_answer   TEXT         NULL COMMENT '学生答案',
    question_type    VARCHAR(32)  NOT NULL COMMENT 'OBJECTIVE/SUBJECTIVE',
    max_score        INT          NOT NULL COMMENT '分值',
    final_score      INT          NULL COMMENT '最终得分',
    ai_score         INT          NULL COMMENT 'AI评分',
    ai_comment       TEXT         NULL COMMENT 'AI评语',
    is_ai_marked     TINYINT(1)   NOT NULL DEFAULT 0 COMMENT 'AI是否已批改',
    is_manual_marked TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '教师是否已复核',
    create_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    INDEX idx_homework_id (homework_id),
    INDEX idx_student_id (student_id),
    INDEX idx_homework_student (homework_id, student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='答题记录表';


-- ==================================================================
-- 3. smart_teaching_ai — AI 能力服务
-- ==================================================================
CREATE DATABASE IF NOT EXISTS smart_teaching_ai
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE smart_teaching_ai;

-- 3.1 AI 批改记录表
CREATE TABLE IF NOT EXISTS ai_marking_record (
    id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    answer_record_id BIGINT       NOT NULL COMMENT '关联答题记录ID',
    homework_id      BIGINT       NOT NULL COMMENT '作业ID',
    student_id       BIGINT       NOT NULL COMMENT '学生ID',
    question_content TEXT         NOT NULL COMMENT '题目内容(冗余)',
    student_answer   TEXT         NOT NULL COMMENT '学生答案',
    reference_answer TEXT         NULL COMMENT '参考答案',
    max_score        INT          NOT NULL COMMENT '满分',
    ai_score         INT          NOT NULL COMMENT 'AI评分',
    ai_comment       TEXT         NULL COMMENT 'AI评语',
    error_analysis   TEXT         NULL COMMENT '错误分析',
    ai_model         VARCHAR(64)  NULL COMMENT '使用的AI模型',
    create_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    INDEX idx_answer_record_id (answer_record_id),
    INDEX idx_homework_id (homework_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI批改记录表';


-- ==================================================================
-- 4. smart_teaching_analysis — 教学分析服务（空库，无实体表）
-- ==================================================================
CREATE DATABASE IF NOT EXISTS smart_teaching_analysis
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

-- ==================================================================
-- 5. 为已有表添加新字段（可重复执行，安全）
-- ==================================================================

-- 教师表新增字段
ALTER TABLE smart_teaching_auth.teacher
    ADD COLUMN IF NOT EXISTS name   VARCHAR(64)  NULL     COMMENT '显示名称' AFTER subject,
    ADD COLUMN IF NOT EXISTS email  VARCHAR(128) NULL     COMMENT '电子邮箱' AFTER name,
    ADD COLUMN IF NOT EXISTS avatar VARCHAR(512) NULL     COMMENT '头像URL' AFTER email;

-- 学生表新增字段
ALTER TABLE smart_teaching_auth.student
    ADD COLUMN IF NOT EXISTS name   VARCHAR(64)  NULL     COMMENT '显示名称' AFTER class_name,
    ADD COLUMN IF NOT EXISTS email  VARCHAR(128) NULL     COMMENT '电子邮箱' AFTER name,
    ADD COLUMN IF NOT EXISTS avatar VARCHAR(512) NULL     COMMENT '头像URL' AFTER email;
