package com.ptit.example.order;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
public class OrderEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "table_id", nullable = false)
    private Long tableId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private OrderStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 24)
    private PaymentMethod paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 24)
    private PaymentStatus paymentStatus;

    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "started_at")
    private OffsetDateTime startedAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<OrderItem> items = new ArrayList<>();

    protected OrderEntity() {
    }

    private OrderEntity(Builder builder) {
        this.tableId = builder.tableId;
        this.status = OrderStatus.CREATED;
        this.paymentMethod = builder.paymentMethod;
        this.paymentStatus = builder.paymentStatus;
        this.createdAt = OffsetDateTime.now();
        this.totalAmount = BigDecimal.ZERO;
        builder.items.forEach(this::addItem);
        if (items.isEmpty()) {
            throw new IllegalArgumentException("An order must contain at least one item");
        }
    }

    public static Builder builder() {
        return new Builder();
    }

    private void addItem(OrderItem item) {
        item.setOrder(this);
        items.add(item);
        totalAmount = totalAmount.add(item.getLineTotal());
    }

    public static final class Builder {
        private Long tableId;
        private PaymentMethod paymentMethod;
        private PaymentStatus paymentStatus;
        private final List<OrderItem> items = new ArrayList<>();

        public Builder tableId(Long tableId) {
            this.tableId = tableId;
            return this;
        }

        public Builder paymentMethod(PaymentMethod paymentMethod) {
            this.paymentMethod = paymentMethod;
            return this;
        }

        public Builder paymentStatus(PaymentStatus paymentStatus) {
            this.paymentStatus = paymentStatus;
            return this;
        }

        public Builder addItem(OrderItem item) {
            items.add(item);
            return this;
        }

        public OrderEntity build() {
            if (tableId == null || paymentMethod == null || paymentStatus == null) {
                throw new IllegalStateException("Table and payment details are required");
            }
            return new OrderEntity(this);
        }
    }

    public Long getId() {
        return id;
    }

    public Long getTableId() {
        return tableId;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public List<OrderItem> getItems() {
        return List.copyOf(items);
    }

    public long getEstimatedPreparationMinutes() {
        return items.stream().mapToLong(OrderItem::getEstimatedPreparationMinutes).sum();
    }

    public long getRemainingPreparationMinutes(OffsetDateTime now) {
        long estimate = getEstimatedPreparationMinutes();
        if (status != OrderStatus.PREPARING || startedAt == null) {
            return estimate;
        }
        long elapsedSeconds = Math.max(0, Duration.between(startedAt, now).getSeconds());
        long elapsedMinutes = (elapsedSeconds + 59) / 60;
        return Math.max(0L, estimate - elapsedMinutes);
    }

    public void changeStatus(OrderStatus nextStatus) {
        if (!status.canTransitionTo(nextStatus)) {
            throw new OrderStatusConflictException(id, status, nextStatus);
        }
        status = nextStatus;
        if (nextStatus == OrderStatus.PREPARING) {
            startedAt = OffsetDateTime.now();
        }
    }
}
