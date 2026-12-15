package com.uxplima.shop.adapter.outbound.content;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import com.uxplima.shop.domain.Catalogue;
import com.uxplima.shop.domain.CatalogueLine;
import com.uxplima.shop.domain.CurrencyId;
import com.uxplima.shop.domain.ItemDefinition;
import com.uxplima.shop.domain.LineId;
import com.uxplima.shop.domain.LineKind;
import com.uxplima.shop.domain.Localised;
import com.uxplima.shop.domain.MatchMode;
import com.uxplima.shop.domain.Money;
import com.uxplima.shop.domain.Section;
import com.uxplima.shop.domain.SectionId;
import com.uxplima.shop.domain.StockLimits;

public final class CatalogueEditor {

    public sealed interface Result {

        record Written(String file) implements Result {}

        record NoSection(SectionId section) implements Result {}

        record NoLine(LineId line) implements Result {}

        record Exists(SectionId section) implements Result {}

        record Failed(String file, String reason) implements Result {}
    }

    private final SectionWriter writer;
    private final Supplier<Catalogue> catalogue;
    private final Runnable afterWrite;

    public CatalogueEditor(SectionWriter writer, Supplier<Catalogue> catalogue, Runnable afterWrite) {
        this.writer = Objects.requireNonNull(writer, "writer");
        this.catalogue = Objects.requireNonNull(catalogue, "catalogue");
        this.afterWrite = Objects.requireNonNull(afterWrite, "afterWrite");
    }

    public Result createSection(SectionId id, ItemDefinition icon, CurrencyId currency) {
        if (catalogue.get().section(id).isPresent()) {
            return new Result.Exists(id);
        }
        Section made = new Section(
                id,
                nextOrder(),
                "section",
                icon,
                Localised.of(id.value()),
                Localised.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                List.of());
        return save(made);
    }

    public Result addLine(
            SectionId id,
            LineId line,
            ItemDefinition item,
            Optional<Money> buy,
            Optional<Money> sell,
            CurrencyId currency,
            MatchMode match) {
        Optional<Section> section = catalogue.get().section(id);
        if (section.isEmpty()) {
            return new Result.NoSection(id);
        }
        List<CatalogueLine> lines = new ArrayList<>(section.get().lines());
        lines.removeIf(existing -> existing.id().equals(line));
        lines.add(new CatalogueLine(
                id,
                line,
                nextOrderIn(section.get()),
                new LineKind.Product(item),
                item,
                Localised.of(line.value()),
                Localised.empty(),
                buy,
                sell,
                currency,
                match,
                StockLimits.none(),
                StockLimits.none(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                List.of(),
                List.of()));
        return save(withLines(section.get(), lines));
    }

    public Result reprice(SectionId id, LineId line, Optional<Money> buy, Optional<Money> sell) {
        return change(
                id,
                line,
                existing -> new CatalogueLine(
                        existing.section(),
                        existing.id(),
                        existing.order(),
                        existing.kind(),
                        existing.icon(),
                        existing.name(),
                        existing.description(),
                        buy,
                        sell,
                        existing.currency(),
                        existing.match(),
                        existing.buyStock(),
                        existing.sellStock(),
                        existing.band(),
                        existing.floor(),
                        existing.ceiling(),
                        existing.permission(),
                        existing.conditions(),
                        existing.actions()));
    }

    public Result rematch(SectionId id, LineId line, MatchMode match) {
        return change(
                id,
                line,
                existing -> new CatalogueLine(
                        existing.section(),
                        existing.id(),
                        existing.order(),
                        existing.kind(),
                        existing.icon(),
                        existing.name(),
                        existing.description(),
                        existing.buy(),
                        existing.sell(),
                        existing.currency(),
                        match,
                        existing.buyStock(),
                        existing.sellStock(),
                        existing.band(),
                        existing.floor(),
                        existing.ceiling(),
                        existing.permission(),
                        existing.conditions(),
                        existing.actions()));
    }

    public Result removeLine(SectionId id, LineId line) {
        Optional<Section> section = catalogue.get().section(id);
        if (section.isEmpty()) {
            return new Result.NoSection(id);
        }
        if (section.get().line(line).isEmpty()) {
            return new Result.NoLine(line);
        }
        List<CatalogueLine> lines = new ArrayList<>(section.get().lines());
        lines.removeIf(existing -> existing.id().equals(line));
        return save(withLines(section.get(), lines));
    }

    private Result change(SectionId id, LineId line, java.util.function.UnaryOperator<CatalogueLine> work) {
        Optional<Section> section = catalogue.get().section(id);
        if (section.isEmpty()) {
            return new Result.NoSection(id);
        }
        Optional<CatalogueLine> existing = section.get().line(line);
        if (existing.isEmpty()) {
            return new Result.NoLine(line);
        }
        List<CatalogueLine> lines = new ArrayList<>(section.get().lines());
        lines.removeIf(one -> one.id().equals(line));
        lines.add(work.apply(existing.get()));
        return save(withLines(section.get(), lines));
    }

    private Result save(Section section) {
        String file = section.id().value() + ".conf";
        try {
            writer.write(section);
        } catch (IOException | RuntimeException unwritable) {
            return new Result.Failed(file, String.valueOf(unwritable.getMessage()));
        }
        afterWrite.run();
        return new Result.Written(file);
    }

    private static Section withLines(Section section, List<CatalogueLine> lines) {
        return new Section(
                section.id(),
                section.order(),
                section.menu(),
                section.icon(),
                section.name(),
                section.description(),
                section.permission(),
                section.buyPermission(),
                section.sellPermission(),
                section.band(),
                section.rotation(),
                lines);
    }

    private int nextOrder() {
        int highest = 0;
        for (Section section : catalogue.get().sections()) {
            highest = Math.max(highest, section.order());
        }
        return highest + 10;
    }

    private static int nextOrderIn(Section section) {
        int highest = 0;
        for (CatalogueLine line : section.lines()) {
            highest = Math.max(highest, line.order());
        }
        return highest + 10;
    }
}
