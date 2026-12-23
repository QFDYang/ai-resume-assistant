package com.airesume.service;

import com.airesume.domain.entity.UsageLog;
import com.airesume.mapper.UsageLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UsageLogService {
    private final UsageLogMapper usageLogMapper;

    @Async("virtualTaskExecutor")
    public void log(Long userId, String model, String taskType,
                    Integer inputTokens, Integer outputTokens, Integer durationMs) {
        UsageLog usageLog = new UsageLog();
        usageLog.setUserId(userId);
        usageLog.setModel(model);
        usageLog.setTaskType(taskType);
        usageLog.setInputTokens(inputTokens);
        usageLog.setOutputTokens(outputTokens);
        usageLog.setDurationMs(durationMs);
        usageLogMapper.insert(usageLog);
    }
}

/*
@Async("virtualTaskExecutor") 异步写入，不阻塞 AI 调用的主流程
        开发文档中提到的 AOP 切面方案（@AfterReturning）在实际中难以从 Spring AI 返回值中提取 token 用量，改为手动调用更可靠
        在 ResumeExtractor、Assessor、Interviewer 的调用处，AI 调用完成后手动调用 usageLogService.log(...) 记录用量*/
