package com.agentforge.knowledge.service;

import com.agentforge.knowledge.model.*;
import com.agentforge.knowledge.repository.*;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.tika.Tika;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Knowledge service — supports three search strategies:
 * 1. FAQ exact match (fastest, zero leak risk)
 * 2. BM25 keyword search (precise matching for error codes, log keywords)
 * 3. Vector semantic search (fuzzy/semantic matching)
 *
 * All results carry a permission level (PUBLIC/INTERNAL/SECRET) for output safety filtering.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KnowledgeService {

    private final KnowledgeBaseRepository knowledgeBaseRepository;
    private final DocumentRepository documentRepository;
    private final DocumentChunkRepository chunkRepository;
    private final FaqEntryRepository faqEntryRepository;
    private final Tika tika = new Tika();

    // ── Knowledge Base CRUD ────────────────────────────────────

    @Transactional
    public KnowledgeBase createKnowledgeBase(KnowledgeBase knowledgeBase) {
        knowledgeBase.setDocumentCount(0);
        knowledgeBase.setStatus("ACTIVE");
        knowledgeBaseRepository.insert(knowledgeBase);
        log.info("Created knowledge base: id={}, name={}", knowledgeBase.getId(), knowledgeBase.getName());
        return knowledgeBase;
    }

    public List<KnowledgeBase> listKnowledgeBases() {
        return knowledgeBaseRepository.selectList(null);
    }

    // ── Document Upload with Chunking ──────────────────────────

    @Transactional
    public Document uploadDocument(Long kbId, MultipartFile file) {
        KnowledgeBase kb = knowledgeBaseRepository.selectById(kbId);
        if (kb == null) {
            throw new IllegalArgumentException("Knowledge base not found: " + kbId);
        }

        Document document = Document.builder()
                .knowledgeBaseId(kbId)
                .fileName(file.getOriginalFilename())
                .fileType(file.getContentType())
                .fileSize(file.getSize())
                .status(DocumentStatus.UPLOADING)
                .build();
        documentRepository.insert(document);

        try {
            String content = tika.parseToString(file.getInputStream());
            document.setContent(content);

            // Chunk the document and store chunks with default INTERNAL permission
            List<DocumentChunk> chunks = chunkDocument(document.getId(), kbId, content);
            for (DocumentChunk chunk : chunks) {
                chunkRepository.insert(chunk);
            }
            document.setChunkCount(chunks.size());
            document.setStatus(DocumentStatus.READY);
            documentRepository.updateById(document);

            kb.setDocumentCount(kb.getDocumentCount() + 1);
            knowledgeBaseRepository.updateById(kb);

            log.info("Document uploaded: id={}, fileName={}, chunks={}",
                    document.getId(), document.getFileName(), chunks.size());
        } catch (Exception e) {
            document.setStatus(DocumentStatus.FAILED);
            documentRepository.updateById(document);
            log.error("Failed to process document: {}", file.getOriginalFilename(), e);
            throw new RuntimeException("Failed to process document: " + e.getMessage(), e);
        }

        return document;
    }

    @Transactional
    public void deleteDocument(Long docId) {
        Document document = documentRepository.selectById(docId);
        if (document == null) {
            throw new IllegalArgumentException("Document not found: " + docId);
        }
        // Delete associated chunks
        LambdaQueryWrapper<DocumentChunk> chunkWrapper = new LambdaQueryWrapper<DocumentChunk>()
                .eq(DocumentChunk::getDocumentId, docId);
        chunkRepository.delete(chunkWrapper);

        KnowledgeBase kb = knowledgeBaseRepository.selectById(document.getKnowledgeBaseId());
        if (kb != null) {
            kb.setDocumentCount(Math.max(0, kb.getDocumentCount() - 1));
            knowledgeBaseRepository.updateById(kb);
        }
        documentRepository.deleteById(docId);
        log.info("Deleted document and chunks: docId={}", docId);
    }

    // ── Chunk Permission Management ────────────────────────────

    @Transactional
    public void updateChunkPermission(Long chunkId, PermissionLevel permission) {
        DocumentChunk chunk = chunkRepository.selectById(chunkId);
        if (chunk == null) {
            throw new IllegalArgumentException("Chunk not found: " + chunkId);
        }
        chunk.setPermission(permission);
        chunkRepository.updateById(chunk);
        log.info("Updated chunk {} permission to {}", chunkId, permission);
    }

    @Transactional
    public void bulkUpdatePermission(Long documentId, PermissionLevel permission) {
        LambdaQueryWrapper<DocumentChunk> wrapper = new LambdaQueryWrapper<DocumentChunk>()
                .eq(DocumentChunk::getDocumentId, documentId);
        DocumentChunk update = new DocumentChunk();
        update.setPermission(permission);
        chunkRepository.update(update, wrapper);
        log.info("Bulk updated document {} chunks to permission {}", documentId, permission);
    }

    // ── FAQ Management ─────────────────────────────────────────

    @Transactional
    public FaqEntry createFaq(FaqEntry faq) {
        faq.setHitCount(0);
        faq.setStatus("ACTIVE");
        faqEntryRepository.insert(faq);
        return faq;
    }

    public List<FaqEntry> listFaqs(Long kbId) {
        LambdaQueryWrapper<FaqEntry> wrapper = new LambdaQueryWrapper<FaqEntry>()
                .eq(kbId != null, FaqEntry::getKnowledgeBaseId, kbId)
                .eq(FaqEntry::getStatus, "ACTIVE")
                .orderByAsc(FaqEntry::getSortOrder);
        return faqEntryRepository.selectList(wrapper);
    }

    public List<Map<String, Object>> searchFaq(String query, int topK) {
        List<FaqEntry> faqs = faqEntryRepository.searchByKeyword(query, topK);
        List<Map<String, Object>> results = new ArrayList<>();
        for (FaqEntry faq : faqs) {
            // Increment hit count
            faq.setHitCount(faq.getHitCount() + 1);
            faqEntryRepository.updateById(faq);

            Map<String, Object> item = new HashMap<>();
            item.put("id", faq.getId());
            item.put("question", faq.getQuestion());
            item.put("answer", faq.getAnswer());
            item.put("score", 1.0);  // FAQ matches are always high confidence
            results.add(item);
        }
        return results;
    }

    @Transactional
    public void deleteFaq(Long faqId) {
        faqEntryRepository.deleteById(faqId);
    }

    // ── Multi-Strategy Search ──────────────────────────────────

    /**
     * Unified search endpoint supporting three modes:
     * - mode=faq:    FAQ exact match
     * - mode=bm25:   Full-text keyword search (PostgreSQL tsvector)
     * - mode=vector: Semantic search (fallback to content match for now)
     * - mode=hybrid: Combined BM25 + vector with RRF fusion
     */
    public List<Map<String, Object>> search(String query, Long kbId, int topK, String mode) {
        return switch (mode) {
            case "bm25" -> searchBm25(query, kbId, topK);
            case "vector" -> searchVector(query, kbId, topK);
            case "hybrid" -> searchHybrid(query, kbId, topK);
            default -> searchVector(query, kbId, topK);
        };
    }

    private List<Map<String, Object>> searchBm25(String query, Long kbId, int topK) {
        List<DocumentChunk> chunks = chunkRepository.searchByBm25(query, kbId, topK);
        return chunks.stream().map(this::chunkToResult).collect(Collectors.toList());
    }

    private List<Map<String, Object>> searchVector(String query, Long kbId, int topK) {
        // MVP: use content contains as vector search placeholder
        // In production, replace with pgvector cosine similarity query
        LambdaQueryWrapper<DocumentChunk> wrapper = new LambdaQueryWrapper<DocumentChunk>()
                .eq(DocumentChunk::getDeleted, 0)
                .eq(kbId != null, DocumentChunk::getKnowledgeBaseId, kbId)
                .like(DocumentChunk::getContent, query)
                .last("LIMIT " + topK);
        List<DocumentChunk> chunks = chunkRepository.selectList(wrapper);
        return chunks.stream().map(this::chunkToResult).collect(Collectors.toList());
    }

    private List<Map<String, Object>> searchHybrid(String query, Long kbId, int topK) {
        // Reciprocal Rank Fusion (RRF) of BM25 + vector results
        List<Map<String, Object>> bm25Results = searchBm25(query, kbId, topK * 2);
        List<Map<String, Object>> vectorResults = searchVector(query, kbId, topK * 2);

        Map<String, Map<String, Object>> merged = new LinkedHashMap<>();
        double k = 60.0; // RRF constant

        for (int i = 0; i < bm25Results.size(); i++) {
            String key = String.valueOf(bm25Results.get(i).get("chunkId"));
            double rrfScore = 1.0 / (k + i + 1);
            Map<String, Object> item = new HashMap<>(bm25Results.get(i));
            item.put("score", rrfScore);
            merged.put(key, item);
        }

        for (int i = 0; i < vectorResults.size(); i++) {
            String key = String.valueOf(vectorResults.get(i).get("chunkId"));
            double rrfScore = 1.0 / (k + i + 1);
            if (merged.containsKey(key)) {
                Map<String, Object> existing = merged.get(key);
                existing.put("score", (double) existing.get("score") + rrfScore);
            } else {
                Map<String, Object> item = new HashMap<>(vectorResults.get(i));
                item.put("score", rrfScore);
                merged.put(key, item);
            }
        }

        return merged.values().stream()
                .sorted((a, b) -> Double.compare((double) b.get("score"), (double) a.get("score")))
                .limit(topK)
                .collect(Collectors.toList());
    }

    // ── Helpers ────────────────────────────────────────────────

    private Map<String, Object> chunkToResult(DocumentChunk chunk) {
        Map<String, Object> result = new HashMap<>();
        result.put("chunkId", chunk.getId());
        result.put("content", chunk.getContent());
        result.put("sectionTitle", chunk.getSectionTitle());
        result.put("permission", chunk.getPermission().name());
        result.put("source", "wiki:" + chunk.getSectionTitle());
        result.put("score", 0.9);  // Placeholder score
        return result;
    }


    // ── Chunk Listing ─────────────────────────────────────────

    public List<DocumentChunk> listChunksByDocument(Long docId) {
        LambdaQueryWrapper<DocumentChunk> wrapper = new LambdaQueryWrapper<DocumentChunk>()
                .eq(DocumentChunk::getDocumentId, docId)
                .eq(DocumentChunk::getDeleted, 0)
                .orderByAsc(DocumentChunk::getChunkIndex);
        return chunkRepository.selectList(wrapper);
    }

    private List<DocumentChunk> chunkDocument(Long docId, Long kbId, String content) {
        List<DocumentChunk> chunks = new ArrayList<>();
        int chunkSize = 500;
        int overlap = 50;

        for (int i = 0; i < content.length(); i += chunkSize - overlap) {
            int end = Math.min(i + chunkSize, content.length());
            String chunkContent = content.substring(i, end);

            DocumentChunk chunk = DocumentChunk.builder()
                    .documentId(docId)
                    .knowledgeBaseId(kbId)
                    .content(chunkContent)
                    .chunkIndex(chunks.size())
                    .permission(PermissionLevel.INTERNAL)  // Default: must rewrite before output
                    .build();
            chunks.add(chunk);
        }

        return chunks;
    }
}

