package com.ptit.example.order;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CreateOrderItemRequest(
        @NotNull @Min(1) Long menuItemId,
        @NotNull @Min(1) Integer quantity) {
}
