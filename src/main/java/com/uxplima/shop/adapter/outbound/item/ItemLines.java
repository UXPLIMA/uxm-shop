package com.uxplima.shop.adapter.outbound.item;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.bukkit.inventory.ItemStack;

import com.uxplima.shop.domain.ItemSignature;

public final class ItemLines {

    private ItemLines() {}

    public static List<String> of(ItemStack stack) {
        Objects.requireNonNull(stack, "stack");
        ItemSignature signature = BukkitSignatures.of(stack);
        List<String> lines = new ArrayList<>();
        lines.add("item {");
        lines.add("  material = \"" + signature.material() + "\"");
        if (stack.getAmount() > 1) {
            lines.add("  amount = " + stack.getAmount());
        }
        for (Map.Entry<String, String> field : signature.fields().entrySet()) {
            lines.add("  " + field.getKey() + " = " + quoted(field.getValue()));
        }
        lines.add("}");
        return List.copyOf(lines);
    }

    private static String quoted(String value) {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\"";
    }
}
