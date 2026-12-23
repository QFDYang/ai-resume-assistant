package com.airesume.controller;

import com.airesume.common.R;
import com.airesume.domain.dto.ApiKeyDto;
import com.airesume.domain.entity.ApiConfig;
import com.airesume.mapper.ApiConfigMapper;
import com.airesume.security.CurrentUserId;
import com.airesume.service.CryptoService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/config")
@RequiredArgsConstructor
public class ConfigController {
    private final ApiConfigMapper apiConfigMapper;
    private final CryptoService cryptoService;

    @GetMapping
    public R<?> get(@CurrentUserId Long uid) {
        ApiConfig config = apiConfigMapper.selectOne(
                new LambdaQueryWrapper<ApiConfig>().eq(ApiConfig::getUserId, uid));
        if (config == null) {
            return R.ok(Map.of("provider", "openai", "hasKey", false, "baseUrl", ""));
        }
        return R.ok(Map.of(
                "provider", config.getProvider(),
                "hasKey", true,
                "baseUrl", config.getBaseUrl() != null ? config.getBaseUrl() : ""
        ));
    }

    @PutMapping
    public R<?> update(@RequestBody @Valid ApiKeyDto dto,
                       @CurrentUserId Long uid) {
        ApiConfig config = apiConfigMapper.selectOne(
                new LambdaQueryWrapper<ApiConfig>().eq(ApiConfig::getUserId, uid));

        if (config == null) {
            config = new ApiConfig();
            config.setUserId(uid);
            config.setProvider("openai");
            config.setCipherText(cryptoService.encrypt(dto.getApiKey()));
            config.setBaseUrl(dto.getBaseUrl());
            apiConfigMapper.insert(config);
        } else {
            config.setCipherText(cryptoService.encrypt(dto.getApiKey()));
            if (dto.getBaseUrl() != null) {
                config.setBaseUrl(dto.getBaseUrl());
            }
            apiConfigMapper.updateById(config);
        }

        return R.ok(Map.of("hasKey", true));
    }
}