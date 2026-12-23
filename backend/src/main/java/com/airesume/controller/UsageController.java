package com.airesume.controller;

import com.airesume.common.R;
import com.airesume.domain.dto.UsageStatsDto;
import com.airesume.domain.entity.UsageLog;
import com.airesume.mapper.UsageLogMapper;
import com.airesume.security.CurrentUserId;
import com.airesume.service.UsageStatsService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/usage")
@RequiredArgsConstructor
public class UsageController {
    private final UsageLogMapper usageLogMapper;
    private final UsageStatsService usageStatsService;

    @GetMapping("/stats")
    public R<?> stats(@CurrentUserId Long uid,
                      @RequestParam(defaultValue = "30") int days) {
        List<UsageStatsDto> stats = usageStatsService.dailyStats(uid, days);
        return R.ok(stats);
    }

    @GetMapping("/list")
    public R<?> list(@CurrentUserId Long uid,
                     @RequestParam(defaultValue = "1") int page,
                     @RequestParam(defaultValue = "20") int size) {
        Page<UsageLog> p = new Page<>(page, size);
        LambdaQueryWrapper<UsageLog> wrapper = new LambdaQueryWrapper<UsageLog>()
                .eq(UsageLog::getUserId, uid)
                .orderByDesc(UsageLog::getCreatedAt);
        return R.ok(usageLogMapper.selectPage(p, wrapper));
    }
}