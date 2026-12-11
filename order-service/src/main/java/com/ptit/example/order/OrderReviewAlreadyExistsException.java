package com.ptit.example.order;

public class OrderReviewAlreadyExistsException extends RuntimeException {
    public OrderReviewAlreadyExistsException(Long orderId) {
        super("Order " + orderId + " already has a review");
    }
}
