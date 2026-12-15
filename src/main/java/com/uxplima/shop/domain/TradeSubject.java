package com.uxplima.shop.domain;

import java.util.Objects;

public sealed interface TradeSubject {

    String kind();

    String first();

    String second();

    record OfCatalogue(SectionId section, LineId line) implements TradeSubject {

        public OfCatalogue {
            Objects.requireNonNull(section, "section");
            Objects.requireNonNull(line, "line");
        }

        @Override
        public String kind() {
            return "catalogue";
        }

        @Override
        public String first() {
            return section.value();
        }

        @Override
        public String second() {
            return line.value();
        }
    }

    record OfShop(ShopId shop, long offer) implements TradeSubject {

        public OfShop {
            Objects.requireNonNull(shop, "shop");
        }

        @Override
        public String kind() {
            return "shop";
        }

        @Override
        public String first() {
            return shop.toString();
        }

        @Override
        public String second() {
            return Long.toString(offer);
        }
    }
}
