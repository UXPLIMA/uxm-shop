package com.uxplima.shop.application.port;

import java.util.UUID;

import com.uxplima.shop.domain.Money;

public interface OwnerNotices {

    void tell(UUID owner, UUID buyer, String material, int quantity, Money amount, boolean bought);
}
