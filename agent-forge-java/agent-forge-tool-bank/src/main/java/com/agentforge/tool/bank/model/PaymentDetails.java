package com.agentforge.tool.bank.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentDetails {

    private String paymentId;
    private BigDecimal amount;
    private String currency;
    private String payerAccount;
    private String payeeAccount;
    private String bankCode;
    private String status;
    private String createTime;
    private String updateTime;
    private String errorMessage;
}
