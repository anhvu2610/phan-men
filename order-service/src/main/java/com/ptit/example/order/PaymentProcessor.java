package com.ptit.example.order;

import java.math.BigDecimal;

public interface PaymentProcessor {
    PaymentStatus process(BigDecimal amount);
}
