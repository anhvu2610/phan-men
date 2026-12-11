package com.ptit.example.order;

import org.springframework.stereotype.Component;

@Component
public class CashPaymentProcessorFactory implements PaymentProcessorFactory {
    @Override
    public PaymentMethod supports() {
        return PaymentMethod.CASH;
    }

    @Override
    public PaymentProcessor create() {
        return amount -> PaymentStatus.PENDING;
    }
}
