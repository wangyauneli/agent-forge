package com.agentforge.knowledge.repository;

import com.agentforge.knowledge.model.FaqEntry;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface FaqEntryRepository extends BaseMapper<FaqEntry> {

    @Select("SELECT * FROM faq_entry WHERE deleted = 0 AND status = 'ACTIVE' " +
            "AND (question ILIKE CONCAT('%', #{query}, '%') OR keywords ILIKE CONCAT('%', #{query}, '%')) " +
            "ORDER BY hit_count DESC LIMIT #{limit}")
    List<FaqEntry> searchByKeyword(String query, int limit);
}
