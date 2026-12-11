package com.ptit.example.order;

import java.math.BigDecimal;

public record OrderItemResponse(
        Long menuItemId,
        String itemName,
        BigDecimal unitPrice,
        int quantity,
        int preparationMinutes,
        BigDecimal lineTotal) {
    static OrderItemResponse from(OrderItem item) {
        return new OrderItemResponse(
                item.getMenuItemId(),
                item.getItemName(),
                item.getUnitPrice(),
                item.getQuantity(),
                item.getPreparationMinutes(),
                item.getLineTotal());
    }
}
