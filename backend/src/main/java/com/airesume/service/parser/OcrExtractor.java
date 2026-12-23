package com.airesume.service.parser;

import lombok.extern.slf4j.Slf4j;
import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.file.Path;

@Slf4j
@Component
public class OcrExtractor {
    @Value("${app.tessdata-path:}")
    private String tessdataPath;

    public String extract(Path path) throws TesseractException {
        Tesseract tesseract = new Tesseract();
        tesseract.setLanguage("chi_sim+eng");
        if (tessdataPath != null && !tessdataPath.isBlank()) {
            tesseract.setDatapath(tessdataPath);
        }
        return tesseract.doOCR(path.toFile());
    }
}