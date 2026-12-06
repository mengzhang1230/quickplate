package com.laioffer.onlineorder.integration;


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;


import java.util.UUID;


import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


/**
 * 所有 MockMvc 集成测试的基类：
 * - 启动完整的 Spring Boot 应用（Controller → Service → Repository → 真实数据库）
 * - 数据库是 Testcontainers 启动的临时 PostgreSQL 容器，所有测试类共用一个，测试结束后自动销毁
 * - 启动时按 application.yml 执行 database-init.sql，建表并种入 3 家餐厅、30 个菜品
 * 运行需要 Docker。
 */
@SpringBootTest
@AutoConfigureMockMvc
public abstract class IntegrationTestBase {


    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:15.2-alpine").withDatabaseName("onlineorder");


    static {
        // 单例容器：整个测试过程只启动一次，让 Spring 测试上下文可以在各个测试类之间复用
        POSTGRES.start();
    }


    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }


    static final String PASSWORD = "test-password";


    @Autowired
    protected MockMvc mockMvc;


    @Autowired
    protected JdbcTemplate jdbcTemplate;


    /** 每个测试用一个新邮箱，测试之间的数据（尤其是购物车）互不影响 */
    protected static String uniqueEmail() {
        return "it-" + UUID.randomUUID() + "@example.test";
    }


    protected void signUp(String email) throws Exception {
        mockMvc.perform(post("/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "%s", "first_name": "Test", "last_name": "User"}
                                """.formatted(email, PASSWORD)))
                .andExpect(status().isCreated());
    }


    protected double menuItemPrice(long menuItemId) {
        return jdbcTemplate.queryForObject("SELECT price FROM menu_items WHERE id = ?", Double.class, menuItemId);
    }
}
