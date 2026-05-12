package com.metacoding.order.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class ProductClient {

    private final RestTemplate restTemplate;
    private final String productServiceUrl;

    public ProductClient(RestTemplate restTemplate,
                         @Value("${product-service.url}") String productServiceUrl) {
        this.restTemplate = restTemplate;
        this.productServiceUrl = productServiceUrl;
    }

    public void decreaseStock(Integer productId, int quantity) {
        String url = productServiceUrl + "/api/products/" + productId + "/decrease-stock?quantity=" + quantity;
        restTemplate.put(url, null);
    }
}
