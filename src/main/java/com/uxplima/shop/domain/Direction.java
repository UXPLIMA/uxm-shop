package com.uxplima.shop.domain;

public enum Direction {
    BUY,

    SELL;

    public Direction opposite() {
        return this == BUY ? SELL : BUY;
    }
}
