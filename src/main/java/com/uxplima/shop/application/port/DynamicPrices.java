package com.uxplima.shop.application.port;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.shop.domain.DynamicPrice;
import com.uxplima.shop.domain.LineId;
import com.uxplima.shop.domain.SectionId;

public interface DynamicPrices {

    record Held(DynamicPrice price, Instant normalisedAt) {

        public Held {
            Objects.requireNonNull(price, "price");
            Objects.requireNonNull(normalisedAt, "normalisedAt");
        }

        public static Held base(Instant now) {
            return new Held(DynamicPrice.base(), now);
        }
    }

    Optional<Held> find(SectionId section, LineId line);

    void reset(SectionId section, LineId line);
}
