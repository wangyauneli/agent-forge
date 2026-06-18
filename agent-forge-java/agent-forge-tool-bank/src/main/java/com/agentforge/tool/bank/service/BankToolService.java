package com.agentforge.tool.bank.service;

import com.agentforge.tool.bank.model.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
public class BankToolService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final List<String> BANK_CODES = Arrays.asList(
            "ICBC", "CCB", "ABC", "BOC", "BOCOM", "CMB", "CITIC", "CEB", "SPDB", "MINSHENG"
    );

    private static final Map<String, String> BANK_NAMES = Map.ofEntries(
            Map.entry("ICBC", "中国工商银行"),
            Map.entry("CCB", "中国建设银行"),
            Map.entry("ABC", "中国农业银行"),
            Map.entry("BOC", "中国银行"),
            Map.entry("BOCOM", "交通银行"),
            Map.entry("CMB", "招商银行"),
            Map.entry("CITIC", "中信银行"),
            Map.entry("CEB", "光大银行"),
            Map.entry("SPDB", "浦发银行"),
            Map.entry("MINSHENG", "民生银行")
    );

    private static final List<String> ERROR_CODES = Arrays.asList(
            "BANK_TIMEOUT", "INSUFFICIENT_FUNDS", "INVALID_ACCOUNT", "DAILY_LIMIT_EXCEEDED",
            "BANK_MAINTENANCE", "NETWORK_ERROR", "INVALID_SIGNATURE", "TRANSACTION_REJECTED"
    );

    private static final List<String> STATUSES = Arrays.asList(
            "PENDING", "PROCESSING", "SUCCESS", "FAILED", "TIMEOUT", "REJECTED"
    );

    /**
     * Diagnose a payment transaction - simulate bank-side diagnosis
     */
    public DiagnosisReport diagnosePayment(DiagnoseRequest request) {
        log.info("Diagnosing payment: {}", request.getPaymentId());
        simulateLatency(200, 800);

        String paymentId = request.getPaymentId();
        String bankCode = BANK_CODES.get(ThreadLocalRandom.current().nextInt(BANK_CODES.size()));
        String status = STATUSES.get(ThreadLocalRandom.current().nextInt(STATUSES.size()));

        boolean hasError = ThreadLocalRandom.current().nextBoolean();
        String errorCode = hasError ? ERROR_CODES.get(ThreadLocalRandom.current().nextInt(ERROR_CODES.size())) : null;
        String errorMessage = hasError ? generateErrorMessage(errorCode) : null;

        String diagnosis = hasError
                ? String.format("交易 %s 在银行 %s 端发生异常，错误码: %s", paymentId, bankCode, errorCode)
                : String.format("交易 %s 在银行 %s 端处理正常", paymentId, bankCode);

        String suggestion = hasError
                ? generateSuggestion(errorCode)
                : "交易状态正常，无需处理";

        return DiagnosisReport.builder()
                .paymentId(paymentId)
                .status(status)
                .errorCode(errorCode)
                .errorMessage(errorMessage)
                .bankCode(bankCode)
                .diagnosis(diagnosis)
                .suggestion(suggestion)
                .diagnosisTime(LocalDateTime.now().format(FORMATTER))
                .build();
    }

    /**
     * Query bank connection status
     */
    public BankStatusResponse queryBankStatus(String bankCode) {
        log.info("Querying bank status: {}", bankCode);
        simulateLatency(100, 500);

        String bankName = BANK_NAMES.getOrDefault(bankCode, "未知银行(" + bankCode + ")");

        int roll = ThreadLocalRandom.current().nextInt(100);
        BankStatusResponse.BankStatus status;
        long avgResponseTime;

        if (roll < 70) {
            status = BankStatusResponse.BankStatus.NORMAL;
            avgResponseTime = ThreadLocalRandom.current().nextLong(50, 300);
        } else if (roll < 90) {
            status = BankStatusResponse.BankStatus.SLOW;
            avgResponseTime = ThreadLocalRandom.current().nextLong(1000, 5000);
        } else {
            status = BankStatusResponse.BankStatus.DOWN;
            avgResponseTime = -1L;
        }

        return BankStatusResponse.builder()
                .bankCode(bankCode)
                .bankName(bankName)
                .status(status)
                .avgResponseTime(avgResponseTime)
                .lastCheckTime(LocalDateTime.now().format(FORMATTER))
                .build();
    }

    /**
     * Analyze application logs with filters
     */
    public List<LogEntry> analyzeLogs(LogAnalyzeRequest request) {
        log.info("Analyzing logs: startTime={}, endTime={}, level={}, keyword={}",
                request.getStartTime(), request.getEndTime(), request.getLevel(), request.getKeyword());
        simulateLatency(300, 1000);

        List<LogEntry> entries = new ArrayList<>();
        int count = ThreadLocalRandom.current().nextInt(5, 20);

        String[] levels = {"INFO", "WARN", "ERROR", "DEBUG"};
        String[] sources = {"BankGateway", "PaymentService", "ChannelRouter", "MessageQueue", "TransactionProcessor"};
        String[] messages = {
                "银行通道连接成功，银行编码: %s",
                "交易处理完成，支付单号: PAY%s",
                "银行响应超时，银行编码: %s，耗时: %dms",
                "交易状态同步完成，支付单号: PAY%s",
                "消息重发成功，目标队列: bank.%s.notify",
                "风控检查通过，交易金额: %.2f",
                "银行接口返回异常，错误码: ERR_%d",
                "数据库连接池活跃连接数: %d",
                "缓存命中率: %.1f%%",
                "批量任务执行完成，处理记录数: %d"
        };

        LocalDateTime baseTime = LocalDateTime.now().minusHours(2);

        for (int i = 0; i < count; i++) {
            String level = request.getLevel() != null && !request.getLevel().isEmpty()
                    ? request.getLevel()
                    : levels[ThreadLocalRandom.current().nextInt(levels.length)];

            String source = sources[ThreadLocalRandom.current().nextInt(sources.length)];
            String msgTemplate = messages[ThreadLocalRandom.current().nextInt(messages.length)];
            String bankCode = BANK_CODES.get(ThreadLocalRandom.current().nextInt(BANK_CODES.size()));

            String message = String.format(msgTemplate,
                    bankCode,
                    System.currentTimeMillis() % 1000000,
                    bankCode,
                    ThreadLocalRandom.current().nextInt(100, 10000),
                    bankCode,
                    ThreadLocalRandom.current().nextDouble(100, 999999),
                    ThreadLocalRandom.current().nextInt(1000, 9999),
                    ThreadLocalRandom.current().nextInt(1, 50),
                    ThreadLocalRandom.current().nextDouble(60, 99),
                    ThreadLocalRandom.current().nextInt(100, 10000)
            );

            if (request.getKeyword() != null && !request.getKeyword().isEmpty()) {
                message = message + " [" + request.getKeyword() + "]";
            }

            entries.add(LogEntry.builder()
                    .timestamp(baseTime.plusMinutes(i * 5L).format(FORMATTER))
                    .level(level)
                    .message(message)
                    .source(source)
                    .build());
        }

        return entries;
    }

    /**
     * Sync payment status from bank
     */
    public SyncResult syncPaymentStatus(String paymentId) {
        log.info("Syncing payment status: {}", paymentId);
        simulateLatency(500, 1500);

        String previousStatus = STATUSES.get(ThreadLocalRandom.current().nextInt(3));
        String currentStatus = STATUSES.get(ThreadLocalRandom.current().nextInt(STATUSES.size()));
        boolean success = ThreadLocalRandom.current().nextInt(10) < 8; // 80% success

        return SyncResult.builder()
                .paymentId(paymentId)
                .previousStatus(previousStatus)
                .currentStatus(success ? currentStatus : previousStatus)
                .syncTime(LocalDateTime.now().format(FORMATTER))
                .success(success)
                .build();
    }

    /**
     * Retry sending a failed message for a payment
     */
    public RetryResult resendFailedMessage(String paymentId) {
        log.info("Retrying failed message for payment: {}", paymentId);
        simulateLatency(300, 1200);

        int retryCount = ThreadLocalRandom.current().nextInt(1, 6);
        boolean success = ThreadLocalRandom.current().nextInt(10) < 7; // 70% success

        String message = success
                ? String.format("消息重发成功，支付单号: %s，重试次数: %d", paymentId, retryCount)
                : String.format("消息重发失败，支付单号: %s，重试次数: %d，银行通道不可用", paymentId, retryCount);

        return RetryResult.builder()
                .paymentId(paymentId)
                .retryCount(retryCount)
                .success(success)
                .message(message)
                .retryTime(LocalDateTime.now().format(FORMATTER))
                .build();
    }

    /**
     * Get payment details
     */
    public PaymentDetails getPaymentDetails(String paymentId) {
        log.info("Getting payment details: {}", paymentId);
        simulateLatency(100, 400);

        String bankCode = BANK_CODES.get(ThreadLocalRandom.current().nextInt(BANK_CODES.size()));
        String status = STATUSES.get(ThreadLocalRandom.current().nextInt(STATUSES.size()));
        BigDecimal amount = BigDecimal.valueOf(ThreadLocalRandom.current().nextDouble(10, 500000))
                .setScale(2, BigDecimal.ROUND_HALF_UP);
        String[] currencies = {"CNY", "USD", "EUR", "HKD", "JPY"};

        boolean hasError = "FAILED".equals(status) || "TIMEOUT".equals(status);
        String errorMessage = hasError
                ? generateErrorMessage(ERROR_CODES.get(ThreadLocalRandom.current().nextInt(ERROR_CODES.size())))
                : null;

        LocalDateTime createTime = LocalDateTime.now().minusMinutes(ThreadLocalRandom.current().nextInt(1, 1440));

        return PaymentDetails.builder()
                .paymentId(paymentId)
                .amount(amount)
                .currency(currencies[ThreadLocalRandom.current().nextInt(currencies.length)])
                .payerAccount("622202" + String.format("%014d", ThreadLocalRandom.current().nextLong(0, 99999999999999L)))
                .payeeAccount("622848" + String.format("%014d", ThreadLocalRandom.current().nextLong(0, 99999999999999L)))
                .bankCode(bankCode)
                .status(status)
                .createTime(createTime.format(FORMATTER))
                .updateTime(createTime.plusMinutes(ThreadLocalRandom.current().nextInt(1, 30)).format(FORMATTER))
                .errorMessage(errorMessage)
                .build();
    }

    // ==================== Private Helpers ====================

    private void simulateLatency(int minMs, int maxMs) {
        try {
            Thread.sleep(ThreadLocalRandom.current().nextLong(minMs, maxMs));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private String generateErrorMessage(String errorCode) {
        Map<String, String> errorMessages = Map.of(
                "BANK_TIMEOUT", "银行接口响应超时，超过最大等待时间30秒",
                "INSUFFICIENT_FUNDS", "付款账户余额不足，当前可用余额低于交易金额",
                "INVALID_ACCOUNT", "收款账户无效或已销户，无法完成转账",
                "DAILY_LIMIT_EXCEEDED", "超出银行单日累计交易限额",
                "BANK_MAINTENANCE", "银行系统维护中，暂时无法处理交易",
                "NETWORK_ERROR", "网络连接异常，无法与银行网关建立通信",
                "INVALID_SIGNATURE", "交易报文签名验证失败，可能存在篡改风险",
                "TRANSACTION_REJECTED", "银行风控拒绝该笔交易，请联系银行确认"
        );
        return errorMessages.getOrDefault(errorCode, "未知错误: " + errorCode);
    }

    private String generateSuggestion(String errorCode) {
        Map<String, String> suggestions = Map.of(
                "BANK_TIMEOUT", "建议：1.检查银行通道连接状态 2.确认银行系统是否在维护窗口 3.可尝试重新发起交易",
                "INSUFFICIENT_FUNDS", "建议：1.通知付款方充值 2.确认交易金额是否正确 3.检查是否有冻结资金",
                "INVALID_ACCOUNT", "建议：1.核实收款账户信息 2.联系收款方确认账户状态 3.检查卡BIN是否正确",
                "DAILY_LIMIT_EXCEEDED", "建议：1.等待次日重试 2.建议分批小额转账 3.联系银行提升限额",
                "BANK_MAINTENANCE", "建议：1.查询银行维护时间表 2.设置定时重试任务 3.切换备用通道",
                "NETWORK_ERROR", "建议：1.检查网络连接 2.确认防火墙规则 3.联系运维检查VPN隧道",
                "INVALID_SIGNATURE", "建议：1.检查证书是否过期 2.确认签名算法配置 3.重新下载银行公钥",
                "TRANSACTION_REJECTED", "建议：1.联系银行查询具体拒绝原因 2.核实交易对手信息 3.检查是否触发反洗钱规则"
        );
        return suggestions.getOrDefault(errorCode, "建议：联系技术支持进一步排查");
    }
}
