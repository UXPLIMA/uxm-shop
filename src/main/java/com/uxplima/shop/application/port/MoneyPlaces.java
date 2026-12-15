package com.uxplima.shop.application.port;

import com.uxplima.shop.domain.CurrencyId;

public interface MoneyPlaces {

    int decimalsOf(CurrencyId currency);

    static MoneyPlaces ofTwo() {
        return currency -> 2;
    }
}
