package com.uxplima.shop.adapter.inbound.listener;

import java.util.Objects;
import java.util.Optional;

import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.uxplima.shop.adapter.inbound.Containers;
import com.uxplima.shop.adapter.inbound.gui.PlayerShopMenus;
import com.uxplima.shop.adapter.inbound.gui.SellWindow;
import com.uxplima.shop.adapter.outbound.IndexedShops;
import com.uxplima.shop.adapter.outbound.InteractionGuard;
import com.uxplima.shop.application.message.Keys;
import com.uxplima.shop.domain.PlayerShop;
import com.uxplima.shop.domain.ShopBlock;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.message.Messages;

public final class ShopListener implements Listener {

    public static final String BROWSE = "uxmshop.shops";

    private final IndexedShops shops;
    private final InteractionGuard guard;
    private final PlayerShopMenus menus;
    private final SellWindow sellWindow;
    private final Messages messages;
    private final Scheduler scheduler;

    public ShopListener(
            IndexedShops shops,
            InteractionGuard guard,
            PlayerShopMenus menus,
            SellWindow sellWindow,
            Messages messages,
            Scheduler scheduler) {
        this.shops = Objects.requireNonNull(shops, "shops");
        this.guard = Objects.requireNonNull(guard, "guard");
        this.menus = Objects.requireNonNull(menus, "menus");
        this.sellWindow = Objects.requireNonNull(sellWindow, "sellWindow");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onOpen(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getPlayer().isSneaking()) {
            return;
        }
        Block block = event.getClickedBlock();
        if (block == null || !Containers.isContainer(block)) {
            return;
        }
        ShopBlock where = Containers.of(block);
        if (!shops.hasShopAt(where)) {
            return;
        }
        event.setCancelled(true);
        Player player = event.getPlayer();
        scheduler.async(() -> {
            Optional<PlayerShop> shop = shops.at(where);
            scheduler.entity(player, () -> {
                if (!player.isOnline()) {
                    return;
                }
                if (shop.isEmpty()) {
                    messages.send(player, Keys.UNKNOWN_SHOP);
                    return;
                }
                if (!shop.get().owner().equals(player.getUniqueId()) && !player.hasPermission(BROWSE)) {
                    messages.send(player, Keys.COMMAND_NO_PERMISSION);
                    return;
                }
                menus.openShop(player, shop.get().id());
            });
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTouch(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Block block = event.getClickedBlock();
        if (block != null && Containers.isContainer(block)) {
            guard.touched(event.getPlayer().getUniqueId(), Containers.of(block));
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        ShopBlock where = Containers.of(event.getBlock());
        if (!shops.hasShopAt(where)) {
            return;
        }
        event.setCancelled(true);
        messages.send(event.getPlayer(), Keys.SHOP_BLOCK_PROTECTED);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        guard.forget(event.getPlayer().getUniqueId());
        sellWindow.forget(event.getPlayer().getUniqueId());
    }
}
