package com.ptit.example.order;

import org.springframework.stereotype.Component;

@Component
public class DemoCardPaymentProcessorFactory implements PaymentProcessorFactory {
    @Override
    public PaymentMethod supports() {
        return PaymentMethod.DEMO_CARD;
    }

    @Override
    public PaymentProcessor create() {
        return amount -> PaymentStatus.SUCCEEDED;
    }
}
