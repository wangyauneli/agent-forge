package com.agentforge.knowledge.repository;

import com.agentforge.knowledge.model.KnowledgeBase;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface KnowledgeBaseRepository extends BaseMapper<KnowledgeBase> {
}
