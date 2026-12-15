package com.uxplima.shop.adapter.inbound.placeholder;

import java.util.Locale;
import java.util.Objects;
import java.util.function.Supplier;

import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import com.uxplima.shop.adapter.outbound.IndexedShops;
import com.uxplima.shop.application.Rules;
import com.uxplima.shop.application.port.Permissions;
import com.uxplima.shop.domain.Catalogue;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderProvider;
import org.jspecify.annotations.Nullable;

public final class ShopPlaceholders implements PlaceholderProvider {

    public static final String IDENTIFIER = "uxmshop";

    private final Supplier<Catalogue> catalogue;
    private final IndexedShops shops;
    private final Permissions permissions;
    private final Supplier<Rules> rules;

    public ShopPlaceholders(
            Supplier<Catalogue> catalogue, IndexedShops shops, Permissions permissions, Supplier<Rules> rules) {
        this.catalogue = Objects.requireNonNull(catalogue, "catalogue");
        this.shops = Objects.requireNonNull(shops, "shops");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.rules = Objects.requireNonNull(rules, "rules");
    }

    @Override
    public @Nullable String onRequest(@Nullable OfflinePlayer player, String params) {
        Objects.requireNonNull(params, "params");
        if (player == null) {
            return null;
        }
        return switch (params.toLowerCase(Locale.ROOT)) {
            case "sections" -> Integer.toString(catalogue.get().sections().size());
            case "lines" -> Integer.toString(catalogue.get().tradable().size());
            case "shops" -> Integer.toString(shops.size());
            case "my_shops" -> Integer.toString(shops.countOwnedBy(player.getUniqueId()));
            case "shop_limit" -> limitOf(player);
            default -> null;
        };
    }

    private String limitOf(OfflinePlayer player) {
        Rules current = rules.get();
        if (!(player instanceof Player online)) {
            return Integer.toString(current.shopLimitDefault());
        }
        return Integer.toString(
                permissions.numberUnder(online.getUniqueId(), current.shopLimitPrefix(), current.shopLimitDefault()));
    }
}
