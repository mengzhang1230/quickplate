package com.laioffer.onlineorder.entity;


import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;


/** 订单里的一个菜：菜名和单价是下单时的快照 */
@Table("order_lines")
public record OrderLineEntity(
        @Id Long id,
        Long orderId,
        Long menuItemId,
        String menuItemName,
        Double price,
        Integer quantity
) {
}
