package com.airesume.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("usage_logs")
public class UsageLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String model;
    private String taskType;
    private Integer inputTokens;
    private Integer outputTokens;
    private Integer durationMs;
    private LocalDateTime createdAt;
}