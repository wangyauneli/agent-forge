package com.agentforge.tool.bank.controller;

import com.agentforge.tool.bank.model.*;
import com.agentforge.tool.bank.service.BankToolService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/mcp/tools/bank")
@RequiredArgsConstructor
@Tag(name = "Bank MCP Tools", description = "银行直连工具服务 - MCP Server")
public class BankToolController {

    private final BankToolService bankToolService;

    @PostMapping("/diagnose/payment")
    @Operation(summary = "诊断支付交易", description = "对指定支付交易进行银行端诊断，返回诊断报告")
    public ResponseEntity<DiagnosisReport> diagnosePayment(@RequestBody DiagnoseRequest request) {
        log.info("MCP tool call: diagnose_payment, paymentId={}", request.getPaymentId());
        DiagnosisReport report = bankToolService.diagnosePayment(request);
        return ResponseEntity.ok(report);
    }

    @GetMapping("/status/{bankCode}")
    @Operation(summary = "查询银行通道状态", description = "实时查询指定银行的通道连接状态和响应时间")
    public ResponseEntity<BankStatusResponse> queryBankStatus(
            @Parameter(description = "银行编码", example = "ICBC") @PathVariable String bankCode) {
        log.info("MCP tool call: query_bank_status, bankCode={}", bankCode);
        BankStatusResponse response = bankToolService.queryBankStatus(bankCode);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/logs/analyze")
    @Operation(summary = "分析应用日志", description = "根据时间范围和关键字筛选分析应用日志")
    public ResponseEntity<List<LogEntry>> analyzeLogs(@RequestBody LogAnalyzeRequest request) {
        log.info("MCP tool call: analyze_logs, startTime={}, endTime={}, level={}, keyword={}",
                request.getStartTime(), request.getEndTime(), request.getLevel(), request.getKeyword());
        List<LogEntry> entries = bankToolService.analyzeLogs(request);
        return ResponseEntity.ok(entries);
    }

    @PostMapping("/payment/sync")
    @Operation(summary = "同步支付状态", description = "从银行侧同步最新交易状态")
    public ResponseEntity<SyncResult> syncPaymentStatus(
            @Parameter(description = "支付单号") @RequestParam String paymentId) {
        log.info("MCP tool call: sync_payment_status, paymentId={}", paymentId);
        SyncResult result = bankToolService.syncPaymentStatus(paymentId);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/payment/retry")
    @Operation(summary = "重发失败消息", description = "重新发送交易失败后的补偿消息")
    public ResponseEntity<RetryResult> resendFailedMessage(
            @Parameter(description = "支付单号") @RequestParam String paymentId) {
        log.info("MCP tool call: resend_failed_message, paymentId={}", paymentId);
        RetryResult result = bankToolService.resendFailedMessage(paymentId);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/payment/{paymentId}")
    @Operation(summary = "查询支付详情", description = "查询指定支付交易的完整详情信息")
    public ResponseEntity<PaymentDetails> getPaymentDetails(
            @Parameter(description = "支付单号", example = "PAY20260612001") @PathVariable String paymentId) {
        log.info("MCP tool call: get_payment_details, paymentId={}", paymentId);
        PaymentDetails details = bankToolService.getPaymentDetails(paymentId);
        return ResponseEntity.ok(details);
    }
}
