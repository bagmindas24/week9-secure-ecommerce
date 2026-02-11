package com.ecommerce.service;

import com.ecommerce.model.entity.Product;
import com.ecommerce.model.entity.User;
import com.ecommerce.repository.ProductRepository;
import com.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository repo;
    private final UserRepository userRepository;
    private final AuditService auditService; 

    // ADMIN & VENDOR can create
    @PreAuthorize("hasAnyRole('ADMIN','VENDOR')")
    public Product create(Product p) {

        String email = SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();

        User vendor = userRepository.findByEmail(email)
                .orElseThrow();

        auditService.log("Created product: " + p.getName());

        // attach product to logged-in vendor
        p.setVendor(vendor);

        return repo.save(p);
    }

    // ADMIN sees all products
    // VENDOR sees only his products
    // CUSTOMER sees all products
    @PreAuthorize("hasAnyRole('ADMIN','VENDOR','CUSTOMER')")
    public List<Product> getAll() {

        String email = SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow();

        boolean isVendor = user.getRoles().stream()
                .anyMatch(r -> r.getName().equals("ROLE_VENDOR"));

        if (isVendor) {
            return repo.findByVendor(user); // only his products
        }

        return repo.findAll(); // admin & customer
    }

    //  Only ADMIN can delete
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(Long id) {
        repo.deleteById(id);
    }

    public Page<Product> getAll(Pageable pageable) {
        return repo.findAll(pageable);
    }

    public Page<Product> search(String name,
                                Double min,
                                Double max,
                                Pageable pageable) {

        return repo.search(name, min, max, pageable);
    }

    @PreAuthorize("hasRole('VENDOR')")
    public List<Product> lowStockProducts() {

        String email = SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();

        auditService.log("Viewed low stock products");

        return repo.findLowStockProducts(email);
    }
}