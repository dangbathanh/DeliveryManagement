package com.project.order_and_delivery_management.rating.internal.repository;

import com.project.order_and_delivery_management.rating.internal.entity.ShipperRating;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ShipperRatingRepository
        extends JpaRepository<ShipperRating, Long> {

    Optional<ShipperRating> findByOrderId(Long orderId);

    boolean existsByOrderId(Long orderId);

    Page<ShipperRating> findByShipperId(
            Long shipperId,
            Pageable pageable
    );

}