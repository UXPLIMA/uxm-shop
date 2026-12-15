package com.uxplima.shop.bootstrap;

import java.util.Objects;

import com.uxplima.shop.adapter.inbound.Answers;
import com.uxplima.shop.adapter.inbound.Reports;
import com.uxplima.shop.adapter.inbound.gui.CatalogueMenus;
import com.uxplima.shop.adapter.inbound.gui.PlayerShopMenus;
import com.uxplima.shop.adapter.inbound.gui.SellWindow;
import com.uxplima.shop.adapter.outbound.IndexedShops;
import com.uxplima.shop.adapter.outbound.InteractionGuard;
import com.uxplima.shop.application.CatalogueTrade;
import com.uxplima.shop.application.OperatorPrices;
import com.uxplima.shop.application.Pages;
import com.uxplima.shop.application.PlayerShops;
import com.uxplima.shop.application.SellItems;
import com.uxplima.shop.application.ShopStock;
import com.uxplima.shop.application.ShopTrade;
import com.uxplima.shop.application.ValueOfItem;
import com.uxplima.shop.application.port.Permissions;

final class Wiring {

    record Core(
            CatalogueTrade trade,
            ShopTrade shopTrade,
            ShopStock shopStock,
            PlayerShops playerShops,
            SellItems selling,
            ValueOfItem worth,
            Pages pages,
            Reports reports,
            OperatorPrices operator,
            IndexedShops shops,
            InteractionGuard guard,
            com.uxplima.shop.application.port.KnownPlayers known,
            Permissions permissions) {

        Core {
            Objects.requireNonNull(trade, "trade");
            Objects.requireNonNull(shopTrade, "shopTrade");
            Objects.requireNonNull(shopStock, "shopStock");
            Objects.requireNonNull(playerShops, "playerShops");
            Objects.requireNonNull(selling, "selling");
            Objects.requireNonNull(worth, "worth");
            Objects.requireNonNull(pages, "pages");
            Objects.requireNonNull(reports, "reports");
            Objects.requireNonNull(operator, "operator");
            Objects.requireNonNull(shops, "shops");
            Objects.requireNonNull(guard, "guard");
            Objects.requireNonNull(known, "known");
            Objects.requireNonNull(permissions, "permissions");
        }
    }

    record Surfaces(Answers answers, CatalogueMenus catalogueMenus, PlayerShopMenus shopMenus, SellWindow sellWindow) {

        Surfaces {
            Objects.requireNonNull(answers, "answers");
            Objects.requireNonNull(catalogueMenus, "catalogueMenus");
            Objects.requireNonNull(shopMenus, "shopMenus");
            Objects.requireNonNull(sellWindow, "sellWindow");
        }
    }

    private Wiring() {}
}
