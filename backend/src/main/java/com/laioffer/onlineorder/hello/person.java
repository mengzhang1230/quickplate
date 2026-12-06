package com.laioffer.onlineorder.hello;

public record person(
        String name,
        String company,
        Address homeAddress,
        Book favoriteBook
) {
}

