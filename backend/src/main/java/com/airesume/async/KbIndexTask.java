package com.airesume.async;

import com.airesume.domain.entity.KbChunk;
import com.airesume.domain.entity.KbDoc;
import com.airesume.mapper.KbChunkMapper;
import com.airesume.mapper.KbDocMapper;
import com.airesume.service.rag.DocSplitter;
import com.airesume.service.rag.KbVectors;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class KbIndexTask {
    private final KbDocMapper kbDocMapper;
    private final KbChunkMapper kbChunkMapper;
    private final DocSplitter splitter;
    private final KbVectors vectors;

    @Async("virtualTaskExecutor")
    public void index(Long docId, String text, Long userId) {
        KbDoc doc = kbDocMapper.selectById(docId);
        if (doc == null || !userId.equals(doc.getUserId()) || !"INDEXING".equals(doc.getStatus())) {
            return;
        }
        try {
            List<String> chunks = splitter.split(text, 500, 50);
            if (chunks.isEmpty()) {
                throw new IllegalArgumentException("知识库文档无可索引内容");
            }
            for (String chunk : chunks) {
                KbChunk c = new KbChunk();
                c.setDocId(docId);
                c.setUserId(userId);
                c.setContent(chunk);
                kbChunkMapper.insert(c);

                vectors.add(c);
            }
            doc.setChunkCount(chunks.size());
            doc.setStatus("DONE");
            kbDocMapper.updateById(doc);
        } catch (Exception e) {
            log.error("知识库文档向量化失败, docId={}", docId, e);
            cleanupChunks(docId, userId);
            doc.setChunkCount(0);
            doc.setStatus("FAILED");
            kbDocMapper.updateById(doc);
        }
    }

    private void cleanupChunks(Long docId, Long userId) {
        try {
            vectors.deleteForDocument(docId, userId);
            kbChunkMapper.delete(new LambdaQueryWrapper<KbChunk>()
                    .eq(KbChunk::getDocId, docId).eq(KbChunk::getUserId, userId));
        } catch (Exception e) {
            log.warn("清理失败的知识库分片, docId={}", docId, e);
        }
    }
}