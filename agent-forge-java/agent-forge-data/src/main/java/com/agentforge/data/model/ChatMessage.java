package com.agentforge.data.model;

import com.agentforge.common.model.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@TableName("chat_message")
public class ChatMessage extends BaseEntity {

    private String conversationId;

    private MessageRole role;

    private String content;

    private Integer tokenCount;

    private Long agentId;

    public enum MessageRole {
        USER,
        ASSISTANT,
        SYSTEM
    }
}
