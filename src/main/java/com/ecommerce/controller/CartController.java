package com.ecommerce.controller;

import com.ecommerce.model.entity.Cart;
import com.ecommerce.service.CartService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService service;

    @GetMapping
    public Cart view() {
        return service.viewCart();
    }

    @PostMapping("/{productId}")
    public Cart add(@PathVariable Long productId,
                    @RequestParam int qty) {
        return service.addToCart(productId, qty);
    }

    @DeleteMapping("/{productId}")
    public Cart remove(@PathVariable Long productId) {
        return service.removeFromCart(productId);
    }
}