package com.airesume.service;

import com.airesume.async.KbIndexTask;
import com.airesume.common.BizException;
import com.airesume.controller.KbController;
import com.airesume.domain.entity.KbChunk;
import com.airesume.domain.entity.KbDoc;
import com.airesume.mapper.KbChunkMapper;
import com.airesume.mapper.KbDocMapper;
import com.airesume.service.parser.DocxExtractor;
import com.airesume.service.parser.PdfExtractor;
import com.airesume.service.rag.DocSplitter;
import com.airesume.service.rag.KbVectors;
import com.airesume.service.rag.Retriever;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class KnowledgeBaseFlowTest {
    private final KbDocMapper docs = mock(KbDocMapper.class);
    private final KbChunkMapper chunks = mock(KbChunkMapper.class);
    private final VectorStore store = mock(VectorStore.class);
    private final DocSplitter splitter = mock(DocSplitter.class);
    private final KbVectors vectors = new KbVectors(chunks, store);
    private final KbIndexTask task = new KbIndexTask(docs, chunks, splitter, vectors);
    private final Retriever retriever = new Retriever(store, docs);
    private final KbController controller = new KbController(docs, new PdfExtractor(), new DocxExtractor(), task, vectors);

    @BeforeAll
    static void initializeMapperMetadata() {
        var configuration = new MybatisConfiguration();
        configuration.addMapper(KbDocMapper.class);
        configuration.addMapper(KbChunkMapper.class);
    }

    @Test
    void reusesTheSameValidUuidForIndexAndDelete() {
        var kb = document(7L, 2L, "INDEXING");
        var persisted = stubIndex(kb, List.of("Redis demo marker"));
        var index = new ArrayList<Document>();
        doAnswer(invocation -> {
            List<Document> toAdd = invocation.getArgument(0);
            Document vector = toAdd.getFirst();
            assertEquals(vector.getId(), UUID.fromString(vector.getId()).toString());
            assertEquals(2L, vector.getMetadata().get("userId"));
            assertEquals(7L, vector.getMetadata().get("docId"));
            index.add(vector);
            return null;
        }).when(store).add(anyList());
        doAnswer(invocation -> {
            List<String> ids = invocation.getArgument(0);
            assertEquals(List.of(index.getFirst().getId()), ids);
            index.removeIf(vector -> ids.contains(vector.getId()));
            return null;
        }).when(store).delete(anyList());
        when(chunks.selectList(any())).thenReturn(persisted);
        when(store.similaritySearch(any(SearchRequest.class))).thenAnswer(invocation -> List.copyOf(index));
        when(docs.selectList(any())).thenReturn(List.of(kb));

        task.index(7L, "synthetic", 2L);
        assertEquals("DONE", kb.getStatus());
        assertEquals("Redis demo marker", retriever.retrieve(2L, "Redis", 3));
        controller.delete(7L, 2L);
        assertEquals("", retriever.retrieve(2L, "Redis", 3));
        var order = inOrder(store, docs);
        order.verify(store).delete(anyList());
        order.verify(docs).deleteById(7L);
    }

    @Test
    void compensatesPartiallyWrittenIndex() {
        var kb = document(7L, 2L, "INDEXING");
        var persisted = stubIndex(kb, List.of("first", "second"));
        when(chunks.selectList(any())).thenReturn(persisted);
        doNothing().doThrow(new IllegalStateException("embedding unavailable")).when(store).add(anyList());

        task.index(7L, "synthetic", 2L);

        assertEquals("FAILED", kb.getStatus());
        var order = inOrder(store, chunks);
        order.verify(store).delete(argThat((List<String> ids) -> ids.size() == 2));
        order.verify(chunks).delete(any());
    }

    @Test
    void retainsCleanupKeysWhenVectorDeletionFails() {
        var kb = document(7L, 2L, "INDEXING");
        var persisted = stubIndex(kb, List.of("first"));
        when(chunks.selectList(any())).thenReturn(persisted);
        doThrow(new IllegalStateException("vector store unavailable")).when(store).add(anyList());
        doThrow(new IllegalStateException("vector store unavailable")).when(store).delete(anyList());

        task.index(7L, "synthetic", 2L);
        assertEquals("FAILED", kb.getStatus());
        assertEquals(503, assertThrows(BizException.class, () -> controller.delete(7L, 2L)).getCode());
        verify(chunks, never()).delete(any());
        verify(docs, never()).deleteById(7L);
    }

    @Test
    void filtersForeignFailedAndMissingDocumentsEvenIfReturnedBySearch() {
        when(store.similaritySearch(any(SearchRequest.class))).thenReturn(List.of(
                hit("ready", 2L, 7L), hit("failed", 2L, 8L), hit("foreign", 3L, 7L), hit("orphan", 2L, 9L)));
        when(docs.selectList(any())).thenReturn(List.of(document(7L, 2L, "DONE")));

        assertEquals("ready", retriever.retrieve(2L, "demo", 4));
    }

    @Test
    void blocksDirectDeletionWhileIndexing() {
        when(docs.selectById(7L)).thenReturn(document(7L, 2L, "INDEXING"));
        assertEquals(409, assertThrows(BizException.class, () -> controller.delete(7L, 2L)).getCode());
        verifyNoInteractions(chunks, store);
    }

    private List<KbChunk> stubIndex(KbDoc doc, List<String> text) {
        when(docs.selectById(doc.getId())).thenReturn(doc);
        when(splitter.split("synthetic", 500, 50)).thenReturn(text);
        var persisted = new ArrayList<KbChunk>();
        when(chunks.insert(any(KbChunk.class))).thenAnswer(invocation -> {
            KbChunk chunk = invocation.getArgument(0);
            chunk.setId(50L + persisted.size());
            persisted.add(chunk);
            return 1;
        });
        return persisted;
    }

    private KbDoc document(Long id, Long userId, String status) {
        var doc = new KbDoc();
        doc.setId(id);
        doc.setUserId(userId);
        doc.setStatus(status);
        return doc;
    }

    private Document hit(String text, long userId, long docId) {
        return new Document(text, Map.of("userId", userId, "docId", docId));
    }
}
