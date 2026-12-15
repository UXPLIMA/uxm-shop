package com.uxplima.shop.adapter.outbound.store;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import com.uxplima.shop.domain.ItemSignature;

final class SignatureText {

    private static final String FIELD = "\u001f";
    private static final String PAIR = "\u001e";

    private SignatureText() {}

    static String write(ItemSignature signature) {
        Objects.requireNonNull(signature, "signature");
        StringBuilder written = new StringBuilder(escaped(signature.material()));
        for (Map.Entry<String, String> field : signature.fields().entrySet()) {
            written.append(PAIR).append(escaped(field.getKey())).append(FIELD).append(escaped(field.getValue()));
        }
        return written.toString();
    }

    static ItemSignature read(String written) {
        Objects.requireNonNull(written, "written");
        String[] parts = written.split(PAIR, -1);
        Map<String, String> fields = new LinkedHashMap<>();
        for (int at = 1; at < parts.length; at++) {
            String[] pair = parts[at].split(FIELD, -1);
            if (pair.length == 2) {
                fields.put(unescaped(pair[0]), unescaped(pair[1]));
            }
        }
        return new ItemSignature(unescaped(parts[0]), fields);
    }

    private static String escaped(String value) {
        return value.replace("\\", "\\\\").replace(FIELD, "\\f").replace(PAIR, "\\p");
    }

    private static String unescaped(String value) {
        return value.replace("\\p", PAIR).replace("\\f", FIELD).replace("\\\\", "\\");
    }
}
