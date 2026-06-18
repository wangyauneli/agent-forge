package com.agentforge.data.service;

import com.agentforge.data.model.ChatMessage;
import com.agentforge.data.repository.ChatMessageRepository;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ChatHistoryService {

    private final ChatMessageRepository chatMessageRepository;

    public ChatMessage saveMessage(ChatMessage message) {
        chatMessageRepository.insert(message);
        return message;
    }

    public List<ChatMessage> getConversation(String conversationId) {
        return chatMessageRepository.selectList(
                new LambdaQueryWrapper<ChatMessage>()
                        .eq(ChatMessage::getConversationId, conversationId)
                        .orderByAsc(ChatMessage::getCreateTime));
    }

    public List<String> listConversations() {
        List<ChatMessage> all = chatMessageRepository.selectList(null);
        return all.stream()
                .map(ChatMessage::getConversationId)
                .distinct()
                .collect(Collectors.toList());
    }

    public void deleteConversation(String conversationId) {
        chatMessageRepository.delete(
                new LambdaQueryWrapper<ChatMessage>()
                        .eq(ChatMessage::getConversationId, conversationId));
    }
}
