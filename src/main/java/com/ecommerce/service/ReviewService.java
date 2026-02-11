package com.ecommerce.service;

import com.ecommerce.model.entity.*;
import com.ecommerce.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepo;
    private final ProductRepository productRepo;
    private final OrderRepository orderRepo;
    private final UserRepository userRepo;

    @PreAuthorize("hasRole('CUSTOMER')")
    public Review addReview(Long productId, int rating, String comment) {

        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User customer = userRepo.findByEmail(email).orElseThrow();

        // Check if customer actually ordered this product
        boolean ordered = orderRepo.findByCustomerEmail(email).stream()
                .flatMap(o -> o.getItems().stream())
                .anyMatch(i -> i.getProduct().getId().equals(productId));

        if (!ordered) {
            throw new RuntimeException("You can review only purchased products");
        }

        // Prevent duplicate review
        reviewRepo.findByProductIdAndCustomerEmail(productId, email)
                .ifPresent(r -> {
                    throw new RuntimeException("Already reviewed this product");
                });

        Product product = productRepo.findById(productId).orElseThrow();

        Review review = new Review();
        review.setProduct(product);
        review.setCustomer(customer);
        review.setRating(rating);
        review.setComment(comment);

        Review saved = reviewRepo.save(review);

        // Update product average rating
        double totalRating = product.getAverageRating() * product.getReviewCount();
        product.setReviewCount(product.getReviewCount() + 1);
        product.setAverageRating((totalRating + rating) / product.getReviewCount());

        productRepo.save(product);

        return saved;
    }
}