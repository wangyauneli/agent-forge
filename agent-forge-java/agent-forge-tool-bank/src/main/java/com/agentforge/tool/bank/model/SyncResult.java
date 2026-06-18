package com.agentforge.tool.bank.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SyncResult {

    private String paymentId;
    private String previousStatus;
    private String currentStatus;
    private String syncTime;
    private boolean success;
}
