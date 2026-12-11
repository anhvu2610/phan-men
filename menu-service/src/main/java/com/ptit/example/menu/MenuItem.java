package com.ptit.example.menu;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "menu_items")
public class MenuItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 60)
    private String category;

    @Column(nullable = false, length = 500)
    private String description;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private boolean available;

    @Column(name = "preparation_minutes", nullable = false)
    private int preparationMinutes;

    protected MenuItem() {
    }

    public MenuItem(
            String name,
            String category,
            String description,
            BigDecimal price,
            boolean available,
            int preparationMinutes) {
        this.name = name;
        this.category = category;
        this.description = description;
        this.price = price;
        this.available = available;
        if (preparationMinutes < 1) {
            throw new IllegalArgumentException("Preparation time must be positive");
        }
        this.preparationMinutes = preparationMinutes;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public boolean isAvailable() {
        return available;
    }

    public int getPreparationMinutes() {
        return preparationMinutes;
    }
}
