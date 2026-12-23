package com.airesume.service;

import com.airesume.domain.dto.ReportSchema;
import com.airesume.service.ai.KeywordBaseline;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AssessmentEvaluationTest {
    private final ObjectMapper json = new ObjectMapper();

    record Sample(String id, String resume, String jd, Map<String, String> evidence) {}
    record Metrics(int hit, int missed, int unsupported, int correctNegative, int covered, int extraPositive) {
        Metrics plus(Metrics other) {
            return new Metrics(hit + other.hit, missed + other.missed, unsupported + other.unsupported,
                    correctNegative + other.correctNegative, covered + other.covered,
                    extraPositive + other.extraPositive);
        }
    }

    @Test
    void evaluatesBaselineAndOptionallyComparesImportedReports() throws Exception {
        List<Sample> samples;
        try (var resource = getClass().getResourceAsStream("/assessment-eval-cases.json")) {
            samples = json.readValue(resource, new TypeReference<>() {});
        }
        assertTrue(samples.size() >= 5);
        assertEquals(samples.size(), samples.stream().map(Sample::id).distinct().count());
        for (Sample sample : samples) {
            assertFalse(sample.evidence().isEmpty());
            sample.evidence().values().forEach(e -> assertTrue(e.isBlank() || sample.resume().contains(e)));
        }

        String modelFile = System.getProperty("evaluation.modelReports");
        Map<String, ReportSchema> model = modelFile == null ? Map.of()
                : json.readValue(Path.of(modelFile).toFile(), new TypeReference<>() {});
        assertTrue(samples.stream().map(Sample::id).toList().containsAll(model.keySet()), "unknown sample ID");
        if (modelFile != null) assertFalse(model.isEmpty(), "no model report supplied");

        var baseline = new KeywordBaseline(json);
        Metrics fullBaseline = new Metrics(0, 0, 0, 0, 0, 0);
        Metrics pairedBaseline = fullBaseline;
        Metrics pairedModel = fullBaseline;
        for (Sample sample : samples) {
            var input = json.writeValueAsString(Map.of("summary", sample.resume()));
            Metrics score = score(sample.evidence(), baseline.baseline(input, sample.jd()));
            fullBaseline = fullBaseline.plus(score);
            System.out.printf("%s baseline %s%n", sample.id(), score);
            if (model.containsKey(sample.id())) {
                Metrics measured = score(sample.evidence(), model.get(sample.id()));
                pairedBaseline = pairedBaseline.plus(score);
                pairedModel = pairedModel.plus(measured);
                System.out.printf("%s imported-model %s%n", sample.id(), measured);
            }
        }
        System.out.printf("baseline [%d/%d cases]: %s%n", samples.size(), samples.size(), fullBaseline);
        if (model.isEmpty()) {
            System.out.println("No model reports provided; no model comparison was run.");
        } else {
            System.out.printf("paired [%d/%d cases] baseline: %s; imported-model: %s%n",
                    model.size(), samples.size(), pairedBaseline, pairedModel);
        }
    }

    @Test
    void distinguishesMissingUnsupportedAndOutOfScopeClaims() {
        var report = new ReportSchema();
        report.setMatrix(List.of(skill("Postgres", true), skill("Kafka", true), skill("Go", true)));
        assertEquals(new Metrics(1, 1, 1, 0, 2, 1),
                score(Map.of("PostgreSQL", "used this database", "Docker", "packaged app", "Kafka", ""), report));
        report.setMatrix(List.of(skill("Postgres", true), skill("PostgreSQL", false)));
        assertThrows(IllegalArgumentException.class, () -> score(Map.of("PostgreSQL", "used it"), report));
    }

    private Metrics score(Map<String, String> evidence, ReportSchema report) {
        if (report == null || report.getMatrix() == null) throw new IllegalArgumentException("missing matrix");
        Map<String, Boolean> claimed = new HashMap<>();
        for (var row : report.getMatrix()) {
            if (row == null || row.getSkill() == null || row.getSkill().isBlank() || row.getMatched() == null) {
                throw new IllegalArgumentException("invalid matrix row");
            }
            Boolean previous = claimed.putIfAbsent(normalize(row.getSkill()), row.getMatched());
            if (previous != null && !previous.equals(row.getMatched())) {
                throw new IllegalArgumentException("conflicting skill claims");
            }
        }
        var labels = new HashMap<String, Boolean>();
        evidence.forEach((skill, quote) -> labels.put(normalize(skill), !quote.isBlank()));
        int hit = 0, missed = 0, unsupported = 0, correctNegative = 0, covered = 0, extraPositive = 0;
        for (var entry : labels.entrySet()) {
            boolean expected = entry.getValue();
            Boolean value = claimed.get(entry.getKey());
            if (value != null) covered++;
            if (Boolean.TRUE.equals(value)) {
                if (expected) hit++; else unsupported++;
            } else if (expected) {
                missed++;
            } else if (Boolean.FALSE.equals(value)) {
                correctNegative++;
            }
        }
        for (var entry : claimed.entrySet()) {
            if (entry.getValue() && !labels.containsKey(entry.getKey())) extraPositive++;
        }
        return new Metrics(hit, missed, unsupported, correctNegative, covered, extraPositive);
    }

    private String normalize(String skill) {
        String key = skill.strip().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
        return "postgres".equals(key) ? "postgresql" : key;
    }

    private ReportSchema.SkillMatch skill(String name, boolean matched) {
        var skill = new ReportSchema.SkillMatch();
        skill.setSkill(name);
        skill.setMatched(matched);
        return skill;
    }
}
