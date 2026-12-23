package com.airesume.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("users")
public class User {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String username;
    private String email;
    private String passwordHash;
    private String role;            // USER / ADMIN
    private Boolean emailVerified;
    private String wechatOpenid;
    private String userType;        // PERSONAL / ENTERPRISE
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}