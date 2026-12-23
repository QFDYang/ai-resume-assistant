package com.airesume.service;

import com.airesume.common.BizException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;

@Slf4j
@Service
public class EmailService {

    private final StringRedisTemplate redisTemplate;

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Value("${spring.mail.username:noreply@airesume.com}")
    private String fromAddress;

    @Value("${app.mail.enabled:false}")
    private boolean mailEnabled;

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String VERIFY_CODE_PREFIX = "email:verify:";
    private static final String RESET_CODE_PREFIX = "pwd:reset:";
    private static final Duration VERIFY_CODE_TTL = Duration.ofMinutes(5);
    private static final Duration RESET_CODE_TTL = Duration.ofMinutes(30);
    private static final Duration SEND_INTERVAL = Duration.ofSeconds(60);

    public EmailService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void sendVerifyCode(String email) {
        String intervalKey = VERIFY_CODE_PREFIX + "interval:" + email;
        if (Boolean.TRUE.equals(redisTemplate.hasKey(intervalKey))) {
            throw new BizException(429, "验证码已发送，请60秒后再试");
        }

        String code = generateCode();
        redisTemplate.opsForValue().set(VERIFY_CODE_PREFIX + email, code, VERIFY_CODE_TTL);
        redisTemplate.opsForValue().set(intervalKey, "1", SEND_INTERVAL);

        if (mailEnabled && mailSender != null) {
            try {
                SimpleMailMessage msg = new SimpleMailMessage();
                msg.setFrom(fromAddress);
                msg.setTo(email);
                msg.setSubject("AI简历面试助手 - 邮箱验证码");
                msg.setText("您的验证码是：" + code + "，5分钟内有效。如非本人操作请忽略此邮件。");
                mailSender.send(msg);
                log.info("验证码邮件已发送至 {}", email);
            } catch (Exception e) {
                log.error("邮件发送失败: {}", email, e);
                throw new BizException(500, "邮件发送失败，请稍后重试");
            }
        } else {
            log.info("邮件未启用，验证码 [{}] 已生成（开发模式），邮箱: {}", code, email);
        }
    }

    public void sendResetCode(String email) {
        String intervalKey = RESET_CODE_PREFIX + "interval:" + email;
        if (Boolean.TRUE.equals(redisTemplate.hasKey(intervalKey))) {
            throw new BizException(429, "重置码已发送，请60秒后再试");
        }

        String code = generateCode();
        redisTemplate.opsForValue().set(RESET_CODE_PREFIX + email, code, RESET_CODE_TTL);
        redisTemplate.opsForValue().set(intervalKey, "1", SEND_INTERVAL);

        if (mailEnabled && mailSender != null) {
            try {
                SimpleMailMessage msg = new SimpleMailMessage();
                msg.setFrom(fromAddress);
                msg.setTo(email);
                msg.setSubject("AI简历面试助手 - 密码重置验证码");
                msg.setText("您正在重置密码，验证码是：" + code + "，30分钟内有效。如非本人操作请忽略此邮件。");
                mailSender.send(msg);
                log.info("密码重置邮件已发送至 {}", email);
            } catch (Exception e) {
                log.error("邮件发送失败: {}", email, e);
                throw new BizException(500, "邮件发送失败，请稍后重试");
            }
        } else {
            log.info("邮件未启用，重置码 [{}] 已生成（开发模式），邮箱: {}", code, email);
        }
    }

    public boolean verifyCode(String email, String code) {
        String stored = redisTemplate.opsForValue().get(VERIFY_CODE_PREFIX + email);
        if (stored == null) {
            throw new BizException(410, "验证码已过期，请重新获取");
        }
        if (!stored.equals(code)) {
            throw new BizException(422, "验证码不正确");
        }
        redisTemplate.delete(VERIFY_CODE_PREFIX + email);
        return true;
    }

    public boolean verifyResetCode(String email, String code) {
        String stored = redisTemplate.opsForValue().get(RESET_CODE_PREFIX + email);
        if (stored == null) {
            throw new BizException(410, "重置码已过期，请重新获取");
        }
        if (!stored.equals(code)) {
            throw new BizException(422, "重置码不正确");
        }
        redisTemplate.delete(RESET_CODE_PREFIX + email);
        return true;
    }

    private String generateCode() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            sb.append(RANDOM.nextInt(10));
        }
        return sb.toString();
    }
}