package com.laioffer.onlineorder.integration;


import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;


import java.util.Map;


import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


/** 注册流程：POST /signup → CustomerService.signUp → customers、authorities、carts 三张表 */
class CustomerIntegrationTests extends IntegrationTestBase {


    @Test
    void signUp_returns201AndSavesNames() throws Exception {
        String email = uniqueEmail();
        signUp(email);


        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT first_name, last_name, enabled FROM customers WHERE email = ?", email);
        assertThat(row.get("first_name")).isEqualTo("Test");
        assertThat(row.get("last_name")).isEqualTo("User");
        assertThat(row.get("enabled")).isEqualTo(true);
    }


    @Test
    void signUp_createsEmptyCartForCustomer() throws Exception {
        String email = uniqueEmail();
        signUp(email);


        Double total = jdbcTemplate.queryForObject("""
                SELECT c.total_price FROM carts c JOIN customers u ON c.customer_id = u.id WHERE u.email = ?
                """, Double.class, email);
        assertThat(total).isEqualTo(0.0);
    }


    @Test
    void signUp_storesEmailInLowerCase() throws Exception {
        String email = uniqueEmail();
        signUp(email.toUpperCase());


        Integer count = jdbcTemplate.queryForObject("SELECT count(*) FROM customers WHERE email = ?", Integer.class, email);
        assertThat(count).isEqualTo(1);
    }


    @Test
    void signUp_withExistingEmail_returns409Conflict() throws Exception {
        String email = uniqueEmail();
        signUp(email);


        mockMvc.perform(post("/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "another", "first_name": "A", "last_name": "B"}
                                """.formatted(email)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Email already registered: " + email));


        // 原账号不受影响：仍然只有一条记录，旧密码仍然能登录
        Integer count = jdbcTemplate.queryForObject("SELECT count(*) FROM customers WHERE email = ?", Integer.class, email);
        assertThat(count).isEqualTo(1);
        mockMvc.perform(formLogin().user(email).password(PASSWORD)).andExpect(status().isOk());
    }


    @Test
    void signUp_withExistingEmailInDifferentCase_returns409Conflict() throws Exception {
        String email = uniqueEmail();
        signUp(email);


        mockMvc.perform(post("/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "another", "first_name": "A", "last_name": "B"}
                                """.formatted(email.toUpperCase())))
                .andExpect(status().isConflict());
    }
}
