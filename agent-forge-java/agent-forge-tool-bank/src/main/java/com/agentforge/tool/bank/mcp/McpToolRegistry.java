package com.agentforge.tool.bank.mcp;

import io.swagger.v3.oas.annotations.Operation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;

@Slf4j
@RestController
@RequestMapping("/mcp/tools")
public class McpToolRegistry {

    @GetMapping
    @Operation(summary = "MCP Tool 列表", description = "返回所有注册的 MCP 兼容工具定义，包含名称、描述和 JSON Schema 参数")
    public ResponseEntity<List<Map<String, Object>>> listTools() {
        log.info("MCP tool registry requested, returning all tool definitions");
        return ResponseEntity.ok(getToolDefinitions());
    }

    private List<Map<String, Object>> getToolDefinitions() {
        List<Map<String, Object>> tools = new ArrayList<>();

        // 1. diagnose_payment
        tools.add(buildTool(
                "diagnose_payment",
                "诊断支付交易异常 - 对指定支付单号进行银行端诊断，返回包含错误码、原因分析和处理建议的诊断报告",
                "/mcp/tools/bank/diagnose/payment",
                "POST",
                Map.of(
                        "type", "object",
                        "properties", Map.of(
                                "paymentId", Map.of(
                                        "type", "string",
                                        "description", "支付单号，如 PAY20260612001"
                                )
                        ),
                        "required", List.of("paymentId")
                )
        ));

        // 2. query_bank_status
        tools.add(buildTool(
                "query_bank_status",
                "查询银行通道状态 - 实时检测指定银行的连接状态（正常/缓慢/宕机）和平均响应时间",
                "/mcp/tools/bank/status/{bankCode}",
                "GET",
                Map.of(
                        "type", "object",
                        "properties", Map.of(
                                "bankCode", Map.of(
                                        "type", "string",
                                        "description", "银行编码，如 ICBC(工商银行), CCB(建设银行), ABC(农业银行)"
                                )
                        ),
                        "required", List.of("bankCode")
                )
        ));

        // 3. analyze_logs
        tools.add(buildTool(
                "analyze_logs",
                "分析应用日志 - 根据时间范围、日志级别和关键字筛选分析银行支付相关日志，用于故障排查",
                "/mcp/tools/bank/logs/analyze",
                "POST",
                Map.of(
                        "type", "object",
                        "properties", Map.of(
                                "startTime", Map.of(
                                        "type", "string",
                                        "description", "开始时间，格式 yyyy-MM-dd HH:mm:ss"
                                ),
                                "endTime", Map.of(
                                        "type", "string",
                                        "description", "结束时间，格式 yyyy-MM-dd HH:mm:ss"
                                ),
                                "level", Map.of(
                                        "type", "string",
                                        "description", "日志级别过滤: INFO/WARN/ERROR/DEBUG",
                                        "enum", List.of("INFO", "WARN", "ERROR", "DEBUG")
                                ),
                                "keyword", Map.of(
                                        "type", "string",
                                        "description", "关键字过滤，支持支付单号、银行编码等"
                                )
                        ),
                        "required", List.of()
                )
        ));

        // 4. sync_payment_status
        tools.add(buildTool(
                "sync_payment_status",
                "同步支付状态 - 主动从银行侧拉取最新交易状态，解决状态不一致问题",
                "/mcp/tools/bank/payment/sync",
                "POST",
                Map.of(
                        "type", "object",
                        "properties", Map.of(
                                "paymentId", Map.of(
                                        "type", "string",
                                        "description", "支付单号"
                                )
                        ),
                        "required", List.of("paymentId")
                )
        ));

        // 5. resend_failed_message
        tools.add(buildTool(
                "resend_failed_message",
                "重发失败消息 - 对交易失败后的补偿通知消息进行重发，支持自动重试机制",
                "/mcp/tools/bank/payment/retry",
                "POST",
                Map.of(
                        "type", "object",
                        "properties", Map.of(
                                "paymentId", Map.of(
                                        "type", "string",
                                        "description", "支付单号"
                                )
                        ),
                        "required", List.of("paymentId")
                )
        ));

        // 6. get_payment_details
        tools.add(buildTool(
                "get_payment_details",
                "查询支付详情 - 获取支付交易的完整信息，包括金额、账户、银行、状态和错误信息",
                "/mcp/tools/bank/payment/{paymentId}",
                "GET",
                Map.of(
                        "type", "object",
                        "properties", Map.of(
                                "paymentId", Map.of(
                                        "type", "string",
                                        "description", "支付单号，如 PAY20260612001"
                                )
                        ),
                        "required", List.of("paymentId")
                )
        ));

        return tools;
    }

    private Map<String, Object> buildTool(String name, String description, String endpoint,
                                          String method, Map<String, Object> parameters) {
        Map<String, Object> tool = new LinkedHashMap<>();
        tool.put("name", name);
        tool.put("description", description);
        tool.put("endpoint", endpoint);
        tool.put("method", method);
        tool.put("parameters", parameters);

        Map<String, Object> mcpMeta = new LinkedHashMap<>();
        mcpMeta.put("server", "agent-forge-tool-bank");
        mcpMeta.put("version", "1.0.0");
        mcpMeta.put("category", "bank");
        tool.put("mcp", mcpMeta);

        return tool;
    }
}
