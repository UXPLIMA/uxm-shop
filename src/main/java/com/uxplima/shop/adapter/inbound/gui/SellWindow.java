package com.uxplima.shop.adapter.inbound.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import org.bukkit.Bukkit;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import net.kyori.adventure.text.Component;

import com.uxplima.shop.adapter.inbound.SellReceipt;
import com.uxplima.shop.adapter.outbound.item.BukkitSignatures;
import com.uxplima.shop.application.SellItems;
import com.uxplima.shop.application.message.Keys;
import com.uxplima.shop.domain.ItemSignature;
import com.uxplima.uxmlib.gui.style.MenuTitles;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Theme;

public final class SellWindow implements Listener {

    public static final String MENU = "sell";

    private final Set<UUID> open = ConcurrentHashMap.newKeySet();

    private final Windows windows;
    private final SellItems selling;
    private final SellReceipt receipt;
    private final Messages messages;
    private final Scheduler scheduler;
    private final Supplier<Theme> theme;

    public SellWindow(
            Windows windows,
            SellItems selling,
            SellReceipt receipt,
            Messages messages,
            Scheduler scheduler,
            Supplier<Theme> theme) {
        this.windows = Objects.requireNonNull(windows, "windows");
        this.selling = Objects.requireNonNull(selling, "selling");
        this.receipt = Objects.requireNonNull(receipt, "receipt");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.theme = Objects.requireNonNull(theme, "theme");
    }

    public void open(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        int rows = Math.max(1, Math.min(6, windows.rowsOf(MENU, 3)));
        Component title = MenuTitles.lay(
                messages.render(viewer, Keys.MENU_SELL_TITLE), theme.get().titleAlignment());
        Inventory window = Bukkit.createInventory(viewer, rows * 9, title);
        open.add(viewer.getUniqueId());
        viewer.openInventory(window);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onClose(InventoryCloseEvent event) {
        HumanEntity who = event.getPlayer();
        if (!(who instanceof Player viewer) || !open.remove(viewer.getUniqueId())) {
            return;
        }
        List<ItemSignature> offered = new ArrayList<>();
        for (ItemStack stack : event.getInventory().getContents()) {
            if (stack == null || stack.getType().isAir()) {
                continue;
            }
            ItemSignature signature = BukkitSignatures.of(stack);
            if (!offered.contains(signature)) {
                offered.add(signature);
            }
            for (ItemStack rest : viewer.getInventory().addItem(stack).values()) {
                viewer.getWorld().dropItemNaturally(viewer.getLocation(), rest);
            }
        }
        event.getInventory().clear();
        if (offered.isEmpty()) {
            messages.send(viewer, Keys.SELL_WINDOW_EMPTY);
            return;
        }
        scheduler.async(() -> {
            SellItems.Result result = selling.sell(viewer.getUniqueId(), offered);
            scheduler.entity(viewer, () -> {
                if (viewer.isOnline()) {
                    receipt.say(viewer, result);
                }
            });
        });
    }

    public void forget(UUID player) {
        open.remove(player);
    }
}
