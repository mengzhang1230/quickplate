package com.laioffer.onlineorder.controller;


import com.laioffer.onlineorder.entity.CustomerEntity;
import com.laioffer.onlineorder.model.OrderDto;
import com.laioffer.onlineorder.service.CustomerService;
import com.laioffer.onlineorder.service.OrderService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.User;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;


import java.util.List;


// 订单查询；需要登录（AppConfig 里 anyRequest().authenticated() 覆盖了 /orders/**）
@RestController
public class OrderController {


    private final OrderService orderService;
    private final CustomerService customerService;


    public OrderController(OrderService orderService, CustomerService customerService) {
        this.orderService = orderService;
        this.customerService = customerService;
    }


    @GetMapping("/orders")
    public List<OrderDto> getOrders(@AuthenticationPrincipal User user) {
        CustomerEntity customer = customerService.getCustomerByEmail(user.getUsername());
        return orderService.getOrders(customer.id());
    }


    @GetMapping("/orders/{orderId}")
    public OrderDto getOrder(@AuthenticationPrincipal User user, @PathVariable("orderId") long orderId) {
        CustomerEntity customer = customerService.getCustomerByEmail(user.getUsername());
        return orderService.getOrder(customer.id(), orderId);
    }
}
