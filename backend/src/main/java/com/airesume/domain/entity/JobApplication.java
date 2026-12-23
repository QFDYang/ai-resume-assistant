package com.airesume.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("job_applications")
public class JobApplication {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long targetId;
    private Long userId;
    private String stage;
    private LocalDate appliedAt;
    private LocalDate nextActionAt;
    private String notes;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
