package com.agentforge.data.service;

import com.agentforge.data.model.AgentConfig;
import com.agentforge.data.repository.AgentConfigRepository;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AgentConfigService {

    private final AgentConfigRepository agentConfigRepository;

    public AgentConfig create(AgentConfig config) {
        agentConfigRepository.insert(config);
        return config;
    }

    public AgentConfig getById(Long id) {
        return agentConfigRepository.selectById(id);
    }

    public Page<AgentConfig> list(int pageNum, int pageSize) {
        return agentConfigRepository.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<AgentConfig>().orderByDesc(AgentConfig::getCreateTime));
    }

    public List<AgentConfig> listAll() {
        return agentConfigRepository.selectList(
                new LambdaQueryWrapper<AgentConfig>().orderByDesc(AgentConfig::getCreateTime));
    }

    public AgentConfig update(AgentConfig config) {
        agentConfigRepository.updateById(config);
        return agentConfigRepository.selectById(config.getId());
    }

    public void delete(Long id) {
        agentConfigRepository.deleteById(id);
    }

    public List<AgentConfig> getActiveAgents() {
        return agentConfigRepository.selectList(
                new LambdaQueryWrapper<AgentConfig>()
                        .eq(AgentConfig::getStatus, AgentConfig.ConfigStatus.ACTIVE));
    }
}
