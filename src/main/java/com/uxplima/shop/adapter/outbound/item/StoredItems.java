package com.uxplima.shop.adapter.outbound.item;

import java.util.Objects;
import java.util.Optional;

import org.bukkit.inventory.ItemStack;

import com.uxplima.shop.domain.StoredItem;
import com.uxplima.uxmlib.item.ItemSerialization;

public final class StoredItems {

    private StoredItems() {}

    public static StoredItem of(ItemStack stack) {
        Objects.requireNonNull(stack, "stack");
        ItemStack one = stack.clone();
        one.setAmount(1);
        return new StoredItem(ItemSerialization.toCompressedBase64(one), BukkitSignatures.of(one));
    }

    public static Optional<ItemStack> read(StoredItem item, int amount) {
        Objects.requireNonNull(item, "item");
        if (amount < 1) {
            throw new IllegalArgumentException("an amount is at least one, got: " + amount);
        }
        try {
            ItemStack stack = ItemSerialization.fromCompressedBase64(item.encoded());
            stack.setAmount(amount);
            return Optional.of(stack);
        } catch (RuntimeException unreadable) {
            return Optional.empty();
        }
    }
}
