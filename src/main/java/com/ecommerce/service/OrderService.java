package com.ecommerce.service;

import com.ecommerce.model.entity.*;
import com.ecommerce.model.enums.OrderStatus;
import com.ecommerce.repository.*;
import com.ecommerce.security.audit.SecurityEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepo;
    private final ProductRepository productRepo;
    private final UserRepository userRepo;
    private final CartRepository cartRepo;
    private final AuditService auditService;

    //CUSTOMER checkout from CART
    @Transactional
    @PreAuthorize("hasRole('CUSTOMER')")
    public Order checkoutCart() {

        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User customer = userRepo.findByEmail(email).orElseThrow();
        Cart cart = cartRepo.findByCustomerEmail(email).orElseThrow();

        Order order = new Order();
        order.setCustomer(customer);
        order.setStatus(OrderStatus.CREATED);

        List<OrderItem> items = cart.getItems().stream().map(ci -> {

            Product product = productRepo.findByIdForUpdate(ci.getProduct().getId());

            // Reduce stock at order time
            if (product.getStock() < ci.getQuantity()) {
                throw new RuntimeException("Not enough stock for " + product.getName());
            }

            int remaining = product.getStock() - ci.getQuantity();

            if (remaining < 0) {
                throw new RuntimeException(product.getName() + " is out of stock!");
            }

            product.setStock(remaining);

            OrderItem item = new OrderItem();
            item.setOrder(order);
            item.setProduct(product);
            item.setQuantity(ci.getQuantity());

            return item;

        }).toList();

        order.setItems(items);

        double total = items.stream()
                .mapToDouble(i -> i.getProduct().getPrice() * i.getQuantity())
                .sum();

        order.setTotalAmount(total);

        Order saved = orderRepo.save(order);

        // Clear cart
        cart.getItems().clear();
        cartRepo.save(cart);

        auditService.log(new SecurityEvent(
                email,
                customer.getTenantId(),
                "CHECKOUT_CART",
                "/api/orders/checkout",
                LocalDateTime.now()
        ));

        return saved;
    }

    // CUSTOMER sees own orders
    @PreAuthorize("hasRole('CUSTOMER')")
    public List<Order> myOrders() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return orderRepo.findByCustomerEmail(email);
    }

    // VENDOR sees only their product orders
    @PreAuthorize("hasRole('VENDOR')")
    public List<Order> vendorOrders() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return orderRepo.findOrdersByVendorEmail(email);
    }

    //VENDOR approves only orders containing their products
    @PreAuthorize("hasRole('VENDOR')")
    public Order approveOrder(Long orderId) {

        String email = SecurityContextHolder.getContext().getAuthentication().getName();

        Order order = orderRepo.findById(orderId).orElseThrow();

        boolean hasVendorProduct = order.getItems().stream()
                .anyMatch(i -> i.getProduct().getVendor().getEmail().equals(email));

        if (!hasVendorProduct) {
            throw new RuntimeException("You cannot approve this order");
        }

        order.setStatus(OrderStatus.APPROVED);

        return orderRepo.save(order);
    }

    // VENDOR rejects
    @PreAuthorize("hasRole('VENDOR')")
    public Order rejectOrder(Long orderId) {

        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        Order order = orderRepo.findById(orderId).orElseThrow();

        boolean hasVendorProduct = order.getItems().stream()
                .anyMatch(i -> i.getProduct().getVendor().getEmail().equals(email));

        if (!hasVendorProduct) {
            throw new RuntimeException("You cannot reject this order");
        }

        // Restore stock
        order.getItems().forEach(item -> {
            Product p = item.getProduct();
            p.setStock(p.getStock() + item.getQuantity());
            productRepo.save(p);
        });

        order.setStatus(OrderStatus.REJECTED);
        return orderRepo.save(order);
    }

    // ADMIN sees all
    @PreAuthorize("hasRole('ADMIN')")
    public List<Order> allOrders() {
        return orderRepo.findAll();
    }

    @PreAuthorize("hasRole('ADMIN')")
    public Page<Order> allOrders(Pageable pageable) {
        return orderRepo.findAll(pageable);
    }
}