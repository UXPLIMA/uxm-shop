package com.uxplima.shop.adapter.outbound.item;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Color;
import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.block.banner.Pattern;
import org.bukkit.block.banner.PatternType;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.BannerMeta;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.bukkit.inventory.meta.trim.TrimPattern;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;

import com.uxplima.shop.domain.ItemDefinition;
import com.uxplima.shop.domain.MetaField;
import com.uxplima.uxmlib.item.ItemBuilder;
import com.uxplima.uxmlib.item.Items;
import com.uxplima.uxmlib.item.SkullData;

public final class ItemStacks {

    private static final MiniMessage MINI = MiniMessage.miniMessage();

    private ItemStacks() {}

    public static Optional<ItemStack> build(ItemDefinition definition) {
        Objects.requireNonNull(definition, "definition");
        Material material = Material.matchMaterial(definition.material());
        if (material == null || material.isAir()) {
            return Optional.empty();
        }
        ItemBuilder builder = ItemBuilder.of(material).amount(definition.amount());
        applyText(builder, definition);
        applyEnchants(builder, definition);
        applyScalars(builder, definition);
        ItemStack stack = builder.build();
        applyMeta(stack, definition);
        return Optional.of(stack);
    }

    private static void applyText(ItemBuilder builder, ItemDefinition definition) {
        String name = definition.field(MetaField.NAME);
        if (!name.isEmpty()) {
            builder.name(plain(name));
        }
        String lore = definition.field(MetaField.LORE);
        if (!lore.isEmpty()) {
            List<Component> lines = new ArrayList<>();
            for (String line : lore.split("\n", -1)) {
                lines.add(plain(line));
            }
            builder.lore(lines);
        }
    }

    private static void applyEnchants(ItemBuilder builder, ItemDefinition definition) {
        for (String pair : split(definition.field(MetaField.ENCHANTS))) {
            int equals = pair.indexOf('=');
            if (equals > 0) {
                builder.enchant(Items.enchantment(pair.substring(0, equals)), level(pair.substring(equals + 1)));
            }
        }
    }

    private static void applyScalars(ItemBuilder builder, ItemDefinition definition) {
        String model = definition.field(MetaField.CUSTOM_MODEL_DATA);
        if (!model.isEmpty()) {
            builder.customModelData(level(model));
        }
        if ("true".equals(definition.field(MetaField.UNBREAKABLE))) {
            builder.unbreakable(true);
        }
        String key = definition.field(MetaField.MODEL);
        if (!key.isEmpty()) {
            NamespacedKey named = NamespacedKey.fromString(key);
            if (named != null) {
                builder.itemModel(named);
            }
        }
        String head = definition.field(MetaField.HEAD);
        if (!head.isEmpty()) {
            builder.skull(SkullData.parse(head));
        }
    }

    private static void applyMeta(ItemStack stack, ItemDefinition definition) {
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return;
        }
        damage(meta, definition);
        potion(meta, definition);
        colour(meta, definition);
        firework(meta, definition);
        trim(meta, definition);
        spawner(meta, definition);
        patterns(meta, definition);
        storedEnchants(meta, definition);
        stack.setItemMeta(meta);
    }

    private static void damage(ItemMeta meta, ItemDefinition definition) {
        String written = definition.field(MetaField.DAMAGE);
        if (!written.isEmpty() && meta instanceof Damageable damageable) {
            damageable.setDamage(level(written));
        }
    }

    private static void potion(ItemMeta meta, ItemDefinition definition) {
        if (!(meta instanceof PotionMeta potion)) {
            return;
        }
        String base = definition.field(MetaField.POTION);
        if (!base.isEmpty()) {
            PotionType type = registry(RegistryKey.POTION).get(key(base));
            if (type != null) {
                potion.setBasePotionType(type);
            }
        }
        for (String written : split(definition.field(MetaField.POTION_EFFECTS))) {
            effect(written).ifPresent(applied -> potion.addCustomEffect(applied, true));
        }
    }

    private static Optional<PotionEffect> effect(String written) {
        String[] parts = written.split(":", -1);
        if (parts.length != 3) {
            return Optional.empty();
        }
        PotionEffectType type = registry(RegistryKey.MOB_EFFECT).get(key(parts[0]));
        return type == null ? Optional.empty() : Optional.of(new PotionEffect(type, level(parts[2]), level(parts[1])));
    }

    private static void colour(ItemMeta meta, ItemDefinition definition) {
        String written = definition.field(MetaField.COLOUR);
        if (written.isEmpty()) {
            return;
        }
        Color colour = Color.fromRGB(Integer.parseInt(written.replace("#", ""), 16));
        if (meta instanceof LeatherArmorMeta leather) {
            leather.setColor(colour);
        } else if (meta instanceof PotionMeta potion) {
            potion.setColor(colour);
        }
    }

    private static void firework(ItemMeta meta, ItemDefinition definition) {
        String written = definition.field(MetaField.FIREWORK);
        if (written.isEmpty() || !(meta instanceof FireworkMeta firework)) {
            return;
        }
        String[] parts = written.split(":", -1);
        firework.setPower(level(parts[0]));
        if (parts.length < 3) {
            return;
        }
        org.bukkit.FireworkEffect.Builder effect =
                org.bukkit.FireworkEffect.builder().with(org.bukkit.FireworkEffect.Type.valueOf(upper(parts[1])));
        for (String colour : parts[2].split(",", -1)) {
            if (!colour.isBlank()) {
                effect.withColor(Color.fromRGB(Integer.parseInt(colour.replace("#", ""), 16)));
            }
        }
        firework.addEffect(effect.build());
    }

    private static void trim(ItemMeta meta, ItemDefinition definition) {
        String written = definition.field(MetaField.TRIM);
        if (written.isEmpty() || !(meta instanceof ArmorMeta armour)) {
            return;
        }
        int slash = written.indexOf('/');
        if (slash < 0) {
            return;
        }
        TrimMaterial material = registry(RegistryKey.TRIM_MATERIAL).get(key(written.substring(0, slash)));
        TrimPattern pattern = registry(RegistryKey.TRIM_PATTERN).get(key(written.substring(slash + 1)));
        if (material != null && pattern != null) {
            armour.setTrim(new ArmorTrim(material, pattern));
        }
    }

    private static void spawner(ItemMeta meta, ItemDefinition definition) {
        String written = definition.field(MetaField.SPAWNER);
        if (written.isEmpty() || !(meta instanceof BlockStateMeta block) || !block.hasBlockState()) {
            return;
        }
        if (block.getBlockState() instanceof CreatureSpawner spawner) {
            spawner.setSpawnedType(EntityType.valueOf(upper(written)));
            block.setBlockState(spawner);
        }
    }

    private static void patterns(ItemMeta meta, ItemDefinition definition) {
        String written = definition.field(MetaField.PATTERNS);
        if (written.isEmpty() || !(meta instanceof BannerMeta banner)) {
            return;
        }
        List<Pattern> patterns = new ArrayList<>();
        for (String pair : split(written)) {
            int colon = pair.indexOf(':');
            if (colon < 0) {
                continue;
            }
            PatternType type = registry(RegistryKey.BANNER_PATTERN).get(key(pair.substring(colon + 1)));
            if (type != null) {
                patterns.add(new Pattern(DyeColor.valueOf(upper(pair.substring(0, colon))), type));
            }
        }
        banner.setPatterns(patterns);
    }

    private static void storedEnchants(ItemMeta meta, ItemDefinition definition) {
        if (!(meta instanceof EnchantmentStorageMeta book)) {
            return;
        }
        for (String pair : split(definition.field(MetaField.STORED_ENCHANTS))) {
            int equals = pair.indexOf('=');
            if (equals > 0) {
                book.addStoredEnchant(
                        Items.enchantment(pair.substring(0, equals)), level(pair.substring(equals + 1)), true);
            }
        }
    }

    static Component plain(String text) {
        return MINI.deserialize(text).decoration(TextDecoration.ITALIC, false);
    }

    static List<String> split(String written) {
        if (written.isEmpty()) {
            return List.of();
        }
        List<String> parts = new ArrayList<>();
        for (String part : written.split(";", -1)) {
            if (!part.isBlank()) {
                parts.add(part.trim());
            }
        }
        return List.copyOf(parts);
    }

    private static int level(String written) {
        try {
            return Integer.parseInt(written.trim());
        } catch (NumberFormatException notANumber) {
            return 1;
        }
    }

    private static NamespacedKey key(String written) {
        NamespacedKey named = NamespacedKey.fromString(written.toLowerCase(Locale.ROOT));
        return named == null ? NamespacedKey.minecraft("air") : named;
    }

    private static String upper(String written) {
        return written.trim().toUpperCase(Locale.ROOT).replace("minecraft:", "");
    }

    private static <T extends org.bukkit.Keyed> org.bukkit.Registry<T> registry(RegistryKey<T> key) {
        return RegistryAccess.registryAccess().getRegistry(key);
    }
}
