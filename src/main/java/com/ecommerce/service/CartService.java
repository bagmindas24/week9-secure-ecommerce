package com.ecommerce.service;

import com.ecommerce.model.entity.*;
import com.ecommerce.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository cartRepo;
    private final ProductRepository productRepo;
    private final UserRepository userRepo;

    private Cart getOrCreateCart(User user) {
        return cartRepo.findByCustomerEmail(user.getEmail())
                .orElseGet(() -> {
                    Cart cart = new Cart();
                    cart.setCustomer(user);
                    return cartRepo.save(cart);
                });
    }

    @PreAuthorize("hasRole('CUSTOMER')")
    public Cart viewCart() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepo.findByEmail(email).orElseThrow();
        return getOrCreateCart(user);
    }

    @PreAuthorize("hasRole('CUSTOMER')")
    public Cart addToCart(Long productId, int qty) {

        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepo.findByEmail(email).orElseThrow();
        Cart cart = getOrCreateCart(user);

        Product product = productRepo.findById(productId).orElseThrow();

        CartItem existing = cart.getItems().stream()
                .filter(i -> i.getProduct().getId().equals(productId))
                .findFirst()
                .orElse(null);

        if (existing != null) {
            existing.setQuantity(existing.getQuantity() + qty);
        } else {
            CartItem item = new CartItem();
            item.setCart(cart);
            item.setProduct(product);
            item.setQuantity(qty);
            cart.getItems().add(item);
        }

        return cartRepo.save(cart);
    }

    @PreAuthorize("hasRole('CUSTOMER')")
    public Cart removeFromCart(Long productId) {

        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepo.findByEmail(email).orElseThrow();
        Cart cart = getOrCreateCart(user);

        cart.getItems().removeIf(i -> i.getProduct().getId().equals(productId));

        return cartRepo.save(cart);
    }
}