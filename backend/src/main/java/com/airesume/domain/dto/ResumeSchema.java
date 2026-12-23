
package com.airesume.domain.dto;

import lombok.Data;

import java.util.List;

@Data
public class ResumeSchema {
    private String name;
    private String phone;
    private String email;
    private String summary;
    private List<String> skills;
    private List<WorkExperience> workExperience;
    private List<Education> education;
    private List<String> projects;

    @Data
    public static class WorkExperience {
        private String company;
        private String position;
        private String startDate;
        private String endDate;
        private String description;
    }

    @Data
    public static class Education {
        private String school;
        private String degree;
        private String major;
        private String startDate;
        private String endDate;
    }
}