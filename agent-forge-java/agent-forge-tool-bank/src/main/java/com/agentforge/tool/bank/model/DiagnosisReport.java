package com.agentforge.tool.bank.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DiagnosisReport {

    private String paymentId;
    private String status;
    private String errorCode;
    private String errorMessage;
    private String bankCode;
    private String diagnosis;
    private String suggestion;
    private String diagnosisTime;
}
