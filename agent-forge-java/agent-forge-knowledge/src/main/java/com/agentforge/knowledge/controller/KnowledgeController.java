package com.agentforge.knowledge.controller;

import com.agentforge.knowledge.model.*;
import com.agentforge.knowledge.model.DocumentChunk;
import com.agentforge.knowledge.service.KnowledgeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/knowledge")
@RequiredArgsConstructor
public class KnowledgeController {

    private final KnowledgeService knowledgeService;

    // ── Knowledge Base ─────────────────────────────────────────

    @PostMapping("/bases")
    public ResponseEntity<KnowledgeBase> createKnowledgeBase(@RequestBody KnowledgeBase knowledgeBase) {
        return ResponseEntity.ok(knowledgeService.createKnowledgeBase(knowledgeBase));
    }

    @GetMapping("/bases")
    public ResponseEntity<List<KnowledgeBase>> listKnowledgeBases() {
        return ResponseEntity.ok(knowledgeService.listKnowledgeBases());
    }

    // ── Document Upload ────────────────────────────────────────

    @PostMapping(value = "/bases/{kbId}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Document> uploadDocument(
            @PathVariable Long kbId,
            @RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(knowledgeService.uploadDocument(kbId, file));
    }

    @DeleteMapping("/documents/{docId}")
    public ResponseEntity<Map<String, String>> deleteDocument(@PathVariable Long docId) {
        knowledgeService.deleteDocument(docId);
        return ResponseEntity.ok(Map.of("status", "deleted", "documentId", String.valueOf(docId)));
    }

    // ── Chunk Permission Management ────────────────────────────

    @PutMapping("/chunks/{chunkId}/permission")
    public ResponseEntity<Map<String, String>> updateChunkPermission(
            @PathVariable Long chunkId,
            @RequestParam PermissionLevel permission) {
        knowledgeService.updateChunkPermission(chunkId, permission);
        return ResponseEntity.ok(Map.of("status", "updated", "permission", permission.name()));
    }

    @PutMapping("/documents/{docId}/permission")
    public ResponseEntity<Map<String, String>> bulkUpdatePermission(
            @PathVariable Long docId,
            @RequestParam PermissionLevel permission) {
        knowledgeService.bulkUpdatePermission(docId, permission);
        return ResponseEntity.ok(Map.of("status", "updated", "permission", permission.name()));
    }

    // ── FAQ ────────────────────────────────────────────────────

    @PostMapping("/faq")
    public ResponseEntity<FaqEntry> createFaq(@RequestBody FaqEntry faq) {
        return ResponseEntity.ok(knowledgeService.createFaq(faq));
    }

    @GetMapping("/faq")
    public ResponseEntity<List<FaqEntry>> listFaqs(@RequestParam(required = false) Long kbId) {
        return ResponseEntity.ok(knowledgeService.listFaqs(kbId));
    }

    @GetMapping("/faq/search")
    public ResponseEntity<Map<String, Object>> searchFaq(
            @RequestParam String query,
            @RequestParam(defaultValue = "3") int topK) {
        List<Map<String, Object>> results = knowledgeService.searchFaq(query, topK);
        return ResponseEntity.ok(Map.of("data", results));
    }

    @DeleteMapping("/faq/{faqId}")
    public ResponseEntity<Map<String, String>> deleteFaq(@PathVariable Long faqId) {
        knowledgeService.deleteFaq(faqId);
        return ResponseEntity.ok(Map.of("status", "deleted"));
    }

    // ── Multi-Strategy Search ──────────────────────────────────

    @GetMapping("/search")
    public ResponseEntity<Map<String, Object>> search(
            @RequestParam String query,
            @RequestParam(required = false) Long kbId,
            @RequestParam(defaultValue = "5") int topK,
            @RequestParam(defaultValue = "vector") String mode) {
        List<Map<String, Object>> results = knowledgeService.search(query, kbId, topK, mode);
        return ResponseEntity.ok(Map.of("data", results));
    }

    // ── Document Chunks ───────────────────────────────────────

    @GetMapping("/documents/{docId}/chunks")
    public ResponseEntity<Map<String, Object>> listChunks(@PathVariable Long docId) {
        List<DocumentChunk> chunks = knowledgeService.listChunksByDocument(docId);
        return ResponseEntity.ok(Map.of("data", chunks));
    }
}


