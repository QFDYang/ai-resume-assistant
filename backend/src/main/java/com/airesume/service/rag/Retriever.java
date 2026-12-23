package com.airesume.service.rag;

import com.airesume.domain.entity.KbDoc;
import com.airesume.mapper.KbDocMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class Retriever {
    private final VectorStore vectorStore;
    private final KbDocMapper docs;

    public String retrieve(Long userId, String query, int topK) {
        try {
            SearchRequest req = SearchRequest.builder()
                    .query(query)
                    .topK(topK)
                    .filterExpression(new org.springframework.ai.vectorstore.filter.FilterExpressionBuilder()
                            .eq("userId", userId).build())
                    .build();
            List<Document> hits = vectorStore.similaritySearch(req);
            if (hits == null || hits.isEmpty()) {
                return "";
            }
            List<Long> candidateIds = hits.stream()
                    .filter(hit -> userId.equals(metadataId(hit, "userId")))
                    .map(hit -> metadataId(hit, "docId"))
                    .filter(Objects::nonNull).distinct().toList();
            if (candidateIds.isEmpty()) {
                return "";
            }
            var ready = docs.selectList(new LambdaQueryWrapper<KbDoc>()
                            .select(KbDoc::getId).in(KbDoc::getId, candidateIds)
                            .eq(KbDoc::getUserId, userId).eq(KbDoc::getStatus, "DONE"))
                    .stream().map(KbDoc::getId).collect(Collectors.toSet());
            return hits.stream()
                    .filter(hit -> userId.equals(metadataId(hit, "userId")))
                    .filter(hit -> ready.contains(metadataId(hit, "docId")))
                    .map(Document::getText)
                    .collect(Collectors.joining("\n---\n"));
        } catch (Exception e) {
            log.warn("RAG检索失败, 降级为空上下文, userId={}", userId, e);
            return "";
        }
    }

    private Long metadataId(Document hit, String key) {
        Object value = hit.getMetadata().get(key);
        if (value instanceof Long || value instanceof Integer) {
            return ((Number) value).longValue();
        }
        return null;
    }
}