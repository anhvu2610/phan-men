package com.ptit.example.client;

import java.math.BigDecimal;

public record MenuItemView(
        Long id,
        String name,
        String category,
        String description,
        BigDecimal price,
        boolean available,
        int preparationMinutes) {
}
