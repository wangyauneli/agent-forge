package com.agentforge.data.controller;

import com.agentforge.common.result.Result;
import com.agentforge.data.model.AgentConfig;
import com.agentforge.data.service.AgentConfigService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Agent Configuration", description = "Agent config management API")
@RestController
@RequestMapping("/api/agents")
@RequiredArgsConstructor
public class AgentConfigController {

    private final AgentConfigService agentConfigService;

    @Operation(summary = "Create a new agent configuration")
    @PostMapping
    public Result<AgentConfig> create(@RequestBody AgentConfig config) {
        return Result.success(agentConfigService.create(config));
    }

    @Operation(summary = "Get agent config by ID")
    @GetMapping("/{id}")
    public Result<AgentConfig> getById(@PathVariable Long id) {
        AgentConfig config = agentConfigService.getById(id);
        if (config == null) {
            return Result.fail("Agent config not found");
        }
        return Result.success(config);
    }

    @Operation(summary = "List agent configs with pagination")
    @GetMapping
    public Result<Page<AgentConfig>> list(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return Result.success(agentConfigService.list(pageNum, pageSize));
    }

    @Operation(summary = "Get all active agents")
    @GetMapping("/active")
    public Result<List<AgentConfig>> getActiveAgents() {
        return Result.success(agentConfigService.getActiveAgents());
    }

    @Operation(summary = "Update an agent configuration")
    @PutMapping("/{id}")
    public Result<AgentConfig> update(@PathVariable Long id, @RequestBody AgentConfig config) {
        config.setId(id);
        return Result.success(agentConfigService.update(config));
    }

    @Operation(summary = "Delete an agent configuration")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        agentConfigService.delete(id);
        return Result.success();
    }
}
