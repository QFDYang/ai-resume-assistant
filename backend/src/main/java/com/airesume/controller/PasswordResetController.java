package com.airesume.controller;

import com.airesume.common.BizException;
import com.airesume.common.R;
import com.airesume.domain.dto.EmailVerifyDto;
import com.airesume.domain.dto.ResetPasswordDto;
import com.airesume.domain.dto.SendVerifyCodeDto;
import com.airesume.domain.entity.User;
import com.airesume.mapper.UserMapper;
import com.airesume.service.EmailService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class PasswordResetController {

    private final EmailService emailService;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @PostMapping("/send-verify-code")
    public R<?> sendVerifyCode(@RequestBody @Valid SendVerifyCodeDto dto) {
        emailService.sendVerifyCode(dto.getEmail());
        return R.ok("验证码已发送");
    }

    @PostMapping("/verify-email")
    public R<?> verifyEmail(@RequestBody @Valid EmailVerifyDto dto) {
        emailService.verifyCode(dto.getEmail(), dto.getCode());
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getEmail, dto.getEmail()));
        if (user != null) {
            user.setEmailVerified(true);
            userMapper.updateById(user);
        }
        return R.ok("邮箱验证成功");
    }

    @PostMapping("/send-reset-code")
    public R<?> sendResetCode(@RequestBody @Valid SendVerifyCodeDto dto) {
        boolean exists = userMapper.exists(
                new LambdaQueryWrapper<User>().eq(User::getEmail, dto.getEmail()));
        if (!exists) {
            throw new BizException(404, "该邮箱未注册");
        }
        emailService.sendResetCode(dto.getEmail());
        return R.ok("密码重置码已发送");
    }

    @PostMapping("/reset-password")
    public R<?> resetPassword(@RequestBody @Valid ResetPasswordDto dto) {
        emailService.verifyResetCode(dto.getEmail(), dto.getCode());
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getEmail, dto.getEmail()));
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        user.setPasswordHash(passwordEncoder.encode(dto.getNewPassword()));
        userMapper.updateById(user);
        return R.ok("密码重置成功");
    }
}