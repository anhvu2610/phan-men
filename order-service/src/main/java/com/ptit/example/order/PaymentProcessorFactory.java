package com.ptit.example.order;

public interface PaymentProcessorFactory {
    PaymentMethod supports();

    PaymentProcessor create();
}
