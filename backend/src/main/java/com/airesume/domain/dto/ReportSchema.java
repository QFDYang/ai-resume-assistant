package com.airesume.domain.dto;

import lombok.Data;

import java.util.List;

@Data
public class ReportSchema {
    private Integer score;
    private List<SkillMatch> matrix;
    private List<String> highlights;
    private List<String> gaps;

    @Data
    public static class SkillMatch {
        private String skill;
        private Boolean matched;
        private String resumeLevel;
        private String jdLevel;
    }
}




/*
字段设计说明：

        score：0-100 总匹配分
        matrix：逐技能匹配矩阵，每项含技能名、是否匹配、简历中的水平、JD要求的水平
        highlights：匹配亮点（简历中满足 JD 要求的项）
        gaps：差距项（JD 要求但简历中没有或不达标的项）
        大模型返回的 JSON 会自动映射到这个类（Spring AI entity() 机制）*/
