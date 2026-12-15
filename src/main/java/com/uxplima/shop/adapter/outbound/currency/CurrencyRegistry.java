package com.uxplima.shop.adapter.outbound.currency;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.shop.application.port.Currencies;
import com.uxplima.shop.application.port.Currency;
import com.uxplima.shop.domain.CurrencyId;

public final class CurrencyRegistry implements Currencies {

    private final List<Currency> inOrder;
    private final Map<CurrencyId, Currency> byId;

    public CurrencyRegistry(List<Currency> inOrder) {
        Objects.requireNonNull(inOrder, "inOrder");
        if (inOrder.isEmpty()) {
            throw new IllegalArgumentException("a shop needs at least one currency");
        }
        Map<CurrencyId, Currency> index = new LinkedHashMap<>();
        for (Currency currency : inOrder) {
            Currency clash = index.put(currency.id(), currency);
            if (clash != null) {
                throw new IllegalArgumentException("two currencies share the id " + currency.id());
            }
        }
        this.inOrder = List.copyOf(inOrder);
        this.byId = Map.copyOf(index);
    }

    @Override
    public Optional<Currency> byId(CurrencyId id) {
        Objects.requireNonNull(id, "id");
        return Optional.ofNullable(byId.get(id)).filter(Currency::isReady);
    }

    @Override
    public List<Currency> ready() {
        List<Currency> usable = new ArrayList<>();
        for (Currency currency : inOrder) {
            if (currency.isReady()) {
                usable.add(currency);
            }
        }
        return List.copyOf(usable);
    }

    @Override
    public Currency preferred() {
        for (Currency currency : inOrder) {
            if (currency.isReady()) {
                return currency;
            }
        }
        return inOrder.get(0);
    }
}
