package com.airesume.service;

import com.airesume.service.parser.DocxExtractor;
import com.airesume.service.parser.PdfExtractor;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ResumeDocumentDemoTest {
    private static final String SAMPLE = "Demo Candidate built a Spring Boot API and used Redis to cache job listings.";

    @TempDir Path files;

    @Test
    void extractsTextFromSyntheticPdf() throws Exception {
        Path file = files.resolve("demo-resume.pdf");
        try (var document = new PDDocument()) {
            var page = new PDPage();
            document.addPage(page);
            try (var content = new PDPageContentStream(document, page)) {
                content.beginText();
                content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11);
                content.newLineAtOffset(45, 700);
                content.showText(SAMPLE);
                content.endText();
            }
            document.save(file.toFile());
        }
        assertTrue(new PdfExtractor().extract(file).contains(SAMPLE));
    }

    @Test
    void extractsTextFromSyntheticDocx() throws Exception {
        Path file = files.resolve("demo-resume.docx");
        try (var document = new XWPFDocument(); var stream = Files.newOutputStream(file)) {
            document.createParagraph().createRun().setText(SAMPLE);
            document.write(stream);
        }
        assertTrue(new DocxExtractor().extract(file).contains(SAMPLE));
    }
}
