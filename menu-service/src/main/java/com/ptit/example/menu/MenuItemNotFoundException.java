package com.ptit.example.menu;

public class MenuItemNotFoundException extends RuntimeException {
    public MenuItemNotFoundException(Long id) {
        super("Menu item " + id + " was not found");
    }
}
