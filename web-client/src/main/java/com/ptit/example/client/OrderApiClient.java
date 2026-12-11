package com.ptit.example.client;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class OrderApiClient {
    private final RestClient restClient;

    public OrderApiClient(
            RestClient.Builder builder,
            @Value("${services.orders.base-url}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    public OrderView create(CreateOrderCommand command) {
        OrderView order = restClient.post()
                .uri("/api/v1/orders")
                .body(command)
                .retrieve()
                .body(OrderView.class);
        return Objects.requireNonNull(order, "Order service returned an empty response body");
    }

    public OrderView getById(Long id) {
        OrderView order = restClient.get()
                .uri("/api/v1/orders/{id}", id)
                .retrieve()
                .body(OrderView.class);
        return Objects.requireNonNull(order, "Order service returned an empty response body");
    }

    public List<OrderView> getKitchenQueue() {
        List<OrderView> orders = restClient.get()
                .uri("/api/v1/orders/queue")
                .retrieve()
                .body(new ParameterizedTypeReference<>() {
                });
        return Objects.requireNonNull(orders, "Order service returned an empty queue response");
    }

    public OrderView updateStatus(Long id, String status) {
        OrderView order = restClient.patch()
                .uri("/api/v1/orders/{id}/status", id)
                .body(new UpdateStatusCommand(status))
                .retrieve()
                .body(OrderView.class);
        return Objects.requireNonNull(order, "Order service returned an empty status response");
    }

    public ReviewView submitReview(Long id, ReviewCommand command) {
        ReviewView review = restClient.post()
                .uri("/api/v1/orders/{id}/reviews", id)
                .body(command)
                .retrieve()
                .body(ReviewView.class);
        return Objects.requireNonNull(review, "Order service returned an empty review response");
    }

    public record CreateOrderCommand(Long tableId, PaymentMethod paymentMethod, List<ItemCommand> items) {
    }

    public record ItemCommand(Long menuItemId, int quantity) {
    }

    public record UpdateStatusCommand(String status) {
    }

    public record ReviewCommand(String customerName, Integer rating, String comment) {
    }

    public record OrderView(
            Long id,
            Long tableId,
            String status,
            String paymentMethod,
            String paymentStatus,
            BigDecimal totalAmount,
            OffsetDateTime createdAt,
            List<OrderItemView> items,
            long estimatedPreparationMinutes,
            int queuePosition,
            long estimatedWaitMinutes,
            OffsetDateTime estimatedReadyAt,
            ReviewView review) {
    }

    public record OrderItemView(
            Long menuItemId,
            String itemName,
            BigDecimal unitPrice,
            int quantity,
            int preparationMinutes,
            BigDecimal lineTotal) {
    }

    public record ReviewView(
            Long id,
            Long orderId,
            String customerName,
            int rating,
            String comment,
            OffsetDateTime createdAt) {
    }
}
