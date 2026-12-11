package com.ptit.example.order;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class PaymentProcessorResolver {
    private final Map<PaymentMethod, PaymentProcessorFactory> factories;

    public PaymentProcessorResolver(List<PaymentProcessorFactory> factories) {
        EnumMap<PaymentMethod, PaymentProcessorFactory> byMethod = new EnumMap<>(PaymentMethod.class);
        for (PaymentProcessorFactory factory : factories) {
            if (byMethod.put(factory.supports(), factory) != null) {
                throw new IllegalStateException("Duplicate payment processor for " + factory.supports());
            }
        }
        this.factories = Map.copyOf(byMethod);
    }

    public PaymentProcessor resolve(PaymentMethod method) {
        PaymentProcessorFactory factory = factories.get(method);
        if (factory == null) {
            throw new IllegalArgumentException("Unsupported payment method: " + method);
        }
        return factory.create();
    }
}
