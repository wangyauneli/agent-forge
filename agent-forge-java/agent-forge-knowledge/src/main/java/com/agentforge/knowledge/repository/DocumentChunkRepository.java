package com.agentforge.knowledge.repository;

import com.agentforge.knowledge.model.DocumentChunk;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface DocumentChunkRepository extends BaseMapper<DocumentChunk> {

    /**
     * BM25-style full text search using PostgreSQL tsvector.
     * Returns chunks ranked by text search relevance.
     */
    @Select("SELECT *, ts_rank(to_tsvector('simple', content), plainto_tsquery('simple', #{query})) AS rank " +
            "FROM document_chunk " +
            "WHERE deleted = 0 " +
            "AND knowledge_base_id = #{kbId} " +
            "AND to_tsvector('simple', content) @@ plainto_tsquery('simple', #{query}) " +
            "ORDER BY rank DESC LIMIT #{limit}")
    List<DocumentChunk> searchByBm25(String query, Long kbId, int limit);
}
