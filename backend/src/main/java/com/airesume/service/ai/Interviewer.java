package com.airesume.service.ai;

import com.airesume.domain.dto.InterviewReportSchema;
import com.airesume.domain.enums.TaskType;
import com.airesume.service.UsageLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

@Slf4j
@Component
@RequiredArgsConstructor
public class Interviewer {
    private final ModelRouter modelRouter;
    private final UsageLogService usageLogService;

    private static final int MAX_CONTEXT_LENGTH = 2000;

    private static final String[] ROUND_DESC = {"", "基础题（考察基础知识掌握）", "原理题（考察底层原理理解）", "架构题（考察系统架构设计能力）"};

    private static final String[][] FALLBACK_QUESTIONS = {
            {},
            {
                    "请介绍一下你的技术栈和最擅长的编程语言。",
                    "请解释一下面向对象编程的三大特性。",
                    "什么是多线程？如何处理线程安全问题？",
                    "请解释 HTTP 和 HTTPS 的区别。",
                    "什么是 RESTful API？它有哪些设计原则？",
                    "请解释一下数据库索引的原理。",
                    "什么是事务？ACID 是什么意思？",
                    "请解释一下 JVM 的内存模型。",
                    "什么是设计模式？请举例说明一个你常用的设计模式。",
                    "请解释一下 Git 的工作流程。"
            },
            {
                    "请深入解释 JVM 的垃圾回收机制。",
                    "请解释 Spring 的 IoC 和 AOP 原理。",
                    "什么是 CAP 定理？在分布式系统中如何取舍？",
                    "请解释 Redis 的持久化机制（RDB 和 AOF）。",
                    "请深入分析 MySQL 的 InnoDB 存储引擎。",
                    "什么是消息队列？如何保证消息不丢失？",
                    "请解释 TCP 三次握手和四次挥手的原理。",
                    "什么是微服务架构？它有哪些优缺点？",
                    "请解释 Docker 的 namespace 和 cgroups 原理。",
                    "如何设计一个高并发的秒杀系统？"
            },
            {
                    "请设计一个分布式锁的实现方案。",
                    "如何设计一个支持百万并发的系统架构？",
                    "请设计一个微服务网关的方案，考虑限流、鉴权、路由。",
                    "如何设计一个数据一致性方案（最终一致性）？",
                    "请设计一个分布式事务的解决方案。",
                    "如何设计一个可扩展的消息推送系统？",
                    "请设计一个监控告警系统的架构。",
                    "如何设计一个多租户 SaaS 系统的数据隔离方案？",
                    "请设计一个灰度发布的方案。",
                    "如何设计一个容灾和高可用方案？"
            }
    };

    public Flux<String> askQuestion(String resumeJson, String jd, String kbContext, int round, int questionIdx, Long userId) {
        String roundDesc = round >= 1 && round <= 3 ? ROUND_DESC[round] : "面试题";
        String truncatedResume = truncate(resumeJson);
        String truncatedJd = truncate(jd);

        String systemPrompt = "你是资深技术面试官。当前是第" + round + "轮-" + roundDesc +
                "，第" + (questionIdx + 1) + "题（共10题）。" +
                "基于以下信息提出一个有针对性的面试问题，只输出问题本身，不要输出其他内容。\n" +
                "简历信息：" + truncatedResume + "\n" +
                "职位JD：" + truncatedJd;
        if (kbContext != null && !kbContext.isEmpty()) {
            systemPrompt += "\n相关知识库参考：" + kbContext;
        }

        return modelRouter.client(TaskType.INTERVIEW, userId)
                .prompt()
                .system(systemPrompt)
                .user("请提出一个面试问题")
                .stream()
                .content()
                .timeout(java.time.Duration.ofSeconds(30))
                .doOnComplete(() -> usageLogService.log(userId, TaskType.INTERVIEW.getModel(), "INTERVIEW", null, null, 0))
                .onErrorResume(e -> {
                    log.warn("AI生成面试问题失败, 使用预设题库降级, round={}, idx={}", round, questionIdx, e);
                    String fallback = getFallbackQuestion(round, questionIdx);
                    return Flux.just(fallback);
                });
    }

    public Flux<String> evaluateAnswer(String question, String answer, String kbContext, Long userId) {
        String truncatedQuestion = truncate(question);
        String truncatedAnswer = truncate(answer);

        String systemPrompt = "你是资深技术面试官。请评估候选人的回答，给出评分(1-10)和详细反馈。" +
                "\n面试问题：" + truncatedQuestion;
        if (kbContext != null && !kbContext.isEmpty()) {
            systemPrompt += "\n相关知识库参考：" + kbContext;
        }

        return modelRouter.client(TaskType.INTERVIEW, userId)
                .prompt()
                .system(systemPrompt)
                .user("候选人回答：" + truncatedAnswer + "\n\n请给出评分和反馈")
                .stream()
                .content()
                .timeout(java.time.Duration.ofSeconds(30))
                .doOnComplete(() -> usageLogService.log(userId, TaskType.INTERVIEW.getModel(), "INTERVIEW", null, null, 0))
                .onErrorResume(e -> {
                    log.warn("AI评估回答失败, 使用默认反馈降级", e);
                    return Flux.just("评分：5/10\n反馈：AI评估服务暂时不可用，请参考相关知识库自行评估回答质量。");
                });
    }

    public InterviewReportSchema generateReport(String allMessagesJson, Long userId) {
        long start = System.currentTimeMillis();
        var responseSpec = modelRouter.client(TaskType.INTERVIEW, userId)
                .prompt()
                .system("你是资深技术面试官。候选人已完成3轮共30题的面试（基础题/原理题/架构题各10题）。" +
                        "请根据所有问答记录，给出综合评估。返回JSON格式，包含以下字段：" +
                        "totalScore(0-100整数总分), advice(综合改进建议，200字以内)")
                .user("面试问答记录：" + allMessagesJson)
                .call();

        InterviewReportSchema schema = responseSpec.entity(InterviewReportSchema.class);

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
        usageLogService.log(userId, TaskType.INTERVIEW_REPORT.getModel(), "INTERVIEW_REPORT",
                inputTokens, outputTokens, durationMs);

        return schema;
    }

    private String truncate(String text) {
        if (text == null) return "";
        if (text.length() <= MAX_CONTEXT_LENGTH) return text;
        return text.substring(0, MAX_CONTEXT_LENGTH) + "...(已截断)";
    }

    private String getFallbackQuestion(int round, int questionIdx) {
        if (round >= 1 && round <= 3 && questionIdx >= 0 && questionIdx < FALLBACK_QUESTIONS[round].length) {
            return FALLBACK_QUESTIONS[round][questionIdx];
        }
        return "请谈谈你对当前岗位的理解和自身优势。";
    }
}