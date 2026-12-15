package com.uxplima.shop.domain;

import java.util.Objects;

public record StoredItem(String encoded, ItemSignature signature) {

    public StoredItem {
        Objects.requireNonNull(encoded, "encoded");
        Objects.requireNonNull(signature, "signature");
        if (encoded.isBlank()) {
            throw new IllegalArgumentException("a stored item carries no bytes");
        }
    }
}
