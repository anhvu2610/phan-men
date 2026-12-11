package com.ptit.example.order;

public class OrderStatusConflictException extends RuntimeException {
    public OrderStatusConflictException(Long orderId, OrderStatus current, OrderStatus requested) {
        super("Order " + orderId + " cannot move from " + current + " to " + requested);
    }
}
