package com.zuming.lujiashun.teacher.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 备课资源表 — 存储课件的导出文件、试题附件等资源
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "teaching_resource")
public class TeachingResource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 关联备课记录ID */
    @Column(name = "lesson_plan_id", nullable = false)
    private Long lessonPlanId;

    /**
     * 资源类型：
     * PPT — 课件文件
     * DOC — 教案文档
     * PDF — 讲义/试卷
     * IMAGE — 配图
     * VIDEO — 视频素材
     * OTHER — 其他
     */
    @Column(name = "resource_type", nullable = false, length = 32)
    private String resourceType;

    /** 资源名称 */
    @Column(name = "resource_name", nullable = false, length = 256)
    private String resourceName;

    /** 资源内容（文本/JSON，小文件直接存储） */
    @Column(name = "resource_content", columnDefinition = "LONGTEXT")
    private String resourceContent;

    /** 文件URL（大文件OSS链接） */
    @Column(name = "file_url", length = 1024)
    private String fileUrl;

    @Column(name = "create_time", updatable = false)
    private LocalDateTime createTime;

    @PrePersist
    protected void onCreate() {
        this.createTime = LocalDateTime.now();
    }
}
