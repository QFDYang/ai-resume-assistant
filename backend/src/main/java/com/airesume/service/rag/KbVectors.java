package com.airesume.service.rag;

import com.airesume.domain.entity.KbChunk;
import com.airesume.mapper.KbChunkMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import static java.nio.charset.StandardCharsets.UTF_8;

@Component
@RequiredArgsConstructor
public class KbVectors {
    private final KbChunkMapper chunks;
    private final VectorStore store;

    public void add(KbChunk chunk) {
        var metadata = Map.<String, Object>of("userId", chunk.getUserId(), "docId", chunk.getDocId());
        store.add(List.of(new Document(vectorId(chunk.getId()), chunk.getContent(), metadata)));
    }

    public void deleteForDocument(Long docId, Long userId) {
        List<String> ids = chunks.selectList(new LambdaQueryWrapper<KbChunk>()
                        .select(KbChunk::getId)
                        .eq(KbChunk::getDocId, docId)
                        .eq(KbChunk::getUserId, userId))
                .stream().map(chunk -> vectorId(chunk.getId())).toList();
        if (!ids.isEmpty()) {
            store.delete(ids);
        }
    }

    private String vectorId(Long chunkId) {
        return UUID.nameUUIDFromBytes(("airesume-kb-chunk:" + Objects.requireNonNull(chunkId))
                .getBytes(UTF_8)).toString();
    }
}
