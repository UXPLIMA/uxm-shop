package com.uxplima.shop.application.port;

import java.util.List;
import java.util.Optional;

import com.uxplima.shop.domain.ItemSignature;
import com.uxplima.shop.domain.ShopId;
import com.uxplima.shop.domain.ShopOffer;

public interface Offers {

    List<ShopOffer> of(ShopId shop);

    Optional<ShopOffer> byId(long id);

    ShopOffer insert(ShopOffer offer);

    void save(ShopOffer offer);

    void delete(long id);

    List<ShopOffer> matching(ItemSignature item, int limit);
}
