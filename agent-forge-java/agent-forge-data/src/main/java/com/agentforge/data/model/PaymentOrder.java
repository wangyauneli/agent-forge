package com.agentforge.data.model;

import com.agentforge.common.model.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@TableName("payment_order")
public class PaymentOrder extends BaseEntity {

    private String orderNo;

    private BigDecimal amount;

    private String currency;

    private String payerName;

    private String payerAccount;

    private String payeeName;

    private String payeeAccount;

    private String bankCode;

    private PaymentStatus status;

    private String errorMessage;

    private Integer retryCount;

    private LocalDateTime completedTime;

    public enum PaymentStatus {
        PENDING,
        PROCESSING,
        SUCCESS,
        FAILED,
        TIMEOUT
    }
}
