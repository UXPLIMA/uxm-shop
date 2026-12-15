package com.uxplima.shop.application;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import com.uxplima.shop.domain.RankBonus;

public record Rules(
        BigDecimal catalogueTax,
        BigDecimal shopTax,
        String taxBypass,
        List<RankBonus> ranks,
        Set<String> blacklist,
        String blacklistBypass,
        int shopLimitDefault,
        String shopLimitPrefix,
        int offersPerShop,
        int sellAllLimit) {

    public Rules {
        Objects.requireNonNull(catalogueTax, "catalogueTax");
        Objects.requireNonNull(shopTax, "shopTax");
        Objects.requireNonNull(taxBypass, "taxBypass");
        Objects.requireNonNull(blacklistBypass, "blacklistBypass");
        Objects.requireNonNull(shopLimitPrefix, "shopLimitPrefix");
        ranks = List.copyOf(Objects.requireNonNull(ranks, "ranks"));
        Objects.requireNonNull(blacklist, "blacklist");
        if (catalogueTax.signum() < 0 || shopTax.signum() < 0) {
            throw new IllegalArgumentException("a tax must not be negative");
        }
        if (catalogueTax.compareTo(HUNDRED) > 0 || shopTax.compareTo(HUNDRED) > 0) {
            throw new IllegalArgumentException("a tax of more than everything would owe the player money");
        }
        if (offersPerShop < 1) {
            throw new IllegalArgumentException("a shop holds at least one offer, got: " + offersPerShop);
        }
        if (sellAllLimit < 1) {
            throw new IllegalArgumentException("a sell must move at least one item, got: " + sellAllLimit);
        }
        Set<String> lowered = new java.util.TreeSet<>();
        for (String material : blacklist) {
            lowered.add(material.toLowerCase(Locale.ROOT));
        }
        blacklist = Set.copyOf(lowered);
    }

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    public static Rules defaults() {
        return new Rules(
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                "uxmshop.bypass.tax",
                List.of(),
                Set.of(),
                "uxmshop.bypass.blacklist",
                3,
                "uxmshop.shops",
                27,
                2304);
    }

    public boolean isBlacklisted(String material) {
        return blacklist.contains(material.toLowerCase(Locale.ROOT));
    }

    public String bypassNodeFor(String material) {
        return blacklistBypass + "." + material.toLowerCase(Locale.ROOT);
    }
}
