package com.agentforge.tool.bank.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RetryResult {

    private String paymentId;
    private Integer retryCount;
    private boolean success;
    private String message;
    private String retryTime;
}
