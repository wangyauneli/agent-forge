package com.agentforge.toolbase.controller;

import com.agentforge.toolbase.model.SearchRequest;
import com.agentforge.toolbase.model.SearchResult;
import com.agentforge.toolbase.service.ToolBaseService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/mcp/tools/base")
@RequiredArgsConstructor
public class ToolBaseController {

    private final ToolBaseService toolBaseService;

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        Map<String, String> response = new HashMap<>();
        response.put("status", "UP");
        response.put("service", "agent-forge-tool-base");
        return ResponseEntity.ok(response);
    }

    @PostMapping("/search")
    public ResponseEntity<List<SearchResult>> search(@RequestBody SearchRequest request) {
        List<SearchResult> results = toolBaseService.search(request);
        return ResponseEntity.ok(results);
    }
}
