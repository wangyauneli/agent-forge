package com.agentforge.data.controller;

import com.agentforge.common.result.Result;
import com.agentforge.data.model.PaymentOrder;
import com.agentforge.data.model.PaymentOrder.PaymentStatus;
import com.agentforge.data.service.PaymentOrderService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "Payment Management", description = "Payment order data API")
@RestController
@RequestMapping("/api/data/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentOrderService paymentOrderService;

    @Operation(summary = "List payment orders with pagination")
    @GetMapping
    public Result<Page<PaymentOrder>> listOrders(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return Result.success(paymentOrderService.listOrders(pageNum, pageSize));
    }

    @Operation(summary = "Get payment order by ID")
    @GetMapping("/{id}")
    public Result<PaymentOrder> getOrderById(@PathVariable Long id) {
        PaymentOrder order = paymentOrderService.getOrderById(id);
        if (order == null) {
            return Result.fail("Payment order not found");
        }
        return Result.success(order);
    }

    @Operation(summary = "Get payment orders by status")
    @GetMapping("/status/{status}")
    public Result<List<PaymentOrder>> getOrdersByStatus(@PathVariable PaymentStatus status) {
        return Result.success(paymentOrderService.getOrdersByStatus(status));
    }

    @Operation(summary = "Count orders grouped by status")
    @GetMapping("/statistics")
    public Result<Map<PaymentStatus, Long>> countByStatus() {
        return Result.success(paymentOrderService.countByStatus());
    }

    @Operation(summary = "Get mock payment orders for testing")
    @GetMapping("/mock")
    public Result<List<PaymentOrder>> getMockOrders() {
        return Result.success(paymentOrderService.getMockOrders());
    }
}
