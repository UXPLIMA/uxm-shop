package com.uxplima.shop.application.port;

import java.util.List;
import java.util.UUID;

import com.uxplima.shop.domain.ShopId;

public interface ShopStaff {

    List<UUID> membersOf(ShopId shop);

    boolean isStaff(ShopId shop, UUID player);

    void add(ShopId shop, UUID player);

    void remove(ShopId shop, UUID player);
}
