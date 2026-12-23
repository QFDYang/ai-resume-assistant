package com.airesume.service;

import com.airesume.domain.dto.UsageStatsDto;
import com.airesume.domain.entity.UsageLog;
import com.airesume.domain.enums.TaskType;
import com.airesume.mapper.UsageLogMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class UsageStatsService {
    private final UsageLogMapper usageLogMapper;

    public List<UsageStatsDto> dailyStats(Long userId, int days) {
        LocalDateTime startDate = LocalDateTime.now().minusDays(days);

        List<UsageLog> allLogs = usageLogMapper.selectList(
                new LambdaQueryWrapper<UsageLog>()
                        .eq(UsageLog::getUserId, userId)
                        .ge(UsageLog::getCreatedAt, startDate));

        Map<String, List<UsageLog>> groupedByDate = new TreeMap<>((a, b) -> b.compareTo(a));
        for (UsageLog log : allLogs) {
            String dateKey = log.getCreatedAt().toLocalDate().toString();
            groupedByDate.computeIfAbsent(dateKey, k -> new ArrayList<>()).add(log);
        }

        List<UsageStatsDto> result = new ArrayList<>();
        for (Map.Entry<String, List<UsageLog>> entry : groupedByDate.entrySet()) {
            UsageStatsDto dto = new UsageStatsDto();
            dto.setDate(entry.getKey());
            dto.setTotalCalls(entry.getValue().size());

            int totalInputTokens = 0;
            int totalOutputTokens = 0;
            BigDecimal totalCost = BigDecimal.ZERO;

            for (UsageLog log : entry.getValue()) {
                totalInputTokens += log.getInputTokens() != null ? log.getInputTokens() : 0;
                totalOutputTokens += log.getOutputTokens() != null ? log.getOutputTokens() : 0;

                TaskType taskType;
                try {
                    taskType = TaskType.valueOf(log.getTaskType());
                } catch (IllegalArgumentException e) {
                    continue;
                }
                BigDecimal inputCost = BigDecimal.valueOf(log.getInputTokens() != null ? log.getInputTokens() : 0)
                        .multiply(BigDecimal.valueOf(0.001))
                        .multiply(BigDecimal.valueOf(taskType.getPricePerKTokens()));
                BigDecimal outputCost = BigDecimal.valueOf(log.getOutputTokens() != null ? log.getOutputTokens() : 0)
                        .multiply(BigDecimal.valueOf(0.001))
                        .multiply(BigDecimal.valueOf(taskType.getPricePerKTokens()));
                totalCost = totalCost.add(inputCost).add(outputCost);
            }

            dto.setTotalInputTokens(totalInputTokens);
            dto.setTotalOutputTokens(totalOutputTokens);
            dto.setTotalCost(totalCost);
            result.add(dto);
        }

        return result;
    }
}