package com.metacoding.product.service;

import com.metacoding.product.domain.Product;
import com.metacoding.product.exception.InsufficientStockException;
import com.metacoding.product.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional
    public Product decreaseStock(Integer id, int quantity) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("상품을 찾을 수 없습니다: " + id));

        if (product.getStock() < quantity) {
            throw new InsufficientStockException(
                    "재고 부족 - 상품: " + product.getName()
                    + ", 현재 재고: " + product.getStock()
                    + ", 요청 수량: " + quantity
            );
        }

        product.setStock(product.getStock() - quantity);
        return productRepository.save(product);
    }

    @Transactional
    public Product restoreStock(Integer id, int quantity) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("상품을 찾을 수 없습니다: " + id));

        product.setStock(product.getStock() + quantity);
        return productRepository.save(product);
    }

    @Transactional(readOnly = true)
    public Product getProduct(Integer id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("상품을 찾을 수 없습니다: " + id));
    }
}
