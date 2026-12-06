package com.laioffer.onlineorder.repository;


import com.laioffer.onlineorder.entity.OrderLineEntity;
import org.springframework.data.repository.ListCrudRepository;


import java.util.Collection;
import java.util.List;


public interface OrderLineRepository extends ListCrudRepository<OrderLineEntity, Long> {


    List<OrderLineEntity> findByOrderId(Long orderId);


    // 一次查出多笔订单的明细，避免订单列表逐笔查询（N+1 问题）
    List<OrderLineEntity> findByOrderIdIn(Collection<Long> orderIds);
}
