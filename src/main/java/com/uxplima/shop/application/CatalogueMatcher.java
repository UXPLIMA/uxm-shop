package com.uxplima.shop.application;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.shop.application.port.Catalogues;
import com.uxplima.shop.application.port.Signatures;
import com.uxplima.shop.domain.CatalogueLine;
import com.uxplima.shop.domain.Direction;
import com.uxplima.shop.domain.ItemSignature;

public final class CatalogueMatcher {

    private final Catalogues catalogues;
    private final Signatures signatures;

    public CatalogueMatcher(Catalogues catalogues, Signatures signatures) {
        this.catalogues = Objects.requireNonNull(catalogues, "catalogues");
        this.signatures = Objects.requireNonNull(signatures, "signatures");
    }

    public Optional<CatalogueLine> lineFor(ItemSignature offered, Direction direction) {
        Objects.requireNonNull(offered, "offered");
        Objects.requireNonNull(direction, "direction");
        CatalogueLine best = null;
        for (CatalogueLine line : catalogues.current().tradable()) {
            if (!line.allows(direction) || line.sold().isEmpty()) {
                continue;
            }
            if (!line.match().matches(signatures.of(line.sold().get()), offered)) {
                continue;
            }
            if (best == null || line.match().strictness() > best.match().strictness()) {
                best = line;
            }
        }
        return Optional.ofNullable(best);
    }

    public ItemSignature signatureOf(CatalogueLine line) {
        return signatures.of(line.sold().orElse(line.icon()));
    }
}
