package com.uxplima.shop.adapter.outbound;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import com.uxplima.shop.adapter.outbound.item.BukkitSignatures;
import com.uxplima.shop.adapter.outbound.item.ItemStacks;
import com.uxplima.shop.adapter.outbound.item.StoredItems;
import com.uxplima.shop.adapter.outbound.region.OnlinePlayers;
import com.uxplima.shop.adapter.outbound.region.RegionCall;
import com.uxplima.shop.application.port.Inventories;
import com.uxplima.shop.domain.ItemDefinition;
import com.uxplima.shop.domain.ItemSignature;
import com.uxplima.shop.domain.MatchMode;
import com.uxplima.shop.domain.StoredItem;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class BukkitInventories implements Inventories {

    private final OnlinePlayers players;
    private final Scheduler scheduler;

    public BukkitInventories(OnlinePlayers players, Scheduler scheduler) {
        this.players = Objects.requireNonNull(players, "players");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Override
    public Optional<StoredItem> inHand(UUID player) {
        return on(player, online -> {
            ItemStack held = online.getInventory().getItemInMainHand();
            return held.getType().isAir() ? null : StoredItems.of(held);
        });
    }

    @Override
    public List<StoredItem> contentsOf(UUID player) {
        return on(player, online -> {
                    List<StoredItem> found = new ArrayList<>();
                    List<ItemSignature> seen = new ArrayList<>();
                    for (ItemStack stack : online.getInventory().getStorageContents()) {
                        if (stack == null || stack.getType().isAir()) {
                            continue;
                        }
                        StoredItem item = StoredItems.of(stack);
                        if (!seen.contains(item.signature())) {
                            seen.add(item.signature());
                            found.add(item);
                        }
                    }
                    return List.copyOf(found);
                })
                .orElse(List.of());
    }

    @Override
    public int count(UUID player, ItemSignature item, MatchMode match) {
        return on(player, online -> counted(online, item, match)).orElse(0);
    }

    @Override
    public boolean take(UUID player, ItemSignature item, MatchMode match, int quantity) {
        return on(player, online -> {
                    if (counted(online, item, match) < quantity) {
                        return false;
                    }
                    int left = quantity;
                    ItemStack[] contents = online.getInventory().getStorageContents();
                    for (int slot = 0; slot < contents.length && left > 0; slot++) {
                        ItemStack stack = contents[slot];
                        if (stack == null || !matches(stack, item, match)) {
                            continue;
                        }
                        int taken = Math.min(left, stack.getAmount());
                        left -= taken;
                        if (taken == stack.getAmount()) {
                            contents[slot] = null;
                        } else {
                            stack.setAmount(stack.getAmount() - taken);
                        }
                    }
                    online.getInventory().setStorageContents(contents);
                    return left == 0;
                })
                .orElse(false);
    }

    @Override
    public boolean hasRoomFor(UUID player, ItemDefinition item, int quantity) {
        Optional<ItemStack> built = ItemStacks.build(item);
        return built.isPresent() && room(player, built.get(), quantity);
    }

    @Override
    public boolean give(UUID player, ItemDefinition item, int quantity) {
        Optional<ItemStack> built = ItemStacks.build(item);
        return built.isPresent() && hand(player, built.get(), quantity);
    }

    @Override
    public boolean giveStored(UUID player, StoredItem item, int quantity) {
        Optional<ItemStack> read = StoredItems.read(item, 1);
        return read.isPresent() && hand(player, read.get(), quantity);
    }

    @Override
    public boolean hasRoomForStored(UUID player, StoredItem item, int quantity) {
        Optional<ItemStack> read = StoredItems.read(item, 1);
        return read.isPresent() && room(player, read.get(), quantity);
    }

    @Override
    public boolean takeStored(UUID player, StoredItem item, MatchMode match, int quantity) {
        return take(player, item.signature(), match, quantity);
    }

    private boolean room(UUID player, ItemStack one, int quantity) {
        return on(player, online -> {
                    org.bukkit.inventory.Inventory copy = org.bukkit.Bukkit.createInventory(null, 36);
                    copy.setContents(online.getInventory().getStorageContents());
                    return copy.addItem(stacks(one, quantity)).isEmpty();
                })
                .orElse(false);
    }

    private boolean hand(UUID player, ItemStack one, int quantity) {
        return on(player, online -> {
                    Map<Integer, ItemStack> left =
                            new HashMap<>(online.getInventory().addItem(stacks(one, quantity)));
                    for (ItemStack rest : left.values()) {
                        online.getWorld().dropItemNaturally(online.getLocation(), rest);
                    }
                    return true;
                })
                .orElse(false);
    }

    private static ItemStack[] stacks(ItemStack one, int quantity) {
        int max = Math.max(1, one.getMaxStackSize());
        List<ItemStack> stacks = new ArrayList<>();
        int left = quantity;
        while (left > 0) {
            ItemStack piece = one.clone();
            piece.setAmount(Math.min(max, left));
            stacks.add(piece);
            left -= piece.getAmount();
        }
        return stacks.toArray(ItemStack[]::new);
    }

    private static int counted(Player player, ItemSignature item, MatchMode match) {
        int total = 0;
        for (ItemStack stack : player.getInventory().getStorageContents()) {
            if (stack != null && matches(stack, item, match)) {
                total += stack.getAmount();
            }
        }
        return total;
    }

    private static boolean matches(ItemStack stack, ItemSignature item, MatchMode match) {
        return !stack.getType().isAir() && match.matches(item, BukkitSignatures.of(stack));
    }

    private <T> Optional<T> on(UUID player, Function<Player, T> work) {
        Objects.requireNonNull(player, "player");
        return players.byId(player).flatMap(online -> RegionCall.on(scheduler, online, () -> work.apply(online)));
    }
}
