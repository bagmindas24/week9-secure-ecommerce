package com.ecommerce.repository;

import com.ecommerce.model.entity.Product;
import com.ecommerce.model.entity.User;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;


public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findByVendor(User vendor);
    List<Product> findAllByIdIn(List<Long> ids);
    Page<Product> findAll(Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id = :id")
    Product findByIdForUpdate(Long id);

    @Query("""
        SELECT p FROM Product p
        WHERE LOWER(p.name) LIKE LOWER(CONCAT('%', :name, '%'))
        AND (:min IS NULL OR p.price >= :min)
        AND (:max IS NULL OR p.price <= :max)
    """)
    Page<Product> search(String name, Double min, Double max, Pageable pageable);

    @Query("""
        SELECT p FROM Product p
        WHERE p.vendor.email = :email
        AND p.stock <= 5
    """)
    List<Product> findLowStockProducts(String email);
}