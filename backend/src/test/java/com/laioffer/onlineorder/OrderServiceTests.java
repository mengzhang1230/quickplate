package com.laioffer.onlineorder;


import com.laioffer.onlineorder.entity.CartEntity;
import com.laioffer.onlineorder.entity.MenuItemEntity;
import com.laioffer.onlineorder.entity.OrderEntity;
import com.laioffer.onlineorder.entity.OrderItemEntity;
import com.laioffer.onlineorder.entity.OrderLineEntity;
import com.laioffer.onlineorder.exception.EmptyCartException;
import com.laioffer.onlineorder.exception.OrderNotFoundException;
import com.laioffer.onlineorder.model.OrderDto;
import com.laioffer.onlineorder.repository.CartRepository;
import com.laioffer.onlineorder.repository.MenuItemRepository;
import com.laioffer.onlineorder.repository.OrderItemRepository;
import com.laioffer.onlineorder.repository.OrderLineRepository;
import com.laioffer.onlineorder.repository.OrderRepository;
import com.laioffer.onlineorder.service.CartService;
import com.laioffer.onlineorder.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;


import java.time.LocalDateTime;
import java.util.List;


import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;


@ExtendWith(MockitoExtension.class)
class OrderServiceTests {


    @Mock private CartRepository cartRepository;
    @Mock private OrderItemRepository orderItemRepository;
    @Mock private MenuItemRepository menuItemRepository;
    @Mock private OrderRepository orderRepository;
    @Mock private OrderLineRepository orderLineRepository;
    @Mock private CartService cartService;


    private OrderService orderService;


    @BeforeEach
    void setup() {
        orderService = new OrderService(cartRepository, orderItemRepository, menuItemRepository,
                orderRepository, orderLineRepository, cartService);
    }


    @Test
    void checkout_withEmptyCart_throwsAndSavesNothing() {
        Mockito.when(cartRepository.getByCustomerIdForUpdate(1L)).thenReturn(new CartEntity(10L, 1L, 0.0));
        Mockito.when(orderItemRepository.getAllByCartId(10L)).thenReturn(List.of());


        assertThatThrownBy(() -> orderService.checkout(1L)).isInstanceOf(EmptyCartException.class);


        Mockito.verifyNoInteractions(orderRepository, orderLineRepository, cartService);
    }


    @Test
    @SuppressWarnings("unchecked")
    void checkout_savesOrderWithSnapshotLinesAndClearsCart() {
        Mockito.when(cartRepository.getByCustomerIdForUpdate(1L)).thenReturn(new CartEntity(10L, 1L, 25.26));
        Mockito.when(orderItemRepository.getAllByCartId(10L)).thenReturn(List.of(
                new OrderItemEntity(100L, 7L, 10L, 4.89, 3),
                new OrderItemEntity(101L, 8L, 10L, 10.59, 1)));
        Mockito.when(menuItemRepository.findAllById(anyList())).thenReturn(List.of(
                new MenuItemEntity(7L, 1L, "Chicken Fries", "", 4.89, ""),
                new MenuItemEntity(8L, 1L, "Whopper Meal", "", 10.59, "")));
        Mockito.when(orderRepository.save(any())).thenAnswer(inv -> {
            OrderEntity o = inv.getArgument(0);
            return new OrderEntity(55L, o.customerId(), o.totalPrice(), o.createdAt());
        });
        Mockito.when(orderLineRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));


        OrderDto order = orderService.checkout(1L);


        // 总价用 BigDecimal 计算：4.89 × 3 + 10.59 = 25.26（double 直接相加会是 25.259999999999998）
        assertThat(order.id()).isEqualTo(55L);
        assertThat(order.totalPrice()).isEqualTo(25.26);


        ArgumentCaptor<List<OrderLineEntity>> lines = ArgumentCaptor.forClass(List.class);
        Mockito.verify(orderLineRepository).saveAll(lines.capture());
        assertThat(lines.getValue())
                .extracting(OrderLineEntity::orderId, OrderLineEntity::menuItemName, OrderLineEntity::price, OrderLineEntity::quantity)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(55L, "Chicken Fries", 4.89, 3),
                        org.assertj.core.groups.Tuple.tuple(55L, "Whopper Meal", 10.59, 1));


        Mockito.verify(cartService).clearCart(1L);
    }


    @Test
    void getOrder_notBelongingToCustomer_throwsNotFound() {
        Mockito.when(orderRepository.findByIdAndCustomerId(55L, 2L)).thenReturn(null);


        assertThatThrownBy(() -> orderService.getOrder(2L, 55L)).isInstanceOf(OrderNotFoundException.class);
        Mockito.verifyNoInteractions(orderLineRepository);
    }


    @Test
    void getOrders_groupsLinesByOrder() {
        LocalDateTime now = LocalDateTime.now();
        Mockito.when(orderRepository.findByCustomerIdOrderByIdDesc(1L)).thenReturn(List.of(
                new OrderEntity(2L, 1L, 10.0, now), new OrderEntity(1L, 1L, 5.0, now)));
        Mockito.when(orderLineRepository.findByOrderIdIn(List.of(2L, 1L))).thenReturn(List.of(
                new OrderLineEntity(1L, 1L, 7L, "A", 5.0, 1),
                new OrderLineEntity(2L, 2L, 8L, "B", 5.0, 1),
                new OrderLineEntity(3L, 2L, 9L, "C", 5.0, 1)));


        List<OrderDto> orders = orderService.getOrders(1L);


        assertThat(orders).extracting(OrderDto::id).containsExactly(2L, 1L);
        assertThat(orders.get(0).lines()).hasSize(2);
        assertThat(orders.get(1).lines()).hasSize(1);
    }
}
