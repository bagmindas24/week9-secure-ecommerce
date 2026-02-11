package com.ecommerce.repository;

import com.ecommerce.model.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    Optional<Review> findByProductIdAndCustomerEmail(Long productId, String email);
}