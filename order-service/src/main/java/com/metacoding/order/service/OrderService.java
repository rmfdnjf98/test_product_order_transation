package com.metacoding.order.service;

import com.metacoding.order.client.ProductClient;
import com.metacoding.order.domain.Order;
import com.metacoding.order.domain.OrderStatus;
import com.metacoding.order.dto.OrderRequest;
import com.metacoding.order.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orderRepository;
    private final ProductClient productClient;

    public OrderService(OrderRepository orderRepository, ProductClient productClient) {
        this.orderRepository = orderRepository;
        this.productClient = productClient;
    }

    public Order createOrder(OrderRequest request) {
        Order order = new Order();
        order.setProductId(request.getProductId());
        order.setQuantity(request.getQuantity());
        order.setStatus(OrderStatus.PENDING);
        orderRepository.save(order);

        try {
            productClient.decreaseStock(request.getProductId(), request.getQuantity());
            order.setStatus(OrderStatus.SUCCESS);
        } catch (RestClientException e) {
            compensate(order, e.getMessage());
        }

        return orderRepository.save(order);
    }

    private void compensate(Order order, String reason) {
        log.warn("[COMPENSATE] 보상 트랜잭션 실행");
        order.setStatus(OrderStatus.FAILED);
        order.setFailReason(reason);
    }
}
