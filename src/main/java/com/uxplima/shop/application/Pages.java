package com.uxplima.shop.application;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import java.util.function.Supplier;

import com.uxplima.shop.application.port.Catalogues;
import com.uxplima.shop.application.port.Offers;
import com.uxplima.shop.application.port.Permissions;
import com.uxplima.shop.application.port.ShopStaff;
import com.uxplima.shop.application.port.Shops;
import com.uxplima.shop.domain.CatalogueLine;
import com.uxplima.shop.domain.Direction;
import com.uxplima.shop.domain.PlayerShop;
import com.uxplima.shop.domain.Quote;
import com.uxplima.shop.domain.Section;
import com.uxplima.shop.domain.SectionId;
import com.uxplima.shop.domain.ShopId;
import com.uxplima.shop.domain.ShopOffer;

public final class Pages {

    public record Shown(
            CatalogueLine line,
            Optional<Quote> buy,
            Optional<Quote> sell,
            StockKeeper.Availability buyLeft,
            StockKeeper.Availability sellLeft) {

        public Shown {
            Objects.requireNonNull(line, "line");
            Objects.requireNonNull(buy, "buy");
            Objects.requireNonNull(sell, "sell");
            Objects.requireNonNull(buyLeft, "buyLeft");
            Objects.requireNonNull(sellLeft, "sellLeft");
        }

        public Optional<Quote> quoteFor(Direction direction) {
            return direction == Direction.BUY ? buy : sell;
        }

        public StockKeeper.Availability leftFor(Direction direction) {
            return direction == Direction.BUY ? buyLeft : sellLeft;
        }
    }

    public record SectionPage(Section section, List<Shown> rows) {

        public SectionPage {
            Objects.requireNonNull(section, "section");
            rows = List.copyOf(Objects.requireNonNull(rows, "rows"));
        }
    }

    public record OfferRow(ShopOffer offer, Optional<Quote> buy, Optional<Quote> sell) {

        public OfferRow {
            Objects.requireNonNull(offer, "offer");
            Objects.requireNonNull(buy, "buy");
            Objects.requireNonNull(sell, "sell");
        }
    }

    public record ShopPage(PlayerShop shop, List<OfferRow> rows, boolean owner, boolean staff) {

        public ShopPage {
            Objects.requireNonNull(shop, "shop");
            rows = List.copyOf(Objects.requireNonNull(rows, "rows"));
        }

        public boolean mayWork() {
            return owner || staff;
        }
    }

    private final Catalogues catalogues;
    private final Prices prices;
    private final StockKeeper stock;
    private final Permissions permissions;
    private final Shops shops;
    private final Offers offers;
    private final ShopStaff staff;
    private final Supplier<Instant> clock;

    public Pages(
            Catalogues catalogues,
            Prices prices,
            StockKeeper stock,
            Permissions permissions,
            Shops shops,
            Offers offers,
            ShopStaff staff,
            Supplier<Instant> clock) {
        this.catalogues = Objects.requireNonNull(catalogues, "catalogues");
        this.prices = Objects.requireNonNull(prices, "prices");
        this.stock = Objects.requireNonNull(stock, "stock");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.shops = Objects.requireNonNull(shops, "shops");
        this.offers = Objects.requireNonNull(offers, "offers");
        this.staff = Objects.requireNonNull(staff, "staff");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public List<Section> sectionsFor(UUID player) {
        Objects.requireNonNull(player, "player");
        List<Section> allowed = new ArrayList<>();
        for (Section section : catalogues.current().sections()) {
            if (mayOpen(player, section)) {
                allowed.add(section);
            }
        }
        return List.copyOf(allowed);
    }

    public Access accessTo(UUID player, SectionId id) {
        Objects.requireNonNull(player, "player");
        return catalogues
                .current()
                .section(id)
                .map(section -> mayOpen(player, section) ? Access.OPEN : Access.DENIED)
                .orElse(Access.UNKNOWN);
    }

    private boolean mayOpen(UUID player, Section section) {
        return section.permission().isEmpty()
                || permissions.has(player, section.permission().get());
    }

    public enum Access {
        OPEN,
        DENIED,
        UNKNOWN
    }

    public Optional<SectionPage> pageOf(UUID player, SectionId id) {
        Objects.requireNonNull(player, "player");
        Optional<Section> section = catalogues.current().section(id);
        if (section.isEmpty() || !mayOpen(player, section.get())) {
            return Optional.empty();
        }
        List<CatalogueLine> lines = section.get()
                .rotation()
                .map(rotation -> rotation.choose(section.get().lines(), new Random(rotation.windowAt(clock.get()))))
                .orElseGet(section.get()::lines);
        List<Shown> rows = new ArrayList<>(lines.size());
        for (CatalogueLine line : lines) {
            if (line.permission().isPresent()
                    && !permissions.has(player, line.permission().get())) {
                continue;
            }
            rows.add(shownOf(player, line));
        }
        return Optional.of(new SectionPage(section.get(), rows));
    }

    public Optional<Shown> lineOf(UUID player, SectionId section, com.uxplima.shop.domain.LineId line) {
        return catalogues.current().line(section, line).map(found -> shownOf(player, found));
    }

    public Optional<ShopPage> shopOf(UUID viewer, ShopId id) {
        Objects.requireNonNull(viewer, "viewer");
        Optional<PlayerShop> shop = shops.byId(id);
        if (shop.isEmpty()) {
            return Optional.empty();
        }
        List<OfferRow> rows = new ArrayList<>();
        for (ShopOffer offer : offers.of(id)) {
            rows.add(new OfferRow(
                    offer,
                    prices.quote(viewer, offer, Direction.BUY, 1),
                    prices.quote(viewer, offer, Direction.SELL, 1)));
        }
        return Optional.of(new ShopPage(shop.get(), rows, shop.get().isOwnedBy(viewer), staff.isStaff(id, viewer)));
    }

    private Shown shownOf(UUID player, CatalogueLine line) {
        return new Shown(
                line,
                prices.quote(player, line, Direction.BUY, 1),
                prices.quote(player, line, Direction.SELL, 1),
                stock.availableOf(player, line, Direction.BUY),
                stock.availableOf(player, line, Direction.SELL));
    }
}
