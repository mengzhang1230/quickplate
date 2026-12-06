package com.laioffer.onlineorder.exception;


/** 购物车为空时不能下单；由 GlobalExceptionHandler 转成 400 Bad Request */
public class EmptyCartException extends RuntimeException {


    public EmptyCartException() {
        super("Cart is empty");
    }
}
