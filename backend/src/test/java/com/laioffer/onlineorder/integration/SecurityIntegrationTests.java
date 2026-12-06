package com.laioffer.onlineorder.integration;


import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.provisioning.UserDetailsManager;


import java.util.List;


import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


/** 验证 AppConfig 里的安全规则：哪些接口公开、哪些必须登录，以及登录和密码存储 */
class SecurityIntegrationTests extends IntegrationTestBase {


    @Autowired
    private UserDetailsManager userDetailsManager;


    // ---------- 购物车和结账：未登录一律 401 ----------


    @Test
    void getCart_withoutLogin_returns401() throws Exception {
        mockMvc.perform(get("/cart")).andExpect(status().isUnauthorized());
    }


    @Test
    void addToCart_withoutLogin_returns401() throws Exception {
        mockMvc.perform(post("/cart")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"menu_id\": 1}"))
                .andExpect(status().isUnauthorized());
    }


    @Test
    void checkout_withoutLogin_returns401() throws Exception {
        mockMvc.perform(post("/cart/checkout")).andExpect(status().isUnauthorized());
    }


    // ---------- 浏览接口：无需登录 ----------


    @Test
    void restaurantList_isPublic() throws Exception {
        mockMvc.perform(get("/restaurants")).andExpect(status().isOk());
    }


    @Test
    void restaurantMenu_isPublic() throws Exception {
        mockMvc.perform(get("/restaurant/1/menu")).andExpect(status().isOk());
    }


    // ---------- 登录 ----------


    @Test
    void login_withCorrectPassword_succeeds() throws Exception {
        String email = uniqueEmail();
        signUp(email);


        mockMvc.perform(formLogin().user(email).password(PASSWORD))
                .andExpect(status().isOk())
                .andExpect(authenticated().withUsername(email));
    }


    @Test
    void login_withWrongPassword_returns401() throws Exception {
        String email = uniqueEmail();
        signUp(email);


        mockMvc.perform(formLogin().user(email).password("wrong-password"))
                .andExpect(status().isUnauthorized())
                .andExpect(unauthenticated());
    }


    @Test
    void login_withUnknownEmail_returns401() throws Exception {
        mockMvc.perform(formLogin().user(uniqueEmail()).password(PASSWORD))
                .andExpect(status().isUnauthorized())
                .andExpect(unauthenticated());
    }


    // ---------- 密码存储和角色 ----------


    @Test
    void signUp_storesBcryptHashNotPlainPassword() throws Exception {
        String email = uniqueEmail();
        signUp(email);


        String stored = jdbcTemplate.queryForObject("SELECT password FROM customers WHERE email = ?", String.class, email);
        assertThat(stored).isNotEqualTo(PASSWORD).startsWith("{bcrypt}$2");
    }


    @Test
    void signedUpUser_hasRoleUserAuthority() throws Exception {
        String email = uniqueEmail();
        signUp(email);


        UserDetails user = userDetailsManager.loadUserByUsername(email);
        List<String> authorities = user.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
        assertThat(authorities).containsExactly("ROLE_USER");
    }
}
