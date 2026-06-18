package com.agentforge.knowledge.model;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * A chunk of a document, with permission level for safety filtering.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("document_chunk")
public class DocumentChunk {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("document_id")
    private Long documentId;

    @TableField("knowledge_base_id")
    private Long knowledgeBaseId;

    private String content;

    /** Chapter/section title from the wiki */
    @TableField("section_title")
    private String sectionTitle;

    /** Chunk index within the document */
    @TableField("chunk_index")
    private Integer chunkIndex;

    /**
     * Permission level for output safety.
     * PUBLIC = can cite directly; INTERNAL = rewrite before output; SECRET = reasoning only.
     */
    @Enumerated(EnumType.STRING)
    @TableField("permission")
    private PermissionLevel permission;

    /** JSON metadata (tags, wiki page path, etc.) */
    private String metadata;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableLogic
    @TableField(fill = FieldFill.INSERT)
    private Integer deleted;
}
