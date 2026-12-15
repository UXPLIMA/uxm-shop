package com.uxplima.shop.application.port;

import java.util.List;
import java.util.UUID;

import com.uxplima.shop.domain.PriceModifier;

public interface PriceModifiers {

    List<PriceModifier> of(UUID player);

    void set(UUID player, PriceModifier modifier);

    void clear(UUID player);
}
