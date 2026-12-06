package com.laioffer.onlineorder.controller;


import com.laioffer.onlineorder.model.RegisterBody;
import com.laioffer.onlineorder.service.CustomerService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;


@RestController
public class CustomerController {


    private final CustomerService customerService;


    public CustomerController(CustomerService customerService) { // 把request传给controller
        this.customerService = customerService;
    }


    @PostMapping("/signup") // post RestfulAPI
    @ResponseStatus(value = HttpStatus.CREATED)  // 如果一切都顺利 那么我们返回的是什么 这行代码就像是给前端发的一个**“确认收条”**
    public void signUp(@RequestBody RegisterBody body) {
        customerService.signUp(body.email(), body.password(), body.firstName(), body.lastName());
    }
}

