package com.ptit.example.client;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class OrderLineForm {
    @NotNull
    @Positive
    private Long menuItemId;

    private boolean selected;

    @Min(1)
    private int quantity = 1;

    public OrderLineForm() {
    }

    public OrderLineForm(Long menuItemId, boolean selected, int quantity) {
        this.menuItemId = menuItemId;
        this.selected = selected;
        this.quantity = quantity;
    }

    public Long getMenuItemId() {
        return menuItemId;
    }

    public void setMenuItemId(Long menuItemId) {
        this.menuItemId = menuItemId;
    }

    public boolean isSelected() {
        return selected;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }
}
