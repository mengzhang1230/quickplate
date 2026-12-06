package com.laioffer.onlineorder.model;


import com.laioffer.onlineorder.entity.OrderEntity;


import java.time.LocalDateTime;
import java.util.List;


public record OrderDto(
        Long id,
        Double totalPrice,
        LocalDateTime createdAt,
        List<OrderLineDto> lines
) {
    public OrderDto(OrderEntity order, List<OrderLineDto> lines) {
        this(order.id(), order.totalPrice(), order.createdAt(), lines);
    }
}
