package com.ptit.example.order;

public enum OrderStatus {
    CREATED,
    PREPARING,
    READY,
    SERVED,
    COMPLETED;

    public boolean isInKitchenQueue() {
        return this == CREATED || this == PREPARING;
    }

    public boolean canTransitionTo(OrderStatus next) {
        return switch (this) {
            case CREATED -> next == PREPARING;
            case PREPARING -> next == READY;
            case READY -> next == SERVED;
            case SERVED -> next == COMPLETED;
            case COMPLETED -> false;
        };
    }

    public boolean acceptsReview() {
        return this == SERVED || this == COMPLETED;
    }
}
