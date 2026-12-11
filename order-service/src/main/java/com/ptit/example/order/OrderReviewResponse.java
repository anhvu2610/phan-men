package com.ptit.example.order;

import java.time.OffsetDateTime;

public record OrderReviewResponse(
        Long id,
        Long orderId,
        String customerName,
        int rating,
        String comment,
        OffsetDateTime createdAt) {
    static OrderReviewResponse from(OrderReview review) {
        return new OrderReviewResponse(
                review.getId(),
                review.getOrderId(),
                review.getCustomerName(),
                review.getRating(),
                review.getComment(),
                review.getCreatedAt());
    }
}
