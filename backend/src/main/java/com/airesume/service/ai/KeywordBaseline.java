package com.airesume.service.ai;

import com.airesume.domain.dto.ReportSchema;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class KeywordBaseline {
    private final ObjectMapper objectMapper;

    private static final List<String> COMMON_SKILLS = List.of(
            "Java", "Python", "Go", "C++", "JavaScript", "TypeScript",
            "Spring", "Spring Boot", "MyBatis", "Redis", "MySQL", "PostgreSQL",
            "Docker", "Kubernetes", "Linux", "Git", "MQ", "Kafka",
            "微服务", "分布式", "高并发", "架构", "算法", "数据结构",
            "HTML", "CSS", "Vue", "React", "Node.js", "RESTful",
            "CI/CD", "Jenkins", "ELK", "Prometheus", "Nginx"
    );

    public ReportSchema baseline(String parsedJson, String jd) {
        String resumeLower = parsedJson.toLowerCase();
        String jdLower = jd.toLowerCase();

        List<ReportSchema.SkillMatch> matrix = new ArrayList<>();
        List<String> highlights = new ArrayList<>();
        List<String> gaps = new ArrayList<>();

        for (String skill : COMMON_SKILLS) {
            boolean inResume = resumeLower.contains(skill.toLowerCase());
            boolean inJd = jdLower.contains(skill.toLowerCase());

            if (inJd) {
                ReportSchema.SkillMatch match = new ReportSchema.SkillMatch();
                match.setSkill(skill);
                match.setMatched(inResume);
                match.setResumeLevel(inResume ? "具备" : "未提及");
                match.setJdLevel("要求");
                matrix.add(match);

                if (inResume) {
                    highlights.add(skill + "：简历中具备该技能，JD中要求");
                } else {
                    gaps.add(skill + "：JD要求但简历未提及");
                }
            }
        }

        int matched = (int) matrix.stream().filter(ReportSchema.SkillMatch::getMatched).count();
        int total = matrix.size();
        int score = total > 0 ? (matched * 100 / total) : 0;

        ReportSchema schema = new ReportSchema();
        schema.setScore(score);
        schema.setMatrix(matrix);
        schema.setHighlights(highlights);
        schema.setGaps(gaps);
        return schema;
    }
}

/*设计说明：

        预定义 30 个常见技术技能关键词列表
        从 JD 中检测要求哪些技能，再检查简历中是否提及
        匹配率 = 匹配数 / JD要求总数 × 100，作为 score
        这是降级路径，只在 AI 调用失败时触发，保证用户永远能看到结果（哪怕粗糙）
        第11步的 ModelRouter 实现后，COMMON_SKILLS 可改为从配置中读取*/







