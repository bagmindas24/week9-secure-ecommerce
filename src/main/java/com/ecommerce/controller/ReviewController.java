package com.ecommerce.controller;

import com.ecommerce.model.entity.Review;
import com.ecommerce.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService service;

    @PostMapping("/{productId}")
    public Review review(@PathVariable Long productId,
                         @RequestParam int rating,
                         @RequestParam String comment) {
        return service.addReview(productId, rating, comment);
    }
}