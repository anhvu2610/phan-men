package com.ptit.example.order;

public class CatalogServiceUnavailableException extends RuntimeException {
    public CatalogServiceUnavailableException(Throwable cause) {
        super("Menu service is unavailable", cause);
    }
}
