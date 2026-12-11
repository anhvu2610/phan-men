package com.ptit.example.order;

public class MenuItemUnavailableException extends RuntimeException {
    public MenuItemUnavailableException(Long id) {
        super("Menu item " + id + " is unavailable");
    }
}
