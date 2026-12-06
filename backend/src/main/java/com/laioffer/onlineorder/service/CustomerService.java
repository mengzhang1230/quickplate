package com.laioffer.onlineorder.service;


import com.laioffer.onlineorder.entity.CartEntity;
import com.laioffer.onlineorder.entity.CustomerEntity;
import com.laioffer.onlineorder.exception.EmailAlreadyExistsException;
import com.laioffer.onlineorder.repository.CartRepository;
import com.laioffer.onlineorder.repository.CustomerRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.UserDetailsManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
public class CustomerService {


    private final CartRepository cartRepository;
    private final CustomerRepository customerRepository; // 档案员
    private final PasswordEncoder passwordEncoder; // 密码机
    private final UserDetailsManager userDetailsManager; // 人士主管


    public CustomerService(
            CartRepository cartRepository,
            CustomerRepository customerRepository,
            PasswordEncoder passwordEncoder,
            UserDetailsManager userDetailsManager) {
        this.cartRepository = cartRepository;
        this.customerRepository = customerRepository;
        this.passwordEncoder = passwordEncoder;
        this.userDetailsManager = userDetailsManager;
    }


    @Transactional     //如果中间有一步失败了 那么会发生回滚      前面的（作废）
    public void signUp(String email, String password, String firstName, String lastName) {
        email = email.toLowerCase();
        // 先检查邮箱是否已注册，给前端一个明确的 409，而不是数据库唯一约束抛出的 500
        if (userDetailsManager.userExists(email)) {
            throw new EmailAlreadyExistsException(email);
        }
        UserDetails user = User.builder()
                .username(email)
                .password(passwordEncoder.encode(password))
                .roles("USER")
                .build();
        try {
            userDetailsManager.createUser(user);
        } catch (DuplicateKeyException e) {
            // 两个请求同时用同一个邮箱注册时，上面的检查可能都通过，最终由数据库唯一约束兜底
            throw new EmailAlreadyExistsException(email);
        }
        customerRepository.updateNameByEmail(email, firstName, lastName);


        CustomerEntity savedCustomer = customerRepository.findByEmail(email);
        CartEntity cart = new CartEntity(null, savedCustomer.id(), 0.0);
        cartRepository.save(cart);
    }


    public CustomerEntity getCustomerByEmail(String email) {
        return customerRepository.findByEmail(email);
    }
}


