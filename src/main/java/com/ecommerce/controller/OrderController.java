package com.ecommerce.controller;

import com.ecommerce.model.entity.Order;
import com.ecommerce.service.OrderService;
import lombok.RequiredArgsConstructor;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService service;

    @PostMapping("/checkout")
    public Order checkout() {
        return service.checkoutCart();
    }

    @GetMapping("/my")
    public List<Order> myOrders() {
        return service.myOrders();
    }

    @GetMapping("/vendor")
    public List<Order> vendorOrders() {
        return service.vendorOrders();
    }

    @PutMapping("/{id}/approve")
    public Order approve(@PathVariable Long id) {
        return service.approveOrder(id);
    }

    @PutMapping("/{id}/reject")
    public Order reject(@PathVariable Long id) {
        return service.rejectOrder(id);
    }

    //only ONE mapping
    @GetMapping
    public Page<Order> allOrders(Pageable pageable) {
        return service.allOrders(pageable);
    }
}