package com.agentforge.toolbase.service;

import com.agentforge.toolbase.model.SearchRequest;
import com.agentforge.toolbase.model.SearchResult;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class ToolBaseService {

    public List<SearchResult> search(SearchRequest request) {
        List<SearchResult> results = new ArrayList<>();
        String query = request.getQuery();

        results.add(SearchResult.builder()
                .title("Result 1 for: " + query)
                .url("https://example.com/result/1")
                .snippet("This is a mock search result related to \"" + query + "\".")
                .score(0.95)
                .build());

        results.add(SearchResult.builder()
                .title("Result 2 for: " + query)
                .url("https://example.com/result/2")
                .snippet("Another relevant document about \"" + query + "\" found in the index.")
                .score(0.87)
                .build());

        results.add(SearchResult.builder()
                .title("Result 3 for: " + query)
                .url("https://example.com/result/3")
                .snippet("A supplementary resource discussing \"" + query + "\" in detail.")
                .score(0.72)
                .build());

        return results;
    }
}
