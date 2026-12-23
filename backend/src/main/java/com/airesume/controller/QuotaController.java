package com.airesume.controller;

import com.airesume.common.R;
import com.airesume.domain.dto.QuotaVo;
import com.airesume.security.CurrentUserId;
import com.airesume.service.QuotaService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/quota")
@RequiredArgsConstructor
public class QuotaController {

    private final QuotaService quotaService;

    @GetMapping
    public R<QuotaVo> getQuota(@CurrentUserId Long uid) {
        return R.ok(quotaService.getQuotaStatus(uid));
    }
}