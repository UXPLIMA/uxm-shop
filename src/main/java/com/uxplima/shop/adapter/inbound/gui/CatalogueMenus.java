package com.uxplima.shop.adapter.inbound.gui;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.uxplima.shop.adapter.inbound.Answers;
import com.uxplima.shop.adapter.outbound.config.MoneyText;
import com.uxplima.shop.application.CatalogueTrade;
import com.uxplima.shop.application.Pages;
import com.uxplima.shop.application.TradeOutcome;
import com.uxplima.shop.application.message.Keys;
import com.uxplima.shop.domain.Direction;
import com.uxplima.shop.domain.LineId;
import com.uxplima.shop.domain.Money;
import com.uxplima.shop.domain.Quote;
import com.uxplima.shop.domain.Section;
import com.uxplima.shop.domain.SectionId;
import com.uxplima.uxmlib.common.Durations;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.message.Messages;

public final class CatalogueMenus {

    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();

    public static final String HUB = "hub";

    public static final String SECTION = "section";

    public static final String QUANTITY = "quantity";

    private final Windows windows;
    private final Pages pages;
    private final CatalogueTrade trade;
    private final Answers answers;
    private final Scheduler scheduler;
    private final Supplier<MoneyText> money;
    private final Messages messages;

    public CatalogueMenus(
            MenuBindings bindings,
            Windows windows,
            Pages pages,
            CatalogueTrade trade,
            Answers answers,
            Scheduler scheduler,
            Supplier<MoneyText> money,
            Messages messages) {
        this.windows = Objects.requireNonNull(windows, "windows");
        this.pages = Objects.requireNonNull(pages, "pages");
        this.trade = Objects.requireNonNull(trade, "trade");
        this.answers = Objects.requireNonNull(answers, "answers");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.money = Objects.requireNonNull(money, "money");
        this.messages = Objects.requireNonNull(messages, "messages");

        Objects.requireNonNull(bindings, "bindings");
        bindings.list(
                "shop:sections", context -> pages.sectionsFor(context.viewer().getUniqueId()));
        bindings.list(
                "shop:lines",
                context -> context.subject(Pages.SectionPage.class).rows());

        bindings.action("shop:open", this::openClicked);
        bindings.action("shop:buy", context -> ask(context, Direction.BUY));
        bindings.action("shop:sell", context -> ask(context, Direction.SELL));
        bindings.action("shop:more", context -> move(context, step(context, 1)));
        bindings.action("shop:less", context -> move(context, -step(context, 1)));
        bindings.action("shop:confirm", this::confirm);
        bindings.action("shop:hub", context -> openHub(context.player()));
        bindings.action("shop:back", this::back);

        bindings.placeholder("icon", this::icon);
        bindings.placeholder("name", this::name);
        bindings.placeholder("description", this::description);
        bindings.placeholder("section", this::sectionName);
        bindings.placeholder("line", context -> shown(context).line().id().value());
        bindings.placeholder("price-buy", context -> price(context, Direction.BUY));
        bindings.placeholder("trades", context -> {
            Object entry = context.entry().orElse(null);
            boolean buys;
            boolean sells;
            if (entry instanceof Pages.OfferRow offer) {
                buys = offer.buy().isPresent();
                sells = offer.sell().isPresent();
            } else if (entry instanceof Pages.Shown || context.subjectRaw().orElse(null) instanceof Chosen.OfLine) {
                buys = quoteOf(context, Direction.BUY).isPresent();
                sells = quoteOf(context, Direction.SELL).isPresent();
            } else {
                return "none";
            }
            return buys && sells ? "both" : buys ? "buy" : sells ? "sell" : "none";
        });
        bindings.placeholder("price-sell", context -> price(context, Direction.SELL));
        bindings.placeholder("stock", context -> left(context, Direction.BUY));
        bindings.placeholder("wanted", context -> left(context, Direction.SELL));
        bindings.placeholder("reset", this::reset);
        bindings.placeholder(
                "amount",
                context -> Integer.toString(context.subject(Chosen.class).amount()));
        bindings.placeholder("total", this::total);
        bindings.placeholder(
                "currency", context -> shown(context).line().currency().value());
        bindings.placeholder("match", context -> shown(context).line().match().name());
        bindings.placeholder("state", this::state);
    }

    public void openHub(Player viewer) {
        windows.open(viewer, HUB, null);
    }

    public boolean hasAnythingFor(Player viewer) {
        return !pages.sectionsFor(viewer.getUniqueId()).isEmpty();
    }

    public Pages.Access accessTo(Player viewer, SectionId section) {
        return pages.accessTo(viewer.getUniqueId(), section);
    }

    public void openSection(Player viewer, SectionId section) {
        Objects.requireNonNull(viewer, "viewer");
        scheduler.async(() -> {
            Optional<Pages.SectionPage> page = pages.pageOf(viewer.getUniqueId(), section);
            scheduler.entity(viewer, () -> {
                if (!viewer.isOnline()) {
                    return;
                }
                if (page.isEmpty()) {
                    windows.open(viewer, HUB, null);
                    return;
                }
                windows.open(viewer, SECTION, page.get());
            });
        });
    }

    public void askAmount(Player viewer, SectionId section, LineId line, Direction direction) {
        scheduler.async(() -> {
            Optional<Pages.Shown> row = pages.lineOf(viewer.getUniqueId(), section, line);
            scheduler.entity(viewer, () -> {
                if (viewer.isOnline() && row.isPresent()) {
                    windows.open(viewer, QUANTITY, new Chosen.OfLine(row.get(), direction, 1));
                }
            });
        });
    }

    private void openClicked(MenuActionContext context) {
        Object row = context.context().entry().orElse(null);
        if (row instanceof Section section) {
            openSection(context.player(), section.id());
            return;
        }
        if (row instanceof Pages.Shown shown
                && shown.line().kind() instanceof com.uxplima.shop.domain.LineKind.Shortcut shortcut) {
            openSection(context.player(), shortcut.target());
        }
    }

    private void ask(MenuActionContext context, Direction direction) {
        Pages.Shown row = shown(context.context());
        if (row.quoteFor(direction).isEmpty()) {
            answers.say(context.player(), new TradeOutcome.WrongDirection());
            return;
        }
        askAmount(context.player(), row.line().section(), row.line().id(), direction);
    }

    private void move(MenuActionContext context, int step) {
        windows.open(context.player(), QUANTITY, context.subject(Chosen.class).movedBy(step));
    }

    private void confirm(MenuActionContext context) {
        if (!(context.context().subjectRaw().orElse(null) instanceof Chosen.OfLine chosen)) {
            return;
        }
        Player viewer = context.player();
        scheduler.async(() -> {
            TradeOutcome outcome =
                    trade.run(viewer.getUniqueId(), chosen.row().line(), chosen.direction(), chosen.amount());
            scheduler.entity(viewer, () -> {
                if (!viewer.isOnline()) {
                    return;
                }
                answers.say(viewer, outcome);
                openSection(viewer, chosen.row().line().section());
            });
        });
    }

    private void back(MenuActionContext context) {
        Object subject = context.context().subjectRaw().orElse(null);
        if (subject instanceof Chosen.OfLine chosen) {
            openSection(context.player(), chosen.row().line().section());
            return;
        }
        openHub(context.player());
    }

    private static int step(MenuActionContext context, int fallback) {
        try {
            return Integer.parseInt(context.arg());
        } catch (RuntimeException notANumber) {
            return fallback;
        }
    }

    private static Pages.Shown shown(MenuContext context) {
        Object entry = context.entry().orElse(null);
        if (entry instanceof Pages.Shown row) {
            return row;
        }
        return context.subject(Chosen.OfLine.class).row();
    }

    private String icon(MenuContext context) {
        Object entry = context.entry().orElse(null);
        if (entry instanceof Section section) {
            return section.icon().material();
        }
        return shown(context).line().icon().material();
    }

    private String name(MenuContext context) {
        String language = messages.localeOf(context.viewer()).toLanguageTag();
        Object entry = context.entry().orElse(null);
        if (entry instanceof Section section) {
            return section.name().line(language);
        }
        Object subject = context.subjectRaw().orElse(null);
        if (entry == null && subject instanceof Pages.SectionPage page) {
            return page.section().name().line(language);
        }
        if (entry == null && subject instanceof Chosen.OfOffer offer) {
            return offer.material();
        }
        Pages.Shown row = shown(context);
        String written = row.line().name().line(language);
        return written.isEmpty() ? row.line().icon().material() : written;
    }

    private String description(MenuContext context) {
        String language = messages.localeOf(context.viewer()).toLanguageTag();
        Object entry = context.entry().orElse(null);
        if (entry instanceof Section section) {
            return String.join("\n", section.description().lines(language));
        }
        Object subject = context.subjectRaw().orElse(null);
        if (entry == null && subject instanceof Pages.SectionPage page) {
            return String.join("\n", page.section().description().lines(language));
        }
        return String.join("\n", shown(context).line().description().lines(language));
    }

    private String sectionName(MenuContext context) {
        String language = messages.localeOf(context.viewer()).toLanguageTag();
        Object entry = context.entry().orElse(null);
        if (entry instanceof Section section) {
            return named(section, language);
        }
        Object subject = context.subjectRaw().orElse(null);
        if (subject instanceof Pages.SectionPage page) {
            return named(page.section(), language);
        }
        return shown(context).line().section().value();
    }

    private static String named(Section section, String language) {
        String written = section.name().line(language);
        return written.isEmpty() ? section.id().value() : written;
    }

    private String price(MenuContext context, Direction direction) {
        return quoteOf(context, direction)
                .map(quote ->
                        money.get().of(unitOf(quote, direction), line -> messages.expandLine(context.viewer(), line)))
                .orElseGet(() -> word(context, Keys.STATE_NONE));
    }

    private static Optional<Quote> quoteOf(MenuContext context, Direction direction) {
        if (context.entry().isEmpty() && context.subjectRaw().orElse(null) instanceof Chosen.OfOffer offer) {
            return direction == Direction.BUY ? offer.row().buy() : offer.row().sell();
        }
        return shown(context).quoteFor(direction);
    }

    private String total(MenuContext context) {
        return context.subject(Chosen.class)
                .total()
                .map(total -> money.get().of(total, line -> messages.expandLine(context.viewer(), line)))
                .orElseGet(() -> word(context, Keys.STATE_NONE));
    }

    private static Money unitOf(Quote quote, Direction direction) {
        return direction == Direction.BUY ? quote.paid() : quote.received();
    }

    private String left(MenuContext context, Direction direction) {
        Pages.Shown row = shown(context);
        return row.leftFor(direction).limited()
                ? Long.toString(row.leftFor(direction).left())
                : word(context, Keys.STATE_UNLIMITED);
    }

    private String state(MenuContext context) {
        Pages.Shown row = shown(context);
        boolean canBuy = row.buy().isPresent() && row.buyLeft().allows(1);
        boolean canSell = row.sell().isPresent() && row.sellLeft().allows(1);
        Keys said;
        if (canBuy && canSell) {
            said = Keys.STATE_BOTH;
        } else if (canBuy) {
            said = Keys.STATE_BUY_ONLY;
        } else if (canSell) {
            said = Keys.STATE_SELL_ONLY;
        } else {
            said = row.line().canBuy() || row.line().canSell() ? Keys.STATE_EMPTY : Keys.STATE_LOCKED;
        }
        return word(context, said);
    }

    private String reset(MenuContext context) {
        Pages.Shown row = shown(context);
        return row.buyLeft().limited() ? Durations.format(row.buyLeft().until()) : word(context, Keys.STATE_NONE);
    }

    private String word(MenuContext context, Keys key) {
        return PLAIN.serialize(messages.render(context.viewer(), key));
    }

    public List<String> problems(MenuBindings bindings) {
        return bindings.validate(windows.specs());
    }
}
