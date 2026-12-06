package com.laioffer.onlineorder.exception;


/** 菜品不存在；由 GlobalExceptionHandler 转成 404 Not Found */
public class MenuItemNotFoundException extends RuntimeException {


    public MenuItemNotFoundException(long menuItemId) {
        super("Menu item not found: " + menuItemId);
    }
}
