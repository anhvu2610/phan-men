package com.ptit.example.order;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record OrderResponse(
        Long id,
        Long tableId,
        OrderStatus status,
        PaymentMethod paymentMethod,
        PaymentStatus paymentStatus,
        BigDecimal totalAmount,
        OffsetDateTime createdAt,
        List<OrderItemResponse> items,
        long estimatedPreparationMinutes,
        int queuePosition,
        long estimatedWaitMinutes,
        OffsetDateTime estimatedReadyAt,
        OrderReviewResponse review) {
    static OrderResponse from(
            OrderEntity order,
            int queuePosition,
            long estimatedWaitMinutes,
            OffsetDateTime estimatedReadyAt,
            OrderReviewResponse review) {
        return new OrderResponse(
                order.getId(),
                order.getTableId(),
                order.getStatus(),
                order.getPaymentMethod(),
                order.getPaymentStatus(),
                order.getTotalAmount(),
                order.getCreatedAt(),
                order.getItems().stream().map(OrderItemResponse::from).toList(),
                order.getEstimatedPreparationMinutes(),
                queuePosition,
                estimatedWaitMinutes,
                estimatedReadyAt,
                review);
    }
}
