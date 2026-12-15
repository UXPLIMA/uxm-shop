package com.uxplima.shop.bootstrap;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

import com.uxplima.shop.adapter.inbound.Answers;
import com.uxplima.shop.adapter.inbound.Reports;
import com.uxplima.shop.adapter.inbound.SellReceipt;
import com.uxplima.shop.adapter.inbound.TradeMoments;
import com.uxplima.shop.adapter.inbound.command.AdminCommand;
import com.uxplima.shop.adapter.inbound.command.EditorAnswers;
import com.uxplima.shop.adapter.inbound.command.EditorCommand;
import com.uxplima.shop.adapter.inbound.command.LanguageSuggestions;
import com.uxplima.shop.adapter.inbound.command.MenuSuggestions;
import com.uxplima.shop.adapter.inbound.command.MyShopCommand;
import com.uxplima.shop.adapter.inbound.command.PlayerSuggestions;
import com.uxplima.shop.adapter.inbound.command.SectionSuggestions;
import com.uxplima.shop.adapter.inbound.command.SellCommand;
import com.uxplima.shop.adapter.inbound.command.ShopCommand;
import com.uxplima.shop.adapter.inbound.command.ValueCommand;
import com.uxplima.shop.adapter.inbound.gui.CatalogueMenus;
import com.uxplima.shop.adapter.inbound.gui.PlayerShopMenus;
import com.uxplima.shop.adapter.inbound.gui.SellWindow;
import com.uxplima.shop.adapter.inbound.gui.Windows;
import com.uxplima.shop.adapter.inbound.listener.LanguageListener;
import com.uxplima.shop.adapter.inbound.listener.ShopListener;
import com.uxplima.shop.adapter.inbound.placeholder.ShopPlaceholders;
import com.uxplima.shop.adapter.outbound.ActionListRunner;
import com.uxplima.shop.adapter.outbound.BukkitInventories;
import com.uxplima.shop.adapter.outbound.BukkitPermissions;
import com.uxplima.shop.adapter.outbound.ConditionListChecker;
import com.uxplima.shop.adapter.outbound.DisplayPlaces;
import com.uxplima.shop.adapter.outbound.IndexedShops;
import com.uxplima.shop.adapter.outbound.InteractionGuard;
import com.uxplima.shop.adapter.outbound.MessageOwnerNotices;
import com.uxplima.shop.adapter.outbound.PluginHealth;
import com.uxplima.shop.adapter.outbound.PluginSettings;
import com.uxplima.shop.adapter.outbound.config.MoneyText;
import com.uxplima.shop.adapter.outbound.content.CatalogueEditor;
import com.uxplima.shop.adapter.outbound.content.SectionFiles;
import com.uxplima.shop.adapter.outbound.content.SectionWriter;
import com.uxplima.shop.adapter.outbound.currency.BuiltCurrencies;
import com.uxplima.shop.adapter.outbound.currency.ConfiguredCurrencies;
import com.uxplima.shop.adapter.outbound.currency.CurrencyRegistry;
import com.uxplima.shop.adapter.outbound.currency.CurrencySpec;
import com.uxplima.shop.adapter.outbound.currency.CurrencyWallet;
import com.uxplima.shop.adapter.outbound.currency.Items;
import com.uxplima.shop.adapter.outbound.currency.ServerPlaceholders;
import com.uxplima.shop.adapter.outbound.hologram.ShopHolograms;
import com.uxplima.shop.adapter.outbound.item.BukkitSignatures;
import com.uxplima.shop.adapter.outbound.menu.MenuEditor;
import com.uxplima.shop.adapter.outbound.menu.MenuHeader;
import com.uxplima.shop.adapter.outbound.region.OnlinePlayers;
import com.uxplima.shop.adapter.outbound.region.ServerPlayers;
import com.uxplima.shop.adapter.outbound.store.ShopDatabase;
import com.uxplima.shop.adapter.outbound.store.SqlDynamicPrices;
import com.uxplima.shop.adapter.outbound.store.SqlOffers;
import com.uxplima.shop.adapter.outbound.store.SqlPriceModifiers;
import com.uxplima.shop.adapter.outbound.store.SqlShopStaff;
import com.uxplima.shop.adapter.outbound.store.SqlShops;
import com.uxplima.shop.adapter.outbound.store.SqlTradeCounters;
import com.uxplima.shop.adapter.outbound.store.SqlTradeLedger;
import com.uxplima.shop.adapter.outbound.store.SqlTradeLog;
import com.uxplima.shop.application.CatalogueMatcher;
import com.uxplima.shop.application.CatalogueTrade;
import com.uxplima.shop.application.OperatorPrices;
import com.uxplima.shop.application.Pages;
import com.uxplima.shop.application.PlayerShops;
import com.uxplima.shop.application.Prices;
import com.uxplima.shop.application.SellItems;
import com.uxplima.shop.application.ShopStock;
import com.uxplima.shop.application.ShopTrade;
import com.uxplima.shop.application.StockKeeper;
import com.uxplima.shop.application.ValueOfItem;
import com.uxplima.shop.application.message.Keys;
import com.uxplima.shop.application.port.Catalogues;
import com.uxplima.shop.application.port.Currency;
import com.uxplima.shop.application.port.KnownPlayers;
import com.uxplima.shop.application.port.ShopWatcher;
import com.uxplima.shop.domain.ShopId;
import com.uxplima.uxmlib.bedrock.BedrockDetector;
import com.uxplima.uxmlib.bedrock.BedrockScreen;
import com.uxplima.uxmlib.command.annotation.AnnotatedCommands;
import com.uxplima.uxmlib.command.annotation.CommandMessages;
import com.uxplima.uxmlib.command.annotation.ConfiguredCommands;
import com.uxplima.uxmlib.command.annotation.ParamResolvers;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.common.Log;
import com.uxplima.uxmlib.condition.Wallet;
import com.uxplima.uxmlib.condition.wallet.ServerEconomyProviders;
import com.uxplima.uxmlib.config.ClasspathFiles;
import com.uxplima.uxmlib.config.HoconConfig;
import com.uxplima.uxmlib.content.ContentHooks;
import com.uxplima.uxmlib.content.Operands;
import com.uxplima.uxmlib.gui.CatalogueWords;
import com.uxplima.uxmlib.gui.style.MenuSoundsFile;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderExpansions;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderRegistry;
import com.uxplima.uxmlib.menu.MenuBasics;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.render.ItemRenderer;
import com.uxplima.uxmlib.menu.render.MenuRenderer;
import com.uxplima.uxmlib.menu.runtime.MenuListener;
import com.uxplima.uxmlib.packet.display.internal.NmsHologramPackets;
import com.uxplima.uxmlib.pipeline.ChannelResolver;
import com.uxplima.uxmlib.pipeline.PacketSender;
import com.uxplima.uxmlib.scheduler.PaperScheduler;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.scheduler.TaskHandle;
import com.uxplima.uxmlib.storage.migration.Migration;
import com.uxplima.uxmlib.text.language.FilePlayerLanguages;
import com.uxplima.uxmlib.text.language.LanguageChoices;
import com.uxplima.uxmlib.text.language.LanguageFileUpdates;
import com.uxplima.uxmlib.text.language.LanguageResolver;
import com.uxplima.uxmlib.text.language.LanguageServices;
import com.uxplima.uxmlib.text.language.Languages;
import com.uxplima.uxmlib.text.message.MessageCatalog;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;
import com.uxplima.uxmlib.text.style.Theme;
import com.uxplima.uxmlib.text.style.ThemeFiles;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurateException;

final class PluginModule {

    private static final String MESSAGES = "messages";
    private boolean placeholdersPublished;

    private static final String SECTIONS = "shops";

    private static final String MENUS = "menus";

    private record Window(String id, int rows) {}

    private static final List<Window> WINDOWS = List.of(
            new Window(CatalogueMenus.HUB, 3),
            new Window(CatalogueMenus.SECTION, 6),
            new Window(CatalogueMenus.QUANTITY, 3),
            new Window(PlayerShopMenus.SHOPS, 6),
            new Window(PlayerShopMenus.SHOP, 6),
            new Window(SellWindow.MENU, 3));

    private static final String THEME_FOLDER = "uxmTheme";

    private static final Duration SAVE_PERIOD = Duration.ofMinutes(5);

    private static final Duration PRUNE_PERIOD = Duration.ofHours(1);

    private final JavaPlugin plugin;
    private final PluginSettings settings;

    private @Nullable Styler styler;

    private @Nullable Runnable unpublish;

    private @Nullable Messages messages;
    private @Nullable FilePlayerLanguages store;
    private @Nullable TaskHandle saveTask;
    private @Nullable TaskHandle pruneTask;
    private @Nullable ShopDatabase database;
    private @Nullable Menus menus;
    private @Nullable MenuListener menuClicks;
    private @Nullable Windows windows;
    private @Nullable ShopHolograms holograms;
    private @Nullable BukkitSignatures signatures;
    private @Nullable Wallet wallet;
    private @Nullable Scheduler scheduler;

    private final ShopWatcher watcher = new ShopWatcher() {

        @Override
        public void changed(ShopId shop) {
            afterwards(drawn -> drawn.refresh(shop));
        }

        @Override
        public void closed(ShopId shop) {
            afterwards(drawn -> drawn.remove(shop));
        }
    };

    private volatile Languages languages;
    private volatile SectionFiles.Loaded catalogue;

    private volatile MoneyText chatMoney;

    PluginModule(JavaPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        Path dataFolder = plugin.getDataFolder().toPath();
        extractDefaults(dataFolder);
        this.settings = new PluginSettings(dataFolder.resolve("config.conf"));
        this.languages = readLanguages();
        this.catalogue = readCatalogue();
        this.chatMoney = readMoney("chat");
    }

    void wire() {
        Operands.readingSkills(ContentHooks.skillLevels(plugin.getServer()));
        Scheduler scheduler = new PaperScheduler(plugin);
        this.scheduler = scheduler;
        Log log = Log.of(plugin.getLogger());
        reportProblems();

        FilePlayerLanguages chosen =
                FilePlayerLanguages.loadedFrom(plugin.getDataFolder().toPath().resolve("languages.conf"));
        this.store = chosen;
        LanguageResolver resolver =
                new LanguageResolver(() -> settings.current().language(), chosen, LanguageServices::registered);
        Messages built = new Messages(styledCatalog(), resolver);
        this.messages = built;
        settings.afterReload(this::reload);

        LanguageChoices choices = new LanguageChoices(
                this::foundLocales, resolver, settings.current().language());
        plugin.getServer().getPluginManager().registerEvents(new LanguageListener(resolver), plugin);
        this.saveTask = scheduler.asyncTimer(SAVE_PERIOD, SAVE_PERIOD, handle -> saveChoices());

        Wiring.Core core = buildCore(scheduler, built);
        Wiring.Surfaces surfaces = registerSurfaces(scheduler, built, log, core, new ServerPlayers());
        registerCommands(scheduler, built, choices, core, surfaces);
        registerPlaceholders(core);
        this.pruneTask = scheduler.asyncTimer(PRUNE_PERIOD, PRUNE_PERIOD, handle -> prune(core));
    }

    private Wiring.Core buildCore(Scheduler scheduler, Messages built) {
        ShopDatabase opened = openDatabase();
        this.database = opened;

        OnlinePlayers online = OnlinePlayers.ofServer();
        KnownPlayers known = new ServerPlayers();
        BukkitSignatures reader = new BukkitSignatures();
        this.signatures = reader;
        BukkitPermissions permissions = new BukkitPermissions(online);
        BukkitInventories inventories = new BukkitInventories(online, scheduler);
        Catalogues catalogues = () -> catalogue.catalogue();

        CurrencyRegistry currencies = buildCurrencies(scheduler, online, known);
        this.wallet = new CurrencyWallet(currencies);
        DisplayPlaces places = new DisplayPlaces(() -> chatMoney);

        SqlTradeCounters counters = new SqlTradeCounters(opened.database(), opened.storage());
        SqlDynamicPrices dynamic = new SqlDynamicPrices(opened.database(), opened.storage());
        SqlPriceModifiers modifiers = new SqlPriceModifiers(opened.database(), opened.storage());
        SqlTradeLog tradeLog = new SqlTradeLog(opened.database(), opened.storage());
        SqlTradeLedger ledger = new SqlTradeLedger(opened.database(), opened.storage());
        IndexedShops shops = new IndexedShops(new SqlShops(opened.database(), opened.storage()));
        SqlOffers offers = new SqlOffers(opened.database(), opened.storage());
        SqlShopStaff staff = new SqlShopStaff(opened.database(), opened.storage());
        scheduler.async(shops::index);

        Prices prices = new Prices(catalogues, dynamic, modifiers, permissions, places, this::rules, Instant::now);
        StockKeeper stock = new StockKeeper(counters, Instant::now);
        CatalogueTrade trade = new CatalogueTrade(
                catalogues,
                prices,
                stock,
                currencies,
                inventories,
                permissions,
                new ConditionListChecker(online),
                new ActionListRunner(online, scheduler, plugin.getServer(), wallet(), built, styler()),
                ledger,
                reader,
                this::rules,
                Instant::now);
        CatalogueMatcher matcher = new CatalogueMatcher(catalogues, reader);
        SellItems selling = new SellItems(matcher, trade, inventories, this::rules);
        ValueOfItem worth = new ValueOfItem(matcher, prices, inventories);
        InteractionGuard guard =
                new InteractionGuard(Instant::now, settings.current().containerMemory());
        PlayerShops playerShops = new PlayerShops(
                shops, offers, staff, permissions, inventories, guard, this::rules, Instant::now, watcher);
        ShopStock shopStock =
                new ShopStock(shops, offers, staff, currencies, inventories, permissions, this::rules, watcher);
        ShopTrade shopTrade = new ShopTrade(
                shops,
                offers,
                prices,
                currencies,
                inventories,
                permissions,
                ledger,
                new MessageOwnerNotices(online, known, built, () -> chatMoney),
                watcher,
                this::rules,
                Instant::now);
        Pages pages = new Pages(catalogues, prices, stock, permissions, shops, offers, staff, Instant::now);
        com.uxplima.shop.application.Reports reportRows = new com.uxplima.shop.application.Reports(tradeLog);
        Reports reports = new Reports(reportRows, built, known, () -> chatMoney, Instant::now);
        OperatorPrices operator = new OperatorPrices(modifiers, dynamic, counters);

        return new Wiring.Core(
                trade,
                shopTrade,
                shopStock,
                playerShops,
                selling,
                worth,
                pages,
                reports,
                operator,
                shops,
                guard,
                known,
                permissions);
    }

    private Wiring.Surfaces registerSurfaces(
            Scheduler scheduler, Messages built, Log log, Wiring.Core core, KnownPlayers known) {
        MenuBindings bindings = new MenuBindings();
        MenuRenderer renderer = new MenuRenderer(
                new ItemRenderer(
                        new CatalogueWords(
                                built, styler(), CatalogueWords.Window.none(), PlayerShopMenus.WRITTEN_VALUES),
                        () -> styler().theme(),
                        bindings.placeholders()),
                bindings.conditions());
        Menus engine = Menus.builder(renderer, scheduler, bindings.lists())
                .openRegistries(bindings.actions(), bindings.conditions())
                .bedrock(BedrockDetector.forServer(plugin.getServer()), BedrockScreen.forServer(plugin.getServer()))
                .build();
        this.menus = engine;
        MenuBasics.register(bindings, engine);
        MenuSoundsFile menuSounds =
                MenuSoundsFile.read(plugin.getDataFolder().toPath().resolve("config.conf"), "menu.sounds");
        settings.afterReload(menuSounds::reload);
        MenuListener clicks = MenuListener.builder(
                        renderer, bindings.actions(), bindings.conditions(), scheduler, plugin)
                .feedback(menuSounds)
                .build();
        clicks.install();
        this.menuClicks = clicks;

        Windows openWindows = new Windows(engine, built, plugin.getDataFolder().toPath(), log);
        this.windows = openWindows;
        Answers answers = new Answers(
                built,
                () -> chatMoney,
                known,
                () -> settings.current().effects(),
                new TradeMoments(plugin.getServer(), scheduler, built, wallet(), styler()));
        CatalogueMenus catalogueMenus = new CatalogueMenus(
                bindings, openWindows, core.pages(), core.trade(), answers, scheduler, () -> chatMoney, built);
        PlayerShopMenus shopMenus = new PlayerShopMenus(
                bindings,
                openWindows,
                core.pages(),
                core.shopTrade(),
                core.shopStock(),
                core.playerShops(),
                answers,
                scheduler,
                () -> chatMoney,
                catalogueMenus,
                built);
        SellWindow sellWindow = new SellWindow(
                openWindows,
                core.selling(),
                new SellReceipt(built, () -> chatMoney),
                built,
                scheduler,
                () -> styler().theme());
        readWindows();

        ShopHolograms shopHolograms = new ShopHolograms(
                new NmsHologramPackets(new PacketSender(new ChannelResolver())),
                core.shops(),
                new SqlOffers(requireDatabase().database(), requireDatabase().storage()),
                core.known(),
                scheduler,
                settings::current,
                () -> chatMoney,
                styler(),
                () -> built);
        this.holograms = shopHolograms;
        scheduler.async(shopHolograms::start);

        PluginManager events = plugin.getServer().getPluginManager();
        events.registerEvents(
                new ShopListener(core.shops(), core.guard(), shopMenus, sellWindow, built, scheduler), plugin);
        events.registerEvents(sellWindow, plugin);
        for (String unanswered : catalogueMenus.problems(bindings)) {
            plugin.getSLF4JLogger().warn("A shop window names '{}', and nothing answers it.", unanswered);
        }
        return new Wiring.Surfaces(answers, catalogueMenus, shopMenus, sellWindow);
    }

    private Wallet wallet() {
        Wallet reading = wallet;
        return reading == null ? Wallet.empty() : reading;
    }

    private CurrencyRegistry buildCurrencies(Scheduler scheduler, OnlinePlayers online, KnownPlayers known) {
        HoconConfig file = HoconConfig.load(plugin.getDataFolder().toPath().resolve("currencies.conf"));
        List<CurrencySpec> specs = ConfiguredCurrencies.read(file);
        List<Currency> built = BuiltCurrencies.from(
                specs,
                Items.ofServer(),
                online,
                scheduler,
                new ServerEconomyProviders(logger()),
                new ServerPlaceholders(scheduler),
                new com.uxplima.shop.adapter.outbound.currency.ConsoleCommands(scheduler),
                known,
                logger());
        sayWhatTheShopPricesIn(built);
        return new CurrencyRegistry(built);
    }

    private void sayWhatTheShopPricesIn(List<Currency> built) {
        List<String> ready = new ArrayList<>();
        for (Currency currency : built) {
            if (currency.isReady()) {
                ready.add(currency.id().value());
            } else {
                logger().log(
                                System.Logger.Level.WARNING,
                                "The {0} currency is not ready. The plugin behind it is not on this server, or it does"
                                        + " not hold the currency this shop names. A section priced in it refuses to sell"
                                        + " until it answers.",
                                currency.id().value());
            }
        }
        if (ready.isEmpty()) {
            logger().log(
                            System.Logger.Level.WARNING,
                            "No currency of currencies.conf is ready. The shop cannot sell anything until one of them is.");
            return;
        }
        logger().log(System.Logger.Level.INFO, "The shop prices in {0}.", String.join(", ", ready));
    }

    private System.Logger logger() {
        return System.getLogger(plugin.getName());
    }

    private ShopDatabase openDatabase() {
        List<Migration> migrations = SchemaMigrations.load(getClass().getClassLoader(), ShopDatabase.MIGRATIONS);
        return ShopDatabase.open(
                settings.current().database(), plugin.getDataFolder().toPath(), migrations);
    }

    private void prune(Wiring.Core core) {
        int days = settings.current().logDays();
        if (days > 0) {
            core.reports().prune(days);
        }
    }

    private void registerPlaceholders(Wiring.Core core) {
        this.unpublish = PlaceholderExpansions.registered(
                        ShopPlaceholders.IDENTIFIER,
                        new PlaceholderRegistry()
                                .fallback(new ShopPlaceholders(
                                        () -> catalogue.catalogue(), core.shops(), core.permissions(), this::rules)),
                        "UXPLIMA",
                        plugin.getPluginMeta().getVersion())
                .orElse(null);
        this.placeholdersPublished = unpublish != null;
    }

    private void registerCommands(
            Scheduler scheduler, Messages built, LanguageChoices choices, Wiring.Core core, Wiring.Surfaces surfaces) {
        ConfiguredCommands commands =
                ConfiguredCommands.load(plugin.getDataFolder().toPath().resolve("commands.conf"));
        ParamResolvers resolvers = ParamResolvers.withDefaults()
                .messages(CommandMessages.fromCatalogue(built))
                .replacer(FromConfig.class, commands.replacer())
                .suggestions(PlayerSuggestions.KEY, new PlayerSuggestions(plugin.getServer()))
                .suggestions(LanguageSuggestions.KEY, new LanguageSuggestions(choices))
                .suggestions(SectionSuggestions.KEY, new SectionSuggestions(() -> catalogue.catalogue()))
                .suggestions(MenuSuggestions.KEY, new MenuSuggestions(PluginModule::windowIds));

        if (commands.isEnabled(ShopCommand.KEY, "shop")) {
            AnnotatedCommands.register(
                    plugin, new ShopCommand(surfaces.catalogueMenus(), built, choices, settings), resolvers, scheduler);
        }
        if (commands.isEnabled(SellCommand.KEY, "sell")) {
            AnnotatedCommands.register(
                    plugin,
                    new SellCommand(
                            core.selling(), surfaces.sellWindow(), new SellReceipt(built, () -> chatMoney), scheduler),
                    resolvers,
                    scheduler);
        }
        if (commands.isEnabled(ValueCommand.KEY, "value")) {
            AnnotatedCommands.register(
                    plugin, new ValueCommand(core.worth(), built, scheduler, () -> chatMoney), resolvers, scheduler);
        }
        if (commands.isEnabled(MyShopCommand.KEY, "myshop")) {
            AnnotatedCommands.register(
                    plugin,
                    new MyShopCommand(
                            core.playerShops(),
                            core.shopStock(),
                            surfaces.shopMenus(),
                            surfaces.answers(),
                            core.reports(),
                            built,
                            scheduler,
                            core.known(),
                            () -> settings.current().defaultCurrency()),
                    resolvers,
                    scheduler);
        }
        if (commands.isEnabled(AdminCommand.KEY, "uxmshop")) {
            AnnotatedCommands.register(
                    plugin,
                    new AdminCommand(
                            settings,
                            built,
                            plugin.getPluginMeta().getVersion(),
                            core.operator(),
                            core.reports(),
                            core.known(),
                            scheduler,
                            core.playerShops(),
                            surfaces.answers(),
                            this::healthChecks),
                    resolvers,
                    scheduler);
        }
        if (settings.current().editorEnabled() && commands.isEnabled(EditorCommand.KEY, "shopedit")) {
            AnnotatedCommands.register(plugin, editor(built, scheduler), resolvers, scheduler);
        }
    }

    private EditorCommand editor(Messages built, Scheduler scheduler) {
        CatalogueEditor writer = new CatalogueEditor(
                new SectionWriter(
                        plugin.getDataFolder().toPath().resolve(SECTIONS),
                        getClass().getClassLoader()),
                () -> catalogue.catalogue(),
                this::reloadCatalogue);
        return new EditorCommand(
                writer,
                menuEditor(scheduler),
                new EditorAnswers(built),
                built,
                scheduler,
                () -> settings.current().defaultCurrency());
    }

    private MenuEditor menuEditor(Scheduler scheduler) {
        return new MenuEditor(
                plugin.getDataFolder().toPath().resolve(MENUS),
                new MenuHeader(getClass().getClassLoader()),
                windowIds(),
                () -> scheduler.global(this::readWindows));
    }

    private static List<String> windowIds() {
        return WINDOWS.stream().map(Window::id).toList();
    }

    private java.util.List<com.uxplima.uxmlib.health.HealthCheck> healthChecks() {
        Windows open = this.windows;
        ShopDatabase opened = this.database;
        return java.util.List.of(
                PluginHealth.storage(
                        () -> opened != null && opened.database().ping(),
                        () -> opened == null ? "not open" : opened.describe()),
                PluginHealth.windows(() -> open == null ? 0 : open.specs().size()),
                PluginHealth.placeholders(() -> placeholdersPublished));
    }

    private void takeThePlaceholdersDown() {
        if (unpublish != null) {
            unpublish.run();
            unpublish = null;
        }
    }

    void shutdown() {
        Operands.forgetEverything();
        takeThePlaceholdersDown();
        if (menuClicks != null) {
            menuClicks.uninstall();
            menuClicks = null;
        }
        if (menus != null) {
            menus.shutdown();
            menus = null;
        }
        if (holograms != null) {
            holograms.stop();
            holograms = null;
        }
        if (pruneTask != null) {
            pruneTask.cancel();
            pruneTask = null;
        }
        if (saveTask != null) {
            saveTask.cancel();
            saveTask = null;
        }
        saveChoices();
        store = null;
        if (database != null) {
            database.close();
            database = null;
        }
    }

    private void afterwards(java.util.function.Consumer<ShopHolograms> work) {
        ShopHolograms drawn = holograms;
        Scheduler on = scheduler;
        if (drawn != null && on != null) {
            on.async(() -> work.accept(drawn));
        }
    }

    private com.uxplima.shop.application.Rules rules() {
        return settings.current().rules();
    }

    private ShopDatabase requireDatabase() {
        ShopDatabase opened = database;
        if (opened == null) {
            throw new IllegalStateException("the database was not opened before it was used");
        }
        return opened;
    }

    private void saveChoices() {
        FilePlayerLanguages open = store;
        if (open == null || !open.dirty()) {
            return;
        }
        try {
            open.save();
        } catch (RuntimeException unwritable) {
            plugin.getSLF4JLogger().warn("Cannot write the language store.", unwritable);
        }
    }

    private Set<Locale> foundLocales() {
        return languages.locales();
    }

    private Languages readLanguages() {
        return Languages.load(
                plugin.getDataFolder().toPath().resolve(MESSAGES),
                settings.current().defaultLocale(),
                getClass().getClassLoader(),
                MESSAGES);
    }

    private SectionFiles.Loaded readCatalogue() {
        return SectionFiles.load(
                plugin.getDataFolder().toPath().resolve(SECTIONS),
                settings.current().defaultCurrency());
    }

    private MoneyText readMoney(String surface) {
        return MoneyText.read(HoconConfig.load(plugin.getDataFolder().toPath().resolve("currencies.conf")), surface);
    }

    private void readWindows() {
        Windows open = windows;
        if (open == null) {
            return;
        }
        for (Window window : WINDOWS) {
            open.read(window.id(), window.rows());
        }
    }

    private void reportProblems() {
        for (String problem : languages.problems()) {
            plugin.getSLF4JLogger().warn(problem);
        }
        for (String problem : catalogue.problems()) {
            plugin.getSLF4JLogger().warn(problem);
        }
    }

    private Styler styler() {
        if (styler == null) {
            styler = new Styler(loadTheme());
        }
        return styler;
    }

    private Theme loadTheme() {
        Path dataFolder = plugin.getDataFolder().toPath();
        try {
            return ThemeFiles.load(ThemeFiles.shared(dataFolder, THEME_FOLDER), ThemeFiles.own(dataFolder));
        } catch (ConfigurateException | IllegalArgumentException unreadableTheme) {
            plugin.getSLF4JLogger().warn("Cannot read theme.conf. The shipped palette is used.", unreadableTheme);
            return Theme.defaults();
        }
    }

    private MessageCatalog styledCatalog() {
        Map<Locale, Map<String, String>> entries = languages.entries();
        return styler().style(
                        languages.catalog(),
                        List.of(Keys.values()),
                        entries,
                        settings.current().defaultLocale());
    }

    private void reload() {
        if (messages == null) {
            return;
        }
        this.languages = readLanguages();
        this.chatMoney = readMoney("chat");
        reloadCatalogue();
        reportProblems();
        styler().reload(loadTheme());
        messages.reload(styledCatalog());
        readWindows();
        if (signatures != null) {
            signatures.reload();
        }
        if (holograms != null) {
            ShopHolograms drawn = holograms;
            drawn.stop();
            drawn.start();
        }
    }

    private void reloadCatalogue() {
        this.catalogue = readCatalogue();
        if (signatures != null) {
            signatures.reload();
        }
    }

    private void mergeShippedConfig(Path dataFolder) {
        Path file = dataFolder.resolve("config.conf");
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            if (PluginSettings.bringUpToDate(file, getClass().getClassLoader())) {
                plugin.getSLF4JLogger()
                        .info("config.conf has the keys this release adds. Nothing you wrote changed, and the"
                                + " file as it was is in backups/.");
            }
        } catch (RuntimeException unreadable) {
            plugin.getSLF4JLogger().warn("config.conf could not be brought up to date: {}", unreadable.getMessage());
        }
    }

    private void extractDefaults(Path dataFolder) {
        saveIfAbsent(dataFolder, "config.conf");
        mergeShippedConfig(dataFolder);
        saveIfAbsent(dataFolder, "commands.conf");
        saveIfAbsent(dataFolder, "currencies.conf");
        for (String section : ClasspathFiles.list(getClass().getClassLoader(), SECTIONS)) {
            saveIfAbsent(dataFolder, SECTIONS + "/" + section);
        }
        for (String window : ClasspathFiles.list(getClass().getClassLoader(), MENUS)) {
            saveIfAbsent(dataFolder, MENUS + "/" + window);
        }
        saveSharedTheme(dataFolder);
        reportCorrectedLines(
                LanguageFileUpdates.bringUpToDate(getClass().getClassLoader(), MESSAGES, dataFolder.resolve(MESSAGES)));
    }

    private void saveSharedTheme(Path dataFolder) {
        Path shared = ThemeFiles.shared(dataFolder, THEME_FOLDER);
        if (Files.isRegularFile(shared)) {
            return;
        }
        try (InputStream shipped = plugin.getResource("theme.conf")) {
            if (shipped == null) {
                return;
            }
            Path folder = shared.getParent();
            if (folder != null) {
                Files.createDirectories(folder);
            }
            Files.copy(shipped, shared);
        } catch (IOException unwritable) {
            plugin.getSLF4JLogger()
                    .warn("Cannot write the theme to {}. The shipped palette is used.", shared, unwritable);
        }
    }

    private void saveIfAbsent(Path dataFolder, String resource) {
        if (Files.isRegularFile(dataFolder.resolve(resource))) {
            return;
        }
        plugin.saveResource(resource, false);
    }

    private void reportCorrectedLines(LanguageFileUpdates.Report report) {
        if (!report.updated().isEmpty()) {
            plugin.getSLF4JLogger()
                    .info(
                            "Corrected {} language lines nobody had changed: {}",
                            report.updated().size(),
                            report.updated());
        }
    }
}
