package com.ptit.example.table;

public class DiningTableNotFoundException extends RuntimeException {
    public DiningTableNotFoundException(Long id) {
        super("Table " + id + " was not found");
    }
}
