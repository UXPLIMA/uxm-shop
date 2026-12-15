package com.uxplima.shop.adapter.inbound.gui;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.shop.application.Pages;
import com.uxplima.shop.domain.Direction;
import com.uxplima.shop.domain.Money;
import com.uxplima.shop.domain.Quote;

public sealed interface Chosen {

    Direction direction();

    int amount();

    Chosen movedBy(int step);

    Optional<Quote> quote();

    String material();

    int LIMIT = 2304;

    record OfLine(Pages.Shown row, Direction direction, int amount) implements Chosen {

        public OfLine {
            Objects.requireNonNull(row, "row");
            Objects.requireNonNull(direction, "direction");
            if (amount < 1) {
                throw new IllegalArgumentException("an amount is at least one, got: " + amount);
            }
        }

        @Override
        public Chosen movedBy(int step) {
            return new OfLine(row, direction, held(amount + step));
        }

        @Override
        public Optional<Quote> quote() {
            return row.quoteFor(direction);
        }

        @Override
        public String material() {
            return row.line().icon().material();
        }
    }

    record OfOffer(Pages.OfferRow row, Direction direction, int amount) implements Chosen {

        public OfOffer {
            Objects.requireNonNull(row, "row");
            Objects.requireNonNull(direction, "direction");
            if (amount < 1) {
                throw new IllegalArgumentException("an amount is at least one, got: " + amount);
            }
        }

        @Override
        public Chosen movedBy(int step) {
            return new OfOffer(row, direction, held(amount + step));
        }

        @Override
        public Optional<Quote> quote() {
            return direction == Direction.BUY ? row.buy() : row.sell();
        }

        @Override
        public String material() {
            return row.offer().item().signature().material();
        }
    }

    default Optional<Money> unit() {
        return quote().map(one -> direction() == Direction.BUY ? one.paid() : one.received());
    }

    default Optional<Money> total() {
        return unit().map(one -> one.times(amount()));
    }

    private static int held(int wanted) {
        return Math.max(1, Math.min(LIMIT, wanted));
    }
}
