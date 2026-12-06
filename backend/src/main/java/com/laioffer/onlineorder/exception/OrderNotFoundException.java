package com.laioffer.onlineorder.exception;


/** 订单不存在，或者不属于当前用户；由 GlobalExceptionHandler 转成 404 Not Found */
public class OrderNotFoundException extends RuntimeException {


    public OrderNotFoundException(long orderId) {
        super("Order not found: " + orderId);
    }
}
