package com.laioffer.onlineorder.entity;


import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;


import java.time.LocalDateTime;


/** 一笔已下的订单（下单时由购物车生成） */
@Table("orders")
public record OrderEntity(
        @Id Long id,
        Long customerId,
        Double totalPrice,
        LocalDateTime createdAt
) {
}
