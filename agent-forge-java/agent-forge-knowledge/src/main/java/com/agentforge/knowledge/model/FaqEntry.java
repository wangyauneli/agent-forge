package com.agentforge.knowledge.model;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * FAQ entry — high-frequency question/answer pairs.
 * Always PUBLIC permission, bypasses LLM for fast response.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("faq_entry")
public class FaqEntry {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("knowledge_base_id")
    private Long knowledgeBaseId;

    /** The question text (used for matching) */
    private String question;

    /** The standard answer (returned directly) */
    @TableField("answer")
    private String answer;

    /** Optional: keywords for BM25 matching boost */
    private String keywords;

    /** Sort order / priority */
    @TableField("sort_order")
    private Integer sortOrder;

    /** Usage count (for analytics) */
    @TableField("hit_count")
    private Integer hitCount;

    private String status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    @TableField(fill = FieldFill.INSERT)
    private Integer deleted;
}
