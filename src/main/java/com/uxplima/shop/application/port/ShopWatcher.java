package com.uxplima.shop.application.port;

import com.uxplima.shop.domain.ShopId;

public interface ShopWatcher {

    void changed(ShopId shop);

    void closed(ShopId shop);

    static ShopWatcher none() {
        return new ShopWatcher() {

            @Override
            public void changed(ShopId shop) {}

            @Override
            public void closed(ShopId shop) {}
        };
    }
}
