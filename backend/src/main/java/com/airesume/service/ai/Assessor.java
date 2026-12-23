package com.airesume.service.ai;

import com.airesume.domain.dto.ReportSchema;
import com.airesume.domain.enums.TaskType;
import com.airesume.service.UsageLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class Assessor {
    private final ModelRouter modelRouter;
    private final UsageLogService usageLogService;

    public ReportSchema assess(String parsedJson, String jd, Long userId) {
        long start = System.currentTimeMillis();
        var responseSpec = modelRouter.client(TaskType.ASSESS, userId)
                .prompt()
                .system("你是资深技术招聘专家。对比简历JSON与职位JD，返回结构化评估结果。包含以下字段：score(0-100整数总分), matrix(技能匹配矩阵数组，每项含skill/matched(boolean)/resumeLevel/jdLevel), highlights(匹配亮点字符串数组), gaps(差距项字符串数组)")
                .user("简历JSON：" + parsedJson + "\n\n职位JD：" + jd)
                .call();

        ReportSchema schema = responseSpec.entity(ReportSchema.class);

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
        usageLogService.log(userId, TaskType.ASSESS.getModel(), "ASSESS",
                inputTokens, outputTokens, durationMs);

        return schema;
    }
}