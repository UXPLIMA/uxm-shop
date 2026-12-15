package com.uxplima.shop.domain;

import java.util.Objects;
import java.util.UUID;

public record ShopId(UUID value) {

    public ShopId {
        Objects.requireNonNull(value, "value");
    }

    public static ShopId fresh() {
        return new ShopId(UUID.randomUUID());
    }

    public static ShopId of(String text) {
        return new ShopId(UUID.fromString(text));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
