package com.airesume.controller;

import com.airesume.common.BizException;
import com.airesume.common.R;
import com.airesume.domain.dto.LoginDto;
import com.airesume.domain.dto.RegisterDto;
import com.airesume.domain.dto.UserVo;
import com.airesume.domain.entity.User;
import com.airesume.mapper.UserMapper;
import com.airesume.security.JwtUtil;
import com.airesume.security.CurrentUserId;
import com.airesume.security.RateLimit;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    @RateLimit(key = "register", limit = 5, windowSeconds = 3600, message = "注册请求过于频繁，请稍后再试")
    @PostMapping("/register")
    public R<?> register(@RequestBody @Valid RegisterDto dto) {
        boolean usernameExists = userMapper.exists(
                new LambdaQueryWrapper<User>().eq(User::getUsername, dto.getUsername()));
        if (usernameExists) {
            throw new BizException(409, "用户名已存在");
        }

        boolean emailExists = userMapper.exists(
                new LambdaQueryWrapper<User>().eq(User::getEmail, dto.getEmail()));
        if (emailExists) {
            throw new BizException(409, "邮箱已被注册");
        }

        User user = new User();
        user.setUsername(dto.getUsername());
        user.setEmail(dto.getEmail());
        user.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
        user.setRole("USER");
        userMapper.insert(user);
        return R.ok(user.getId());
    }

    @RateLimit(key = "login", limit = 10, windowSeconds = 3600, message = "登录请求过于频繁，请稍后再试")
    @PostMapping("/login")
    public R<?> login(@RequestBody @Valid LoginDto dto) {
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, dto.getUsername()));
        if (user == null || !passwordEncoder.matches(dto.getPassword(), user.getPasswordHash())) {
            throw new BizException(401, "用户名或密码错误");
        }
        String token = jwtUtil.generate(user.getId(), user.getRole());

        UserVo vo = new UserVo();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setEmail(user.getEmail());
        vo.setRole(user.getRole());
        vo.setEmailVerified(user.getEmailVerified());

        return R.ok(Map.of("token", token, "user", vo));
    }

    @GetMapping("/me")
    public R<?> me(@CurrentUserId Long uid) {
        User user = userMapper.selectById(uid);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        UserVo vo = new UserVo();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setEmail(user.getEmail());
        vo.setRole(user.getRole());
        vo.setEmailVerified(user.getEmailVerified());
        return R.ok(vo);
    }
}