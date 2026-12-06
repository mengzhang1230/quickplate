package com.laioffer.onlineorder.integration;


import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.request.RequestPostProcessor;


import static org.hamcrest.Matchers.closeTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


/** 购物车和结账：每个测试用一个新注册的用户，经过真实的 Controller → Service → Repository → PostgreSQL */
class CartIntegrationTests extends IntegrationTestBase {


    private RequestPostProcessor as(String email) {
        return user(email).roles("USER");
    }


    private void addToCart(String email, long menuItemId) throws Exception {
        mockMvc.perform(post("/cart").with(as(email))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"menu_id\": " + menuItemId + "}"))
                .andExpect(status().isOk());
    }


    @Test
    void newCustomer_hasEmptyCart() throws Exception {
        String email = uniqueEmail();
        signUp(email);


        mockMvc.perform(get("/cart").with(as(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total_price").value(0.0))
                .andExpect(jsonPath("$.order_items", hasSize(0)));
    }


    @Test
    void addToCart_addsItemAndUpdatesTotal() throws Exception {
        String email = uniqueEmail();
        signUp(email);


        addToCart(email, 1);


        mockMvc.perform(get("/cart").with(as(email)))
                .andExpect(jsonPath("$.order_items", hasSize(1)))
                .andExpect(jsonPath("$.order_items[0].menu_item_id").value(1))
                .andExpect(jsonPath("$.order_items[0].quantity").value(1))
                .andExpect(jsonPath("$.total_price", closeTo(menuItemPrice(1), 0.001)));
    }


    @Test
    void addSameItemTwice_increasesQuantityInsteadOfAddingRow() throws Exception {
        String email = uniqueEmail();
        signUp(email);


        addToCart(email, 2);
        addToCart(email, 2);


        mockMvc.perform(get("/cart").with(as(email)))
                .andExpect(jsonPath("$.order_items", hasSize(1)))
                .andExpect(jsonPath("$.order_items[0].quantity").value(2))
                .andExpect(jsonPath("$.total_price", closeTo(menuItemPrice(2) * 2, 0.001)));
    }


    @Test
    void addDifferentItems_sumsTotalPrice() throws Exception {
        String email = uniqueEmail();
        signUp(email);


        addToCart(email, 1);
        addToCart(email, 11);


        mockMvc.perform(get("/cart").with(as(email)))
                .andExpect(jsonPath("$.order_items", hasSize(2)))
                .andExpect(jsonPath("$.total_price", closeTo(menuItemPrice(1) + menuItemPrice(11), 0.001)));
    }


    @Test
    void getCart_afterAdd_isNotStaleFromCache() throws Exception {
        String email = uniqueEmail();
        signUp(email);


        // 先读一次，结果被 @Cacheable("cart") 缓存；之后加商品应当让缓存失效
        mockMvc.perform(get("/cart").with(as(email))).andExpect(jsonPath("$.order_items", hasSize(0)));
        addToCart(email, 3);


        mockMvc.perform(get("/cart").with(as(email)))
                .andExpect(jsonPath("$.order_items", hasSize(1)));
    }


    @Test
    void checkout_clearsCartAndResetsTotal() throws Exception {
        String email = uniqueEmail();
        signUp(email);
        addToCart(email, 1);
        addToCart(email, 4);


        mockMvc.perform(post("/cart/checkout").with(as(email))).andExpect(status().isCreated());


        mockMvc.perform(get("/cart").with(as(email)))
                .andExpect(jsonPath("$.total_price").value(0.0))
                .andExpect(jsonPath("$.order_items", hasSize(0)));
    }


    @Test
    void carts_areIsolatedBetweenCustomers() throws Exception {
        String alice = uniqueEmail();
        String bob = uniqueEmail();
        signUp(alice);
        signUp(bob);


        addToCart(alice, 1);


        mockMvc.perform(get("/cart").with(as(bob)))
                .andExpect(jsonPath("$.order_items", hasSize(0)))
                .andExpect(jsonPath("$.total_price").value(0.0));
    }


    @Test
    void addToCart_withUnknownMenuItem_returns404() throws Exception {
        String email = uniqueEmail();
        signUp(email);


        mockMvc.perform(post("/cart").with(as(email))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"menu_id\": 99999}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Menu item not found: 99999"));


        // 失败的请求不应该改动购物车
        mockMvc.perform(get("/cart").with(as(email)))
                .andExpect(jsonPath("$.order_items", hasSize(0)))
                .andExpect(jsonPath("$.total_price").value(0.0));
    }


    @Test
    void fullFlow_withRealLoginSession() throws Exception {
        // 不用模拟用户，走真实的表单登录，拿到会话后完成一次下单
        String email = uniqueEmail();
        signUp(email);


        MockHttpSession session = (MockHttpSession) mockMvc
                .perform(formLogin().user(email).password(PASSWORD))
                .andExpect(status().isOk())
                .andReturn().getRequest().getSession(false);


        mockMvc.perform(post("/cart").session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"menu_id\": 5}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/cart").session(session))
                .andExpect(jsonPath("$.order_items", hasSize(1)));
        mockMvc.perform(post("/cart/checkout").session(session))
                .andExpect(status().isCreated());
        mockMvc.perform(get("/cart").session(session))
                .andExpect(jsonPath("$.order_items", hasSize(0)));
    }
}
