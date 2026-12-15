package com.uxplima.shop.application.port;

import java.util.UUID;

import com.uxplima.shop.domain.CurrencyId;
import com.uxplima.shop.domain.Money;

public interface Currency {

    CurrencyId id();

    boolean isReady();

    boolean paysOffline();

    boolean isWhole();

    Money balanceOf(UUID player);

    boolean take(UUID player, Money amount);

    boolean give(UUID player, Money amount);
}
