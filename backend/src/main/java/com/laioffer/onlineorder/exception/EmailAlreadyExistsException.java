package com.laioffer.onlineorder.exception;


/** 注册时邮箱已被使用；由 GlobalExceptionHandler 转成 409 Conflict */
public class EmailAlreadyExistsException extends RuntimeException {


    public EmailAlreadyExistsException(String email) {
        super("Email already registered: " + email);
    }
}
