package com.laioffer.onlineorder.model;


import com.laioffer.onlineorder.entity.OrderLineEntity;


public record OrderLineDto(
        Long menuItemId,
        String menuItemName,
        Double price,
        Integer quantity
) {
    public OrderLineDto(OrderLineEntity entity) {
        this(entity.menuItemId(), entity.menuItemName(), entity.price(), entity.quantity());
    }
}
