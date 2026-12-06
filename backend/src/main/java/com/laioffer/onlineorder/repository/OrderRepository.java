package com.laioffer.onlineorder.repository;


import com.laioffer.onlineorder.entity.OrderEntity;
import org.springframework.data.repository.ListCrudRepository;


import java.util.List;


public interface OrderRepository extends ListCrudRepository<OrderEntity, Long> {


    // 我的订单，最新的在前（id 自增，越大越新）
    List<OrderEntity> findByCustomerIdOrderByIdDesc(Long customerId);


    // 只查属于这个用户的订单，查别人的订单返回 null
    OrderEntity findByIdAndCustomerId(Long id, Long customerId);
}
