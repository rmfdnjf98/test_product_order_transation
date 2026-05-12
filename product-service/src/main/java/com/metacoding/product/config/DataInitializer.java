package com.metacoding.product.config;

import com.metacoding.product.domain.Product;
import com.metacoding.product.repository.ProductRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private final ProductRepository productRepository;

    public DataInitializer(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    public void run(String... args) {
        Product laptop = new Product();
        laptop.setName("노트북");
        laptop.setStock(10);

        Product mouse = new Product();
        mouse.setName("마우스");
        mouse.setStock(3);

        Product keyboard = new Product();
        keyboard.setName("키보드");
        keyboard.setStock(0);

        productRepository.save(laptop);
        productRepository.save(mouse);
        productRepository.save(keyboard);
    }
}
