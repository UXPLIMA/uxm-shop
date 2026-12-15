package com.uxplima.shop.application;

import java.util.Objects;

import com.uxplima.shop.domain.CurrencyId;
import com.uxplima.shop.domain.PlayerShop;
import com.uxplima.shop.domain.ShopOffer;

public sealed interface ShopOutcome {

    record Opened(PlayerShop shop) implements ShopOutcome {

        public Opened {
            Objects.requireNonNull(shop, "shop");
        }
    }

    record Closed(long itemsReturned) implements ShopOutcome {}

    record OfferSaved(ShopOffer offer) implements ShopOutcome {

        public OfferSaved {
            Objects.requireNonNull(offer, "offer");
        }
    }

    record Saved() implements ShopOutcome {}

    record StaffAdded(java.util.UUID helper) implements ShopOutcome {

        public StaffAdded {
            java.util.Objects.requireNonNull(helper, "helper");
        }
    }

    record StaffRemoved(java.util.UUID helper) implements ShopOutcome {

        public StaffRemoved {
            java.util.Objects.requireNonNull(helper, "helper");
        }
    }

    record SwitchSet(PlayerShops.Switch which, boolean on) implements ShopOutcome {

        public SwitchSet {
            java.util.Objects.requireNonNull(which, "which");
        }
    }

    record OfferRemoved() implements ShopOutcome {}

    record TooManyShops(int limit) implements ShopOutcome {}

    record AlreadyAShop() implements ShopOutcome {}

    record NotYourLand() implements ShopOutcome {}

    record Unknown() implements ShopOutcome {}

    record NotAllowed() implements ShopOutcome {}

    record TooManyOffers(int limit) implements ShopOutcome {}

    record Blacklisted(String material) implements ShopOutcome {}

    record CurrencyCannotPayAway(CurrencyId currency) implements ShopOutcome {}

    record NotEnoughItems(int carried) implements ShopOutcome {}

    record NoRoom() implements ShopOutcome {}
}
