package com.airesume.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("assessment_reports")
public class AssessmentReport {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long resumeId;
    private Long targetId;
    private Long userId;
    private Integer score;
    private String matchJson;
    private String status;
    private Boolean isFallback;
    private String error;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}