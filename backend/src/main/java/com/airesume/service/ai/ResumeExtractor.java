package com.airesume.service.ai;

import com.airesume.domain.dto.ResumeSchema;
import com.airesume.domain.enums.TaskType;
import com.airesume.service.UsageLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ResumeExtractor {
    private final ModelRouter modelRouter;
    private final UsageLogService usageLogService;

    public ResumeSchema extract(String text, Long userId) {
        long start = System.currentTimeMillis();
        var responseSpec = modelRouter.client(TaskType.PARSE, userId)
                .prompt()
                .system("从简历文本中抽取结构化信息，返回JSON格式，包含以下字段：name(姓名), phone(电话), email(邮箱), summary(个人简介), skills(技能数组), workExperience(工作经历数组，每项含company/position/startDate/endDate/description), education(教育经历数组，每项含school/degree/major/startDate/endDate), projects(项目数组)")
                .user(text)
                .call();

        ResumeSchema schema = responseSpec.entity(ResumeSchema.class);

        Integer inputTokens = null;
        Integer outputTokens = null;
        try {
            var chatResponse = responseSpec.chatResponse();
            if (chatResponse != null && chatResponse.getMetadata() != null
                    && chatResponse.getMetadata().getUsage() != null) {
                var usage = chatResponse.getMetadata().getUsage();
                inputTokens = usage.getPromptTokens();
                outputTokens = usage.getCompletionTokens();
            }
        } catch (Exception ignored) {
        }

        int durationMs = (int) (System.currentTimeMillis() - start);
        usageLogService.log(userId, TaskType.PARSE.getModel(), "PARSE",
                inputTokens, outputTokens, durationMs);

        return schema;
    }
}