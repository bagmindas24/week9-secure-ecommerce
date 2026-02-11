package com.ecommerce.service;

import com.ecommerce.model.entity.Order;
import com.ecommerce.model.entity.Payment;
import com.ecommerce.model.entity.Product;
import com.ecommerce.model.enums.OrderStatus;
import com.ecommerce.model.enums.PaymentStatus;
import com.ecommerce.repository.OrderRepository;
import com.ecommerce.repository.PaymentRepository;
import com.ecommerce.repository.ProductRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepo;
    private final OrderRepository orderRepo;
    private final AuditService auditService;
    private final ProductRepository productRepo;

    @PreAuthorize("hasRole('CUSTOMER')")
    public Payment pay(Long orderId) {

        Order order = orderRepo.findById(orderId).orElseThrow();

        //Reduce stock for each product
        order.getItems().forEach(item -> {
            Product product = item.getProduct();

            if (product.getStock() <= 0) {
                throw new RuntimeException("Product out of stock: " + product.getName());
            }

            product.setStock(product.getStock() - 1);
            productRepo.save(product);
        });

        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setTransactionId(UUID.randomUUID().toString());

        order.setStatus(OrderStatus.PAID);
        orderRepo.save(order);

        auditService.log("Payment completed. Stock reduced for order " + orderId);

        return paymentRepo.save(payment);
    }
}