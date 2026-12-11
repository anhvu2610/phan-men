package com.ptit.example.order;

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class OrderService {
    private final MenuCatalogClient menuCatalogClient;
    private final PaymentProcessorResolver paymentProcessorResolver;
    private final OrderPersistenceService persistenceService;

    public OrderService(
            MenuCatalogClient menuCatalogClient,
            PaymentProcessorResolver paymentProcessorResolver,
            OrderPersistenceService persistenceService) {
        this.menuCatalogClient = menuCatalogClient;
        this.paymentProcessorResolver = paymentProcessorResolver;
        this.persistenceService = persistenceService;
    }

    public OrderResponse create(CreateOrderRequest request) {
        List<OrderItem> items = new ArrayList<>();
        for (CreateOrderItemRequest requestedItem : request.items()) {
            MenuItemSnapshot menuItem = menuCatalogClient.getById(requestedItem.menuItemId());
            if (!menuItem.available()) {
                throw new MenuItemUnavailableException(menuItem.id());
            }
            items.add(new OrderItem(
                    menuItem.id(),
                    menuItem.name(),
                    menuItem.price(),
                    requestedItem.quantity(),
                    menuItem.preparationMinutes()));
        }

        var amount = items.stream()
                .map(OrderItem::getLineTotal)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
        PaymentStatus paymentStatus = paymentProcessorResolver.resolve(request.paymentMethod()).process(amount);
        return persistenceService.save(request.tableId(), request.paymentMethod(), paymentStatus, items);
    }

    public OrderResponse getById(Long id) {
        return persistenceService.getById(id);
    }

    public List<OrderResponse> getKitchenQueue() {
        return persistenceService.getKitchenQueue();
    }

    public OrderResponse updateStatus(Long id, OrderStatus status) {
        return persistenceService.updateStatus(id, status);
    }

    public OrderReviewResponse submitReview(Long id, OrderReviewRequest request) {
        return persistenceService.submitReview(id, request);
    }
}
