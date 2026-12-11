package com.ptit.example.client;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.ArrayList;
import java.util.List;

public class CreateOrderForm {
    @NotNull
    @Positive
    private Long tableId;

    @Valid
    private List<OrderLineForm> items = new ArrayList<>();

    @NotNull
    private PaymentMethod paymentMethod = PaymentMethod.CASH;

    public CreateOrderForm() {
    }

    public CreateOrderForm(List<OrderLineForm> items) {
        this.items = new ArrayList<>(items);
    }

    public Long getTableId() {
        return tableId;
    }

    public void setTableId(Long tableId) {
        this.tableId = tableId;
    }

    public List<OrderLineForm> getItems() {
        return items;
    }

    public void setItems(List<OrderLineForm> items) {
        this.items = items;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }
}
