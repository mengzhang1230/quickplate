package com.laioffer.onlineorder.controller;


import com.laioffer.onlineorder.entity.MenuItemEntity;
import com.laioffer.onlineorder.model.RestaurantDto;
import com.laioffer.onlineorder.service.MenuItemService;
import com.laioffer.onlineorder.service.RestaurantService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;


import java.util.List;


@RestController
public class MenuController {


    private final RestaurantService restaurantService;
    private final MenuItemService menuItemService;


    public MenuController(RestaurantService restaurantService, MenuItemService menuItemService) {
        this.restaurantService = restaurantService; // 会用到这两个的功能
        this.menuItemService = menuItemService;
    }


    @GetMapping("/restaurant/{restaurantId}/menu") // get 请求  {restaurantId} ==>给定res 返回它的ID
    // http会带有restruant ID
    public List<MenuItemEntity> getMenuByRestaurant(@PathVariable("restaurantId") long restaurantId) {
        return menuItemService.getMenuItemsByRestaurantId(restaurantId);
    }
    // 提供一个restruant ID 返回对应
    //在http中 ？ 等于 过滤数据 弄的更精准
    // http://localhost:8080/restuarent/4/menu?vegan = true&spicy=ture
    // 4 ==> restuarant ID


    // 首页用：只返回餐厅列表（不带菜品），用户选中餐厅后再请求 /restaurant/{id}/menu
    @GetMapping("/restaurants")
    public List<RestaurantDto> getRestaurants() {
        return restaurantService.getRestaurantList();
    }


    // 旧接口：一次返回所有餐厅和所有菜品，数据量大时响应很大（503 家餐厅约 2MB）；前端已不再使用
    @GetMapping("/restaurants/menu")
    public List<RestaurantDto> getMenuForAllRestaurants() {
        return restaurantService.getRestaurants();
    }
}

