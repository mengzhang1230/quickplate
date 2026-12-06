package com.laioffer.onlineorder.integration;


import org.junit.jupiter.api.Test;


import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


/** 浏览接口：database-init.sql 种入了 3 家餐厅，每家 10 个菜品 */
class MenuIntegrationTests extends IntegrationTestBase {


    @Test
    void restaurantList_returnsAllRestaurantsWithoutMenuItems() throws Exception {
        mockMvc.perform(get("/restaurants"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].name").value("Burger King"))
                .andExpect(jsonPath("$[0].image_url").exists())
                // 首页列表不带菜品（字段为 null，按 non_null 配置不输出）
                .andExpect(jsonPath("$[0].menu_items").doesNotExist());
    }


    @Test
    void restaurantMenu_returnsOnlyThatRestaurantsItems() throws Exception {
        mockMvc.perform(get("/restaurant/2/menu"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(10)))
                .andExpect(jsonPath("$[*].restaurant_id", everyItem(is(2))));
    }


    @Test
    void restaurantMenu_usesSnakeCaseJsonFields() throws Exception {
        mockMvc.perform(get("/restaurant/1/menu"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].restaurant_id").exists())
                .andExpect(jsonPath("$[0].image_url").exists())
                .andExpect(jsonPath("$[0].restaurantId").doesNotExist());
    }


    @Test
    void restaurantMenu_forUnknownRestaurant_returnsEmptyList() throws Exception {
        mockMvc.perform(get("/restaurant/99999/menu"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }


    @Test
    void legacyRestaurantsMenu_stillReturnsRestaurantsWithMenuItems() throws Exception {
        mockMvc.perform(get("/restaurants/menu"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[2].menu_items", hasSize(10)));
    }
}
