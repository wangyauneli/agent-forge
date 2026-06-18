package com.agentforge.tool.bank.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BankStatusResponse {

    private String bankCode;
    private String bankName;
    private BankStatus status;
    private Long avgResponseTime;
    private String lastCheckTime;

    public enum BankStatus {
        NORMAL, SLOW, DOWN
    }
}
