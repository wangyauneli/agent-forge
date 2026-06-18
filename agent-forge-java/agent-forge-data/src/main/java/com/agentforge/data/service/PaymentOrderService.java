package com.agentforge.data.service;

import com.agentforge.data.model.PaymentOrder;
import com.agentforge.data.model.PaymentOrder.PaymentStatus;
import com.agentforge.data.repository.PaymentOrderRepository;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PaymentOrderService {

    private final PaymentOrderRepository paymentOrderRepository;

    public Page<PaymentOrder> listOrders(int pageNum, int pageSize) {
        return paymentOrderRepository.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<PaymentOrder>().orderByDesc(PaymentOrder::getCreateTime));
    }

    public PaymentOrder getOrderById(Long id) {
        return paymentOrderRepository.selectById(id);
    }

    public List<PaymentOrder> getOrdersByStatus(PaymentStatus status) {
        return paymentOrderRepository.selectList(
                new LambdaQueryWrapper<PaymentOrder>().eq(PaymentOrder::getStatus, status));
    }

    public Map<PaymentStatus, Long> countByStatus() {
        List<PaymentOrder> all = paymentOrderRepository.selectList(null);
        return all.stream()
                .collect(Collectors.groupingBy(PaymentOrder::getStatus, Collectors.counting()));
    }

    public List<PaymentOrder> getMockOrders() {
        PaymentOrder order1 = PaymentOrder.builder()
                .orderNo("PAY-20260612-001")
                .amount(new BigDecimal("15000.00"))
                .currency("CNY")
                .payerName("Zhang San")
                .payerAccount("6222 **** **** 1234")
                .payeeName("Li Si")
                .payeeAccount("6228 **** **** 5678")
                .bankCode("ICBC")
                .status(PaymentStatus.SUCCESS)
                .retryCount(0)
                .completedTime(LocalDateTime.now().minusHours(2))
                .build();

        PaymentOrder order2 = PaymentOrder.builder()
                .orderNo("PAY-20260612-002")
                .amount(new BigDecimal("8800.50"))
                .currency("CNY")
                .payerName("Wang Wu")
                .payerAccount("6217 **** **** 9012")
                .payeeName("Zhao Liu")
                .payeeAccount("6225 **** **** 3456")
                .bankCode("CCB")
                .status(PaymentStatus.PENDING)
                .retryCount(0)
                .build();

        PaymentOrder order3 = PaymentOrder.builder()
                .orderNo("PAY-20260612-003")
                .amount(new BigDecimal("2500.00"))
                .currency("USD")
                .payerName("John Doe")
                .payerAccount("**** **** **** 7890")
                .payeeName("Jane Smith")
                .payeeAccount("**** **** **** 2345")
                .bankCode("CHAS")
                .status(PaymentStatus.FAILED)
                .errorMessage("Insufficient funds")
                .retryCount(3)
                .build();

        return Arrays.asList(order1, order2, order3);
    }
}
