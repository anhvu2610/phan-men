package com.ptit.example.table;

public record DiningTableResponse(Long id, String tableNumber, int seats, TableStatus status) {
    static DiningTableResponse from(DiningTable table) {
        return new DiningTableResponse(table.getId(), table.getTableNumber(), table.getSeats(), table.getStatus());
    }
}
