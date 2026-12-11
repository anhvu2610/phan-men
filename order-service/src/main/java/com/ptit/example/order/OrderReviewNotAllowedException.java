package com.ptit.example.order;

public class OrderReviewNotAllowedException extends RuntimeException {
    public OrderReviewNotAllowedException(Long orderId) {
        super("Order " + orderId + " must be served before it can be reviewed");
    }
}
