package com.ptit.example.menu;

import java.math.BigDecimal;

public record MenuItemResponse(
        Long id,
        String name,
        String category,
        String description,
        BigDecimal price,
        boolean available,
        int preparationMinutes) {
    static MenuItemResponse from(MenuItem item) {
        return new MenuItemResponse(
                item.getId(),
                item.getName(),
                item.getCategory(),
                item.getDescription(),
                item.getPrice(),
                item.isAvailable(),
                item.getPreparationMinutes());
    }
}
