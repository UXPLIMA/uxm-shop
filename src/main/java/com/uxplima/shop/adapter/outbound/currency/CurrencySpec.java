package com.uxplima.shop.adapter.outbound.currency;

import java.time.Duration;
import java.util.Objects;

import com.uxplima.shop.domain.CurrencyId;
import com.uxplima.uxmlib.condition.wallet.EconomyBinding;

public sealed interface CurrencySpec {

    CurrencyId id();

    int order();

    record OfItem(CurrencyId id, int order, String material) implements CurrencySpec {

        public OfItem {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(material, "material");
            if (material.isBlank()) {
                throw new IllegalArgumentException("the item currency " + id + " names no material");
            }
        }
    }

    record OfExperience(CurrencyId id, int order, ExperienceCurrency.Unit unit) implements CurrencySpec {

        public OfExperience {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(unit, "unit");
        }
    }

    record OfPlaceholder(
            CurrencyId id,
            int order,
            String placeholder,
            String take,
            String give,
            String thousands,
            boolean paysOffline,
            boolean whole)
            implements CurrencySpec {

        public OfPlaceholder {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(thousands, "thousands");
            if (placeholder == null || placeholder.isBlank()) {
                throw new IllegalArgumentException("the placeholder currency " + id + " names no placeholder");
            }
            if (take == null || take.isBlank()) {
                throw new IllegalArgumentException("the placeholder currency " + id + " names no take command");
            }
            if (give == null || give.isBlank()) {
                throw new IllegalArgumentException("the placeholder currency " + id + " names no give command");
            }
        }
    }

    record OfTreasury(CurrencyId id, int order, String named, Duration waitFor) implements CurrencySpec {

        public OfTreasury {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(named, "named");
            Objects.requireNonNull(waitFor, "waitFor");
            if (waitFor.isNegative() || waitFor.isZero()) {
                throw new IllegalArgumentException("the currency " + id + " must wait longer than nothing");
            }
        }
    }

    record OfEconomy(
            CurrencyId id, int order, EconomyBinding binding, String pool, boolean paysOffline, boolean isWhole)
            implements CurrencySpec {

        public OfEconomy {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(binding, "binding");
            Objects.requireNonNull(pool, "pool");
            pool = binding.pools().style() == EconomyBinding.Pools.Style.ONE ? "" : pool;
        }
    }
}
