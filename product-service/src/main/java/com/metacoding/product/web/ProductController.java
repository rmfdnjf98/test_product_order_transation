package com.metacoding.product.web;

import com.metacoding.product.domain.Product;
import com.metacoding.product.exception.InsufficientStockException;
import com.metacoding.product.service.ProductService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @PutMapping("/{id}/decrease-stock")
    public ResponseEntity<?> decreaseStock(
            @PathVariable Integer id,
            @RequestParam int quantity) {
        try {
            Product product = productService.decreaseStock(id, quantity);
            return ResponseEntity.ok(product);
        } catch (InsufficientStockException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
        }
    }

    @PutMapping("/{id}/restore-stock")
    public ResponseEntity<Product> restoreStock(
            @PathVariable Integer id,
            @RequestParam int quantity) {
        Product product = productService.restoreStock(id, quantity);
        return ResponseEntity.ok(product);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Product> getProduct(@PathVariable Integer id) {
        Product product = productService.getProduct(id);
        return ResponseEntity.ok(product);
    }
}
