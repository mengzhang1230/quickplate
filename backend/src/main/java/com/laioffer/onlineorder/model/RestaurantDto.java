package com.laioffer.onlineorder.model;


import com.laioffer.onlineorder.entity.RestaurantEntity;


import java.util.List;


public record RestaurantDto(
        Long id,
        String name,
        String address,
        String phone,
        String imageUrl,
        List<MenuItemDto> menuItems//注意：在数据库中，餐厅和菜品是两张表，
        // 但在 DTO 里，我们将它们嵌套在一起了。这样前端请求一次“餐厅信息”，就能拿到该餐厅下的所有菜品。
) {
    //字段定义： 它定义了返回给前端的餐厅信息


    public RestaurantDto(RestaurantEntity entity, List<MenuItemDto> menuItems) {
        this(entity.id(), entity.name(), entity.address(), entity.phone(), entity.imageUrl(), menuItems);
    }
}
