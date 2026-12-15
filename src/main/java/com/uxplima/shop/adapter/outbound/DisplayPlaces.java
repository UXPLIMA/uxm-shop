package com.uxplima.shop.adapter.outbound;

import java.util.Objects;
import java.util.function.Supplier;

import com.uxplima.shop.adapter.outbound.config.MoneyText;
import com.uxplima.shop.application.port.MoneyPlaces;
import com.uxplima.shop.domain.CurrencyId;

public final class DisplayPlaces implements MoneyPlaces {

    private final Supplier<MoneyText> text;

    public DisplayPlaces(Supplier<MoneyText> text) {
        this.text = Objects.requireNonNull(text, "text");
    }

    @Override
    public int decimalsOf(CurrencyId currency) {
        return text.get().decimalsOf(currency.value());
    }
}
