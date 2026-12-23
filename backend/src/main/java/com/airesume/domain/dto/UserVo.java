package com.airesume.domain.dto;

import lombok.Data;

@Data
public class UserVo {
    private Long id;
    private String username;
    private String email;
    private String role;
    private Boolean emailVerified;
}
    /*登录接口当前直接返回 User 实体，其中包含 passwordHash 字段，存在敏感信息泄露风险。需要创建一个不含密码字段的 DTO 用于登录响应。*/