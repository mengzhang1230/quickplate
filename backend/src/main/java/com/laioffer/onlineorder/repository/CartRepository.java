package com.laioffer.onlineorder.repository;


import com.laioffer.onlineorder.entity.CartEntity;
import org.springframework.data.jdbc.repository.query.Modifying;
import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.ListCrudRepository;


public interface CartRepository extends ListCrudRepository<CartEntity, Long> {


    CartEntity getByCustomerId(Long customerId);


    // 下单时锁住这一行购物车（行锁，持续到事务结束）：同一用户同时发起两次结账时，第二次会等第一次提交后再读，看到的是空购物车
    @Query("SELECT * FROM carts WHERE customer_id = :customerId FOR UPDATE")
    CartEntity getByCustomerIdForUpdate(Long customerId);


    @Modifying
    @Query("UPDATE carts SET total_price = :totalPrice WHERE id = :cartId")
    void updateTotalPrice(Long cartId, Double totalPrice);
}

