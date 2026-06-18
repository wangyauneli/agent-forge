package com.agentforge.tool.bank.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LogAnalyzeRequest {

    private String startTime;
    private String endTime;
    private String level;
    private String keyword;
}
