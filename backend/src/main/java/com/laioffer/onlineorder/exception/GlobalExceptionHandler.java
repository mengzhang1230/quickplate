package com.laioffer.onlineorder.exception;


import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;


import java.util.Map;


/**
 * 把业务异常统一转成对应的 HTTP 状态码和 JSON 错误信息，例如 {"error": "Email already registered: a@b.com"}。
 * 没有这个类时，这些异常会一路抛到最外层，前端只能收到 500。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {


    @ExceptionHandler(EmailAlreadyExistsException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Map<String, String> handleEmailAlreadyExists(EmailAlreadyExistsException e) {
        return Map.of("error", e.getMessage());
    }


    @ExceptionHandler(EmptyCartException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> handleEmptyCart(EmptyCartException e) {
        return Map.of("error", e.getMessage());
    }


    @ExceptionHandler(OrderNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, String> handleOrderNotFound(OrderNotFoundException e) {
        return Map.of("error", e.getMessage());
    }


    @ExceptionHandler(MenuItemNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, String> handleMenuItemNotFound(MenuItemNotFoundException e) {
        return Map.of("error", e.getMessage());
    }
}
