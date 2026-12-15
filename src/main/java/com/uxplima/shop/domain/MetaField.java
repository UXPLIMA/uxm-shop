package com.uxplima.shop.domain;

import java.util.Locale;
import java.util.Set;

public final class MetaField {

    public static final String NAME = "name";

    public static final String LORE = "lore";

    public static final String ENCHANTS = "enchants";

    public static final String STORED_ENCHANTS = "stored-enchants";

    public static final String CUSTOM_MODEL_DATA = "custom-model-data";

    public static final String DAMAGE = "damage";

    public static final String UNBREAKABLE = "unbreakable";

    public static final String POTION = "potion";

    public static final String POTION_EFFECTS = "potion-effects";

    public static final String COLOUR = "colour";

    public static final String FIREWORK = "firework";

    public static final String TRIM = "trim";

    public static final String HEAD = "head";

    public static final String SPAWNER = "spawner";

    public static final String PATTERNS = "patterns";

    public static final String MODEL = "model";

    private static final Set<String> ALL = Set.of(
            NAME,
            LORE,
            ENCHANTS,
            STORED_ENCHANTS,
            CUSTOM_MODEL_DATA,
            DAMAGE,
            UNBREAKABLE,
            POTION,
            POTION_EFFECTS,
            COLOUR,
            FIREWORK,
            TRIM,
            HEAD,
            SPAWNER,
            PATTERNS,
            MODEL);

    private MetaField() {}

    public static Set<String> all() {
        return ALL;
    }

    public static boolean exists(String name) {
        return ALL.contains(name.toLowerCase(Locale.ROOT));
    }
}
