package com.laioffer.onlineorder.integration;


import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.RequestPostProcessor;


import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;


import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


/** 下单和订单查询：POST /cart/checkout、GET /orders、GET /orders/{id} */
class OrderIntegrationTests extends IntegrationTestBase {


    private RequestPostProcessor as(String email) {
        return user(email).roles("USER");
    }


    private void addToCart(String email, long menuItemId) throws Exception {
        mockMvc.perform(post("/cart").with(as(email))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"menu_id\": " + menuItemId + "}"))
                .andExpect(status().isOk());
    }


    /** 下单并返回新订单的 id */
    private long checkout(String email) throws Exception {
        String body = mockMvc.perform(post("/cart/checkout").with(as(email)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }


    private int orderCount(String email) {
        return jdbcTemplate.queryForObject("""
                SELECT count(*) FROM orders o JOIN customers c ON o.customer_id = c.id WHERE c.email = ?
                """, Integer.class, email);
    }


    @Test
    void checkout_createsOrderWithLinesAndTotal() throws Exception {
        String email = uniqueEmail();
        signUp(email);
        addToCart(email, 1);
        addToCart(email, 1);
        addToCart(email, 11);


        double expectedTotal = BigDecimal.valueOf(menuItemPrice(1)).multiply(BigDecimal.valueOf(2))
                .add(BigDecimal.valueOf(menuItemPrice(11))).setScale(2, RoundingMode.HALF_UP).doubleValue();


        mockMvc.perform(post("/cart/checkout").with(as(email)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.created_at").exists())
                .andExpect(jsonPath("$.total_price").value(expectedTotal))
                .andExpect(jsonPath("$.lines", hasSize(2)))
                .andExpect(jsonPath("$.lines[?(@.menu_item_id == 1)].quantity").value(2))
                .andExpect(jsonPath("$.lines[?(@.menu_item_id == 1)].menu_item_name").value("Chicken Fries - 9 Pc"));


        assertThat(orderCount(email)).isEqualTo(1);
    }


    @Test
    void checkout_totalHasNoFloatingPointError() throws Exception {
        String email = uniqueEmail();
        signUp(email);
        // 4.89 × 3 + 10.59 用 double 直接相加会得到 25.259999999999998
        addToCart(email, 1);
        addToCart(email, 1);
        addToCart(email, 1);
        addToCart(email, 2);


        mockMvc.perform(post("/cart/checkout").with(as(email)))
                .andExpect(jsonPath("$.total_price").value(25.26));
    }


    @Test
    void checkout_clearsCart() throws Exception {
        String email = uniqueEmail();
        signUp(email);
        addToCart(email, 3);


        checkout(email);


        mockMvc.perform(get("/cart").with(as(email)))
                .andExpect(jsonPath("$.order_items", hasSize(0)))
                .andExpect(jsonPath("$.total_price").value(0.0));
    }


    @Test
    void checkout_withEmptyCart_returns400AndCreatesNoOrder() throws Exception {
        String email = uniqueEmail();
        signUp(email);


        mockMvc.perform(post("/cart/checkout").with(as(email)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Cart is empty"));


        assertThat(orderCount(email)).isZero();
    }


    @Test
    void order_keepsPriceSnapshotAfterMenuPriceChanges() throws Exception {
        String email = uniqueEmail();
        signUp(email);
        double originalPrice = menuItemPrice(5);
        addToCart(email, 5);
        long orderId = checkout(email);


        // 餐厅改价后，历史订单里的价格不应该变
        jdbcTemplate.update("UPDATE menu_items SET price = 999.99 WHERE id = 5");
        try {
            mockMvc.perform(get("/orders/" + orderId).with(as(email)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.lines[0].price").value(originalPrice))
                    .andExpect(jsonPath("$.total_price").value(originalPrice));
        } finally {
            jdbcTemplate.update("UPDATE menu_items SET price = ? WHERE id = 5", originalPrice);
        }
    }


    @Test
    void getOrders_returnsNewestFirst() throws Exception {
        String email = uniqueEmail();
        signUp(email);
        addToCart(email, 1);
        long first = checkout(email);
        addToCart(email, 2);
        addToCart(email, 3);
        long second = checkout(email);


        mockMvc.perform(get("/orders").with(as(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(second))
                .andExpect(jsonPath("$[0].lines", hasSize(2)))
                .andExpect(jsonPath("$[1].id").value(first))
                .andExpect(jsonPath("$[1].lines", hasSize(1)));
    }


    @Test
    void getOrders_forNewCustomer_returnsEmptyList() throws Exception {
        String email = uniqueEmail();
        signUp(email);


        mockMvc.perform(get("/orders").with(as(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }


    @Test
    void getOrder_ofAnotherCustomer_returns404() throws Exception {
        String alice = uniqueEmail();
        String bob = uniqueEmail();
        signUp(alice);
        signUp(bob);
        addToCart(alice, 1);
        long aliceOrder = checkout(alice);


        mockMvc.perform(get("/orders/" + aliceOrder).with(as(bob)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/orders").with(as(bob)))
                .andExpect(jsonPath("$", hasSize(0)));
    }


    @Test
    void getOrder_unknownId_returns404() throws Exception {
        String email = uniqueEmail();
        signUp(email);


        mockMvc.perform(get("/orders/999999").with(as(email)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Order not found: 999999"));
    }


    @Test
    void orders_withoutLogin_return401() throws Exception {
        mockMvc.perform(get("/orders")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/orders/1")).andExpect(status().isUnauthorized());
    }


    @Test
    void concurrentCheckouts_createOnlyOneOrder() throws Exception {
        // 模拟用户连点两次结账：两个请求同时到达，购物车行锁保证只生成一笔订单
        String email = uniqueEmail();
        signUp(email);
        addToCart(email, 1);
        addToCart(email, 2);


        int threads = 2;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        try {
            for (int i = 0; i < threads; i++) {
                Callable<Integer> task = () -> {
                    start.await();
                    return mockMvc.perform(post("/cart/checkout").with(as(email)))
                            .andReturn().getResponse().getStatus();
                };
                results.add(pool.submit(task));
            }
            start.countDown();
            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> f : results) {
                statuses.add(f.get());
            }
            assertThat(statuses).containsExactlyInAnyOrder(201, 400);
        } finally {
            pool.shutdownNow();
        }


        assertThat(orderCount(email)).isEqualTo(1);
    }
}
