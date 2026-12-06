package com.laioffer.onlineorder.service;


import com.laioffer.onlineorder.entity.CartEntity;
import com.laioffer.onlineorder.entity.MenuItemEntity;
import com.laioffer.onlineorder.entity.OrderEntity;
import com.laioffer.onlineorder.entity.OrderItemEntity;
import com.laioffer.onlineorder.entity.OrderLineEntity;
import com.laioffer.onlineorder.exception.EmptyCartException;
import com.laioffer.onlineorder.exception.OrderNotFoundException;
import com.laioffer.onlineorder.model.OrderDto;
import com.laioffer.onlineorder.model.OrderLineDto;
import com.laioffer.onlineorder.repository.CartRepository;
import com.laioffer.onlineorder.repository.MenuItemRepository;
import com.laioffer.onlineorder.repository.OrderItemRepository;
import com.laioffer.onlineorder.repository.OrderLineRepository;
import com.laioffer.onlineorder.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;


@Service
public class OrderService {


    private final CartRepository cartRepository;
    private final OrderItemRepository orderItemRepository;
    private final MenuItemRepository menuItemRepository;
    private final OrderRepository orderRepository;
    private final OrderLineRepository orderLineRepository;
    private final CartService cartService;


    public OrderService(
            CartRepository cartRepository,
            OrderItemRepository orderItemRepository,
            MenuItemRepository menuItemRepository,
            OrderRepository orderRepository,
            OrderLineRepository orderLineRepository,
            CartService cartService) {
        this.cartRepository = cartRepository;
        this.orderItemRepository = orderItemRepository;
        this.menuItemRepository = menuItemRepository;
        this.orderRepository = orderRepository;
        this.orderLineRepository = orderLineRepository;
        this.cartService = cartService;
    }


    /**
     * 下单：把购物车变成一笔订单，再清空购物车。
     * 整个过程在一个事务里：任何一步失败，订单和购物车都回到下单前的样子。
     */
    @Transactional
    public OrderDto checkout(long customerId) {
        // ① 锁住购物车并读取商品；空购物车不能下单
        CartEntity cart = cartRepository.getByCustomerIdForUpdate(customerId);
        List<OrderItemEntity> cartItems = orderItemRepository.getAllByCartId(cart.id());
        if (cartItems.isEmpty()) {
            throw new EmptyCartException();
        }


        // 用 BigDecimal 算总价，避免 double 相加出现 22.279999999 这样的误差
        BigDecimal total = BigDecimal.ZERO;
        for (OrderItemEntity item : cartItems) {
            total = total.add(BigDecimal.valueOf(item.price()).multiply(BigDecimal.valueOf(item.quantity())));
        }
        total = total.setScale(2, RoundingMode.HALF_UP);


        // ② 写入订单
        OrderEntity order = orderRepository.save(
                new OrderEntity(null, customerId, total.doubleValue(), LocalDateTime.now()));


        // ③ 写入订单明细：菜名和单价都存一份快照
        List<Long> menuItemIds = cartItems.stream().map(OrderItemEntity::menuItemId).toList();
        Map<Long, MenuItemEntity> menuItems = menuItemRepository.findAllById(menuItemIds).stream()
                .collect(Collectors.toMap(MenuItemEntity::id, Function.identity()));
        List<OrderLineEntity> lines = new ArrayList<>();
        for (OrderItemEntity item : cartItems) {
            MenuItemEntity menuItem = menuItems.get(item.menuItemId());
            lines.add(new OrderLineEntity(null, order.id(), item.menuItemId(), menuItem.name(), item.price(), item.quantity()));
        }
        List<OrderLineEntity> savedLines = orderLineRepository.saveAll(lines);


        // ④ 清空购物车（CartService.clearCart 同时会让这个用户的购物车缓存失效）
        cartService.clearCart(customerId);


        return new OrderDto(order, savedLines.stream().map(OrderLineDto::new).toList());
    }


    /** 我的历史订单，最新的在前 */
    public List<OrderDto> getOrders(long customerId) {
        List<OrderEntity> orders = orderRepository.findByCustomerIdOrderByIdDesc(customerId);
        if (orders.isEmpty()) {
            return List.of();
        }
        // 一次查出所有订单的明细，再按订单分组
        Map<Long, List<OrderLineDto>> linesByOrder = orderLineRepository
                .findByOrderIdIn(orders.stream().map(OrderEntity::id).toList()).stream()
                .collect(Collectors.groupingBy(OrderLineEntity::orderId,
                        Collectors.mapping(OrderLineDto::new, Collectors.toList())));
        return orders.stream()
                .map(order -> new OrderDto(order, linesByOrder.getOrDefault(order.id(), List.of())))
                .toList();
    }


    /** 单笔订单详情；不存在或不属于这个用户都返回 404，不暴露别人的订单是否存在 */
    public OrderDto getOrder(long customerId, long orderId) {
        OrderEntity order = orderRepository.findByIdAndCustomerId(orderId, customerId);
        if (order == null) {
            throw new OrderNotFoundException(orderId);
        }
        List<OrderLineDto> lines = orderLineRepository.findByOrderId(orderId).stream().map(OrderLineDto::new).toList();
        return new OrderDto(order, lines);
    }
}
