package com.agentforge.data.controller;

import com.agentforge.common.result.Result;
import com.agentforge.data.model.ChatMessage;
import com.agentforge.data.service.ChatHistoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Chat History", description = "Chat message history API")
@RestController
@RequestMapping("/api/chat/history")
@RequiredArgsConstructor
public class ChatHistoryController {

    private final ChatHistoryService chatHistoryService;

    @Operation(summary = "Save a chat message")
    @PostMapping
    public Result<ChatMessage> saveMessage(@RequestBody ChatMessage message) {
        return Result.success(chatHistoryService.saveMessage(message));
    }

    @Operation(summary = "Get all messages in a conversation")
    @GetMapping("/conversation/{conversationId}")
    public Result<List<ChatMessage>> getConversation(@PathVariable String conversationId) {
        return Result.success(chatHistoryService.getConversation(conversationId));
    }

    @Operation(summary = "List all conversation IDs")
    @GetMapping("/conversations")
    public Result<List<String>> listConversations() {
        return Result.success(chatHistoryService.listConversations());
    }

    @Operation(summary = "Delete a conversation and all its messages")
    @DeleteMapping("/conversation/{conversationId}")
    public Result<Void> deleteConversation(@PathVariable String conversationId) {
        chatHistoryService.deleteConversation(conversationId);
        return Result.success();
    }
}
