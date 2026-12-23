package com.airesume.controller;

import com.airesume.async.KbIndexTask;
import com.airesume.common.BizException;
import com.airesume.common.R;
import com.airesume.domain.entity.KbDoc;
import com.airesume.mapper.KbDocMapper;
import com.airesume.security.CurrentUserId;
import com.airesume.service.parser.DocxExtractor;
import com.airesume.service.parser.PdfExtractor;
import com.airesume.service.rag.KbVectors;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.RejectedExecutionException;

import static java.nio.charset.StandardCharsets.UTF_8;

@Slf4j
@RestController
@RequestMapping("/api/kb")
@RequiredArgsConstructor
public class KbController {
    private final KbDocMapper kbDocMapper;
    private final PdfExtractor pdfExtractor;
    private final DocxExtractor docxExtractor;
    private final KbIndexTask kbIndexTask;
    private final KbVectors vectors;

    @PostMapping("/docs")
    public R<?> upload(@RequestParam MultipartFile file,
                       @CurrentUserId Long uid) throws IOException {
        if (file.isEmpty()) {
            throw new BizException(422, "文件不能为空");
        }

        String filename = file.getOriginalFilename();
        if (filename == null) {
            throw new BizException(422, "文件名不能为空");
        }

        String lowerName = filename.toLowerCase();
        String text;
        Path tempFile = null;
        try {
            if (lowerName.endsWith(".pdf")) {
                tempFile = Files.createTempFile("kb_", "_" + filename.replaceAll("[^a-zA-Z0-9.\\-_]", "_"));
                file.transferTo(tempFile.toFile());
                text = pdfExtractor.extract(tempFile);
            } else if (lowerName.endsWith(".docx")) {
                tempFile = Files.createTempFile("kb_", "_" + filename.replaceAll("[^a-zA-Z0-9.\\-_]", "_"));
                file.transferTo(tempFile.toFile());
                text = docxExtractor.extract(tempFile);
            } else if (lowerName.endsWith(".txt") || lowerName.endsWith(".md")) {
                text = new String(file.getBytes(), UTF_8);
            } else {
                throw new BizException(422, "仅支持 PDF、DOCX、TXT、MD 格式");
            }
        } finally {
            if (tempFile != null) {
                Files.deleteIfExists(tempFile);
            }
        }

        if (text.isBlank()) {
            throw new BizException(422, "文档没有可索引的文本");
        }

        KbDoc doc = new KbDoc();
        doc.setUserId(uid);
        doc.setFilename(filename);
        doc.setStatus("INDEXING");
        kbDocMapper.insert(doc);

        try {
            kbIndexTask.index(doc.getId(), text, uid);
        } catch (RejectedExecutionException e) {
            doc.setStatus("FAILED");
            kbDocMapper.updateById(doc);
            throw new BizException(503, "知识库索引队列繁忙，请稍后重试");
        }

        return R.ok(doc.getId());
    }

    @GetMapping("/docs")
    public R<?> list(@CurrentUserId Long uid) {
        return R.ok(kbDocMapper.selectList(
                new LambdaQueryWrapper<KbDoc>().eq(KbDoc::getUserId, uid)));
    }

    @GetMapping("/docs/{id}")
    public R<?> get(@PathVariable Long id, @CurrentUserId Long uid) {
        KbDoc doc = kbDocMapper.selectById(id);
        if (doc == null || !doc.getUserId().equals(uid)) {
            throw new BizException(404, "文档不存在");
        }
        return R.ok(doc);
    }

    @DeleteMapping("/docs/{id}")
    public R<?> delete(@PathVariable Long id, @CurrentUserId Long uid) {
        KbDoc doc = kbDocMapper.selectById(id);
        if (doc == null || !doc.getUserId().equals(uid)) {
            throw new BizException(404, "文档不存在");
        }

        if ("INDEXING".equals(doc.getStatus())) {
            throw new BizException(409, "文档正在索引，请在索引结束后删除");
        }

        try {
            vectors.deleteForDocument(id, uid);
        } catch (Exception e) {
            log.warn("删除知识库向量失败，保留文档以便重试, docId={}", id, e);
            throw new BizException(503, "知识库向量暂未删除，请稍后重试");
        }

        // 关系库通过外键级联删除分片；向量清理成功后才移除父记录。
        kbDocMapper.deleteById(id);
        return R.ok();
    }
}