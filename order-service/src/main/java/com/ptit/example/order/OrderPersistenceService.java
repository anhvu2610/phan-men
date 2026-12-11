package com.ptit.example.order;

import java.util.ArrayList;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderPersistenceService {
    private final OrderRepository repository;
    private final OrderReviewRepository reviewRepository;

    public OrderPersistenceService(OrderRepository repository, OrderReviewRepository reviewRepository) {
        this.repository = repository;
        this.reviewRepository = reviewRepository;
    }

    @Transactional
    public OrderResponse save(
            Long tableId,
            PaymentMethod paymentMethod,
            PaymentStatus paymentStatus,
            List<OrderItem> items) {
        OrderEntity.Builder builder = OrderEntity.builder()
                .tableId(tableId)
                .paymentMethod(paymentMethod)
                .paymentStatus(paymentStatus);
        items.forEach(builder::addItem);
        OrderEntity saved = repository.save(builder.build());
        return responseFor(saved, Optional.empty());
    }

    @Transactional(readOnly = true)
    public OrderResponse getById(Long id) {
        OrderEntity order = findWithItems(id);
        return responseFor(order, reviewRepository.findByOrderId(id).map(OrderReviewResponse::from));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getKitchenQueue() {
        OffsetDateTime now = OffsetDateTime.now();
        List<OrderEntity> orders = repository.findByStatusInOrderByCreatedAtAscIdAsc(
                List.of(OrderStatus.CREATED, OrderStatus.PREPARING, OrderStatus.READY));
        List<OrderResponse> responses = new ArrayList<>(orders.size());
        int queuePosition = 0;
        long cumulativeWaitMinutes = 0;
        for (OrderEntity order : orders) {
            if (order.getStatus().isInKitchenQueue()) {
                queuePosition++;
                cumulativeWaitMinutes += order.getRemainingPreparationMinutes(now);
                responses.add(OrderResponse.from(
                        order,
                        queuePosition,
                        cumulativeWaitMinutes,
                        now.plusMinutes(cumulativeWaitMinutes),
                        null));
            } else {
                responses.add(OrderResponse.from(order, 0, 0, now, null));
            }
        }
        return List.copyOf(responses);
    }

    @Transactional
    public OrderResponse updateStatus(Long id, OrderStatus status) {
        OrderEntity order = findWithItems(id);
        order.changeStatus(status);
        return responseFor(order, reviewRepository.findByOrderId(id).map(OrderReviewResponse::from));
    }

    @Transactional
    public OrderReviewResponse submitReview(Long id, OrderReviewRequest request) {
        OrderEntity order = repository.findById(id).orElseThrow(() -> new OrderNotFoundException(id));
        if (!order.getStatus().acceptsReview()) {
            throw new OrderReviewNotAllowedException(id);
        }
        if (reviewRepository.existsByOrderId(id)) {
            throw new OrderReviewAlreadyExistsException(id);
        }
        OrderReview review = new OrderReview(
                order.getId(), request.customerName(), request.rating(), request.comment());
        return OrderReviewResponse.from(reviewRepository.save(review));
    }

    private OrderResponse responseFor(OrderEntity order, Optional<OrderReviewResponse> review) {
        OrderResponse queueEntry = getKitchenQueue().stream()
                .filter(entry -> entry.id().equals(order.getId()))
                .findFirst()
                .orElse(null);
        if (queueEntry != null) {
            return new OrderResponse(
                    queueEntry.id(),
                    queueEntry.tableId(),
                    queueEntry.status(),
                    queueEntry.paymentMethod(),
                    queueEntry.paymentStatus(),
                    queueEntry.totalAmount(),
                    queueEntry.createdAt(),
                    queueEntry.items(),
                    queueEntry.estimatedPreparationMinutes(),
                    queueEntry.queuePosition(),
                    queueEntry.estimatedWaitMinutes(),
                    queueEntry.estimatedReadyAt(),
                    review.orElse(null));
        }
        return OrderResponse.from(order, 0, 0, null, review.orElse(null));
    }

    private OrderEntity findWithItems(Long id) {
        return repository.findWithItemsById(id).orElseThrow(() -> new OrderNotFoundException(id));
    }
}
