package com.metacoding.order.service;

import com.metacoding.order.client.ProductClient;
import com.metacoding.order.domain.Order;
import com.metacoding.order.domain.OrderStatus;
import com.metacoding.order.dto.OrderRequest;
import com.metacoding.order.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestClientException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ProductClient productClient;

    @InjectMocks
    private OrderService orderService;

    @Test
    void 정상_구매_시_SUCCESS_상태() {
        // given
        OrderRequest request = new OrderRequest();
        request.setProductId(1);
        request.setQuantity(2);

        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        doNothing().when(productClient).decreaseStock(anyInt(), anyInt());

        // when
        Order result = orderService.createOrder(request);

        // then
        assertThat(result.getStatus()).isEqualTo(OrderStatus.SUCCESS);
        verify(productClient).decreaseStock(1, 2);
    }

    @Test
    void 재고_부족_시_FAILED_상태() {
        // given
        OrderRequest request = new OrderRequest();
        request.setProductId(3);
        request.setQuantity(1);

        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        doThrow(new RestClientException("재고 부족"))
                .when(productClient).decreaseStock(anyInt(), anyInt());

        // when
        Order result = orderService.createOrder(request);

        // then
        assertThat(result.getStatus()).isEqualTo(OrderStatus.FAILED);
        assertThat(result.getFailReason()).contains("재고 부족");
    }
}
