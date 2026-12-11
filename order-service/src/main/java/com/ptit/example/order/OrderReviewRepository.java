package com.ptit.example.order;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderReviewRepository extends JpaRepository<OrderReview, Long> {
    Optional<OrderReview> findByOrderId(Long orderId);

    boolean existsByOrderId(Long orderId);
}
