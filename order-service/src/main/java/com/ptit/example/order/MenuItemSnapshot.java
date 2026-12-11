package com.ptit.example.order;

import java.math.BigDecimal;

public record MenuItemSnapshot(
        Long id,
        String name,
        String category,
        String description,
        BigDecimal price,
        boolean available,
        int preparationMinutes) {
}
