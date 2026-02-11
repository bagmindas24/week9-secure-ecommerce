package com.ecommerce.repository;

import com.ecommerce.model.entity.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByCustomerEmail(String email);

    @Query("""
        SELECT DISTINCT oi.order
        FROM OrderItem oi
        WHERE oi.product.vendor.email = :email
        """)
    List<Order> findOrdersByVendorEmail(String email);

    Page<Order> findAll(Pageable pageable);
}