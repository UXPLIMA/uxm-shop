package com.uxplima.shop.application.port;

import java.util.List;
import java.util.Optional;

import com.uxplima.shop.domain.CurrencyId;

public interface Currencies {

    Optional<Currency> byId(CurrencyId id);

    List<Currency> ready();

    Currency preferred();
}
