package com.ecommerce.controller;

import com.ecommerce.model.entity.Product;
import com.ecommerce.service.ProductService;
import lombok.RequiredArgsConstructor;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService service;

    @PostMapping
    public Product create(@RequestBody Product p) {
        return service.create(p);
    }

    @GetMapping
    public Page<Product> all(Pageable pageable) {
        return service.getAll(pageable);
    }

    @GetMapping("/search")
    public Page<Product> search(
            @RequestParam String name,
            @RequestParam(required = false) Double min,
            @RequestParam(required = false) Double max,
            Pageable pageable) {

        return service.search(name, min, max, pageable);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @PreAuthorize("hasRole('VENDOR')")
    @GetMapping("/low-stock")
    public List<Product> lowStock() {
        return service.lowStockProducts();
    }
}
