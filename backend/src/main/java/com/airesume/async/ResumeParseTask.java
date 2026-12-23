package com.airesume.async;

import com.airesume.common.BizException;
import com.airesume.domain.dto.ResumeSchema;
import com.airesume.domain.entity.Resume;
import com.airesume.mapper.ResumeMapper;
import com.airesume.service.NotificationService;
import com.airesume.service.ai.ResumeExtractor;
import com.airesume.service.parser.DocxExtractor;
import com.airesume.service.parser.OcrExtractor;
import com.airesume.service.parser.PdfExtractor;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.nio.file.Path;

@Slf4j
@Component
@RequiredArgsConstructor
public class ResumeParseTask {
    private final ResumeMapper resumeMapper;
    private final PdfExtractor pdfExtractor;
    private final DocxExtractor docxExtractor;
    private final OcrExtractor ocrExtractor;
    private final ResumeExtractor resumeExtractor;
    private final ObjectMapper objectMapper;
    private final NotificationService notificationService;

    @Async("virtualTaskExecutor")
    public void parse(Long resumeId) {
        Resume resume = resumeMapper.selectById(resumeId);
        if (resume == null) {
            log.error("简历不存在, resumeId={}", resumeId);
            return;
        }
        resume.setParseStatus("PARSING");
        resumeMapper.updateById(resume);

        try {
            Path path = Path.of(resume.getFilePath());
            String text;

            String filename = resume.getFilename().toLowerCase();
            if (filename.endsWith(".pdf")) {
                text = pdfExtractor.extract(path);
                if (text.strip().length() < 50) {
                    text = ocrExtractor.extract(path);
                }
            } else if (filename.endsWith(".docx")) {
                text = docxExtractor.extract(path);
            } else {
                throw new BizException(422, "不支持的文件格式");
            }

            resume.setRawText(text);

            try {
                ResumeSchema schema = resumeExtractor.extract(text, resume.getUserId());
                resume.setParsedJson(objectMapper.writeValueAsString(schema));
                resume.setParseStatus("DONE");
            } catch (Exception aiEx) {
                log.warn("AI结构化抽取失败, 降级存储原始文本, resumeId={}", resumeId, aiEx);
                ResumeSchema fallback = new ResumeSchema();
                fallback.setName("");
                fallback.setSummary("AI结构化解析失败，仅保留原始文本");
                resume.setParsedJson(objectMapper.writeValueAsString(fallback));
                resume.setParseStatus("DONE");
                resume.setParseError("AI结构化解析失败: " + aiEx.getMessage());
            }
        } catch (Exception e) {
            log.error("简历解析失败, resumeId={}", resumeId, e);
            resume.setParseStatus("FAILED");
            resume.setParseError(e.getMessage());
        }
        resumeMapper.updateById(resume);

        if ("DONE".equals(resume.getParseStatus())) {
            notificationService.notify(resume.getUserId(), "RESUME_PARSED",
                    "简历解析完成", "简历「" + resume.getFilename() + "」已解析完成，点击查看详情");
        } else if ("FAILED".equals(resume.getParseStatus())) {
            notificationService.notify(resume.getUserId(), "RESUME_FAILED",
                    "简历解析失败", "简历「" + resume.getFilename() + "」解析失败：" + resume.getParseError());
        }
    }
}