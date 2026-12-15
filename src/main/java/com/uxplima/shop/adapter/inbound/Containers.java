package com.uxplima.shop.adapter.inbound;

import java.util.Objects;
import java.util.Optional;

import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;

import com.uxplima.shop.domain.ShopBlock;

public final class Containers {

    private static final int REACH = 5;

    private Containers() {}

    public static Optional<ShopBlock> lookedAt(Player player) {
        Objects.requireNonNull(player, "player");
        Block block = player.getTargetBlockExact(REACH);
        if (block == null) {
            return Optional.empty();
        }
        return isContainer(block) ? Optional.of(of(block)) : Optional.empty();
    }

    public static boolean isContainer(Block block) {
        Objects.requireNonNull(block, "block");
        BlockState state = block.getState(false);
        return state instanceof Container;
    }

    public static ShopBlock of(Block block) {
        Objects.requireNonNull(block, "block");
        return new ShopBlock(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
    }
}
