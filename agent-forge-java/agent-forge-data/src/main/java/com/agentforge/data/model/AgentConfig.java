package com.agentforge.data.model;

import com.agentforge.common.model.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@TableName("agent_config")
public class AgentConfig extends BaseEntity {

    private String name;

    private String description;

    private String systemPrompt;

    private String modelId;

    private BigDecimal temperature;

    private Integer maxTokens;

    /** Stored as JSON string in database */
    private String tools;

    /** Stored as JSON string in database */
    private String knowledgeBaseIds;

    private ConfigStatus status;

    public enum ConfigStatus {
        ACTIVE,
        INACTIVE
    }

    public void setToolsList(List<String> toolList) {
        if (toolList == null) {
            this.tools = "[]";
        } else {
            this.tools = "[" + toolList.stream()
                    .map(s -> "\"" + s + "\"")
                    .reduce((a, b) -> a + "," + b)
                    .orElse("") + "]";
        }
    }

    public void setKnowledgeBaseIdsList(List<Long> ids) {
        if (ids == null) {
            this.knowledgeBaseIds = "[]";
        } else {
            this.knowledgeBaseIds = "[" + ids.stream()
                    .map(String::valueOf)
                    .reduce((a, b) -> a + "," + b)
                    .orElse("") + "]";
        }
    }
}
