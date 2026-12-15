package com.uxplima.shop.adapter.outbound.item;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.block.banner.Pattern;
import org.bukkit.enchantments.Enchantment;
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
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.potion.PotionEffect;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.uxplima.shop.application.port.Signatures;
import com.uxplima.shop.domain.ItemDefinition;
import com.uxplima.shop.domain.ItemSignature;
import com.uxplima.shop.domain.MetaField;

public final class BukkitSignatures implements Signatures {

    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();

    private final Map<ItemDefinition, ItemSignature> known = new ConcurrentHashMap<>();

    @Override
    public ItemSignature of(ItemDefinition definition) {
        Objects.requireNonNull(definition, "definition");
        return known.computeIfAbsent(
                definition,
                described -> ItemStacks.build(described)
                        .map(BukkitSignatures::of)
                        .orElseGet(() -> ItemSignature.of(described.material())));
    }

    public void reload() {
        known.clear();
    }

    public static ItemSignature of(ItemStack stack) {
        Objects.requireNonNull(stack, "stack");
        String material = stack.getType().key().value();
        Map<String, String> fields = new TreeMap<>();
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return new ItemSignature(material, fields);
        }
        text(meta, fields);
        enchants(meta, fields);
        scalars(stack, meta, fields);
        potion(meta, fields);
        extras(meta, fields);
        return new ItemSignature(material, fields);
    }

    private static void text(ItemMeta meta, Map<String, String> fields) {
        Component name = meta.displayName();
        if (name != null) {
            fields.put(MetaField.NAME, PLAIN.serialize(name));
        }
        List<Component> lore = meta.lore();
        if (lore != null && !lore.isEmpty()) {
            List<String> lines = new ArrayList<>(lore.size());
            for (Component line : lore) {
                lines.add(PLAIN.serialize(line));
            }
            fields.put(MetaField.LORE, String.join("\n", lines));
        }
    }

    private static void enchants(ItemMeta meta, Map<String, String> fields) {
        if (meta.hasEnchants()) {
            fields.put(MetaField.ENCHANTS, written(meta.getEnchants()));
        }
        if (meta instanceof EnchantmentStorageMeta book && book.hasStoredEnchants()) {
            fields.put(MetaField.STORED_ENCHANTS, written(book.getStoredEnchants()));
        }
    }

    private static void scalars(ItemStack stack, ItemMeta meta, Map<String, String> fields) {
        CustomModelData model = stack.getData(DataComponentTypes.CUSTOM_MODEL_DATA);
        if (model != null) {
            fields.put(
                    MetaField.CUSTOM_MODEL_DATA,
                    model.floats() + "|" + model.flags() + "|" + model.strings() + "|" + model.colors());
        }
        if (meta.isUnbreakable()) {
            fields.put(MetaField.UNBREAKABLE, "true");
        }
        if (meta instanceof Damageable damageable && damageable.hasDamage()) {
            fields.put(MetaField.DAMAGE, Integer.toString(damageable.getDamage()));
        }
        if (meta.hasItemModel()) {
            fields.put(MetaField.MODEL, String.valueOf(meta.getItemModel()));
        }
        if (meta instanceof SkullMeta skull && skull.getPlayerProfile() != null) {
            fields.put(MetaField.HEAD, String.valueOf(skull.getPlayerProfile().getName()));
        }
        if (stack.getType().isAir()) {
            fields.clear();
        }
    }

    private static void potion(ItemMeta meta, Map<String, String> fields) {
        if (!(meta instanceof PotionMeta potion)) {
            return;
        }
        if (potion.hasBasePotionType()) {
            fields.put(MetaField.POTION, String.valueOf(potion.getBasePotionType()));
        }
        if (potion.hasCustomEffects()) {
            List<String> effects = new ArrayList<>();
            for (PotionEffect effect : potion.getCustomEffects()) {
                effects.add(effect.getType().key().value() + ":" + effect.getAmplifier() + ":" + effect.getDuration());
            }
            effects.sort(String::compareTo);
            fields.put(MetaField.POTION_EFFECTS, String.join(";", effects));
        }
        if (potion.hasColor()) {
            fields.put(MetaField.COLOUR, hex(potion.getColor()));
        }
    }

    private static void extras(ItemMeta meta, Map<String, String> fields) {
        if (meta instanceof LeatherArmorMeta leather) {
            fields.put(MetaField.COLOUR, hex(leather.getColor()));
        }
        if (meta instanceof ArmorMeta armour && armour.hasTrim()) {
            ArmorTrim trim = armour.getTrim();
            fields.put(
                    MetaField.TRIM,
                    named(RegistryKey.TRIM_MATERIAL, trim.getMaterial()) + "/"
                            + named(RegistryKey.TRIM_PATTERN, trim.getPattern()));
        }
        if (meta instanceof FireworkMeta firework) {
            List<String> effects = new ArrayList<>();
            for (FireworkEffect effect : firework.getEffects()) {
                effects.add(String.valueOf(effect.getType()));
            }
            if (!effects.isEmpty() || firework.hasPower()) {
                fields.put(MetaField.FIREWORK, firework.getPower() + ":" + String.join(",", effects));
            }
        }
        if (meta instanceof BlockStateMeta block
                && block.hasBlockState()
                && block.getBlockState() instanceof CreatureSpawner spawner
                && spawner.getSpawnedType() != null) {
            fields.put(MetaField.SPAWNER, spawner.getSpawnedType().key().value());
        }
        if (meta instanceof BannerMeta banner && !banner.getPatterns().isEmpty()) {
            List<String> patterns = new ArrayList<>();
            for (Pattern pattern : banner.getPatterns()) {
                patterns.add(pattern.getColor().name().toLowerCase(Locale.ROOT) + ":"
                        + named(RegistryKey.BANNER_PATTERN, pattern.getPattern()));
            }
            fields.put(MetaField.PATTERNS, String.join(";", patterns));
        }
    }

    private static String written(Map<Enchantment, Integer> enchants) {
        List<String> pairs = new ArrayList<>(enchants.size());
        for (Map.Entry<Enchantment, Integer> entry : enchants.entrySet()) {
            pairs.add(entry.getKey().key().value() + "=" + entry.getValue());
        }
        pairs.sort(String::compareTo);
        return String.join(";", pairs);
    }

    private static <T extends Keyed> String named(RegistryKey<T> key, T value) {
        Registry<T> registry = RegistryAccess.registryAccess().getRegistry(key);
        NamespacedKey found = registry.getKey(value);
        return found == null ? "" : found.value();
    }

    private static String hex(Color colour) {
        return String.format(Locale.ROOT, "#%06X", colour.asRGB());
    }
}
