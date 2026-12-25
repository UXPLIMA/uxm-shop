package com.uxplima.shop.application.message;

import com.uxplima.uxmlib.text.message.MessageKey;

public enum Keys implements MessageKey {
    HOLOGRAM_OFFER(
            "hologram.offer",
            "<buy><body>Buy <money><caps><price-buy></caps></buy><separator><dim> | </separator><sell><body>Sell <money><caps><price-sell></caps></sell>"),
    HOLOGRAM_STOCK("hologram.stock", "<muted>Stock: <value><stock>"),
    HOLOGRAM_SERVER_SHOP("hologram.server-shop", "<accent>Server shop"),
    CONTENT_HASTE_GIVEN("content.haste-given", "<tag:'SHOP'> <body>Your hands move faster for ten minutes."),
    USAGE("admin.usage", "<tag:'SHOP'> <body>Add <value>help<body> after this command to see everything it does."),
    VERSION("admin.version", "<tag:'SHOP'> <body>uxmShop <value><version>"),
    RELOADED("admin.reloaded", "<tag:'SHOP'> <body>The configuration is loaded again, in <value><ms><body> ms."),
    RELOAD_FAILED("admin.reload-failed", "<etag:'ERROR'> <body>The reload failed. The console holds the reason."),
    ADMIN_MODIFIER_SET(
            "admin.modifier-set",
            "<tag:'SHOP'> <body><value><player><body> now pays <value><factor><body> of the written price."),
    ADMIN_MODIFIER_CLEARED(
            "admin.modifier-cleared", "<tag:'SHOP'> <body><value><player><body> pays the written price again."),
    ADMIN_PRICE_RESET("admin.price-reset", "<tag:'SHOP'> <body><value><line><body> is back on its base price."),
    ADMIN_STOCK_RESET("admin.stock-reset", "<tag:'SHOP'> <body>The stock of <value><line><body> starts again."),
    ADMIN_QUOTA_RESET(
            "admin.quota-reset",
            "<tag:'SHOP'> <body>The allowance <value><player><body> has of <value><line><body> starts again."),
    ADMIN_PRUNED(
            "admin.pruned",
            "<tag:'SHOP'> <body>Deleted <value><rows><body> trades older than <value><days><body> days."),
    ADMIN_ITEM_INFO("admin.item-info", "<tag:'SHOP'> <body>The item in your hand, ready to paste:"),
    ADMIN_ITEM_INFO_LINE("admin.item-info-line", "<plain><line></plain>"),
    ADMIN_EDITOR_SAVED("admin.editor-saved", "<tag:'SHOP'> <body>Wrote <value><file><body>."),
    ADMIN_EDITOR_FAILED(
            "admin.editor-failed",
            "<etag:'ERROR'> <body>Could not write <value><file><body>. The console holds the reason."),
    ADMIN_MENU_REWRITTEN(
            "admin.menu-rewritten",
            "<tag:'SHOP'> <body>The window is written again from the model, so your own notes in it are gone. "
                    + "The block that teaches the grammar came back."),
    ADMIN_MENU_UNKNOWN(
            "admin.menu-unknown", "<etag:'ERROR'> <body>This server has no <value><menu><body> window file."),
    ADMIN_TILES("admin.tiles", "<tag:'SHOP'> <body>The tiles of <value><menu><body>:"),
    ADMIN_TILES_LINE("admin.tiles-line", "<body>  <value><tile><body> at <value><slots>"),
    ADMIN_TILE_UNKNOWN(
            "admin.tile-unknown", "<etag:'ERROR'> <body>That window has no tile called <value><tile><body>."),
    ADMIN_TILE_REGION(
            "admin.tile-region",
            "<etag:'ERROR'> <body><value><tile><body> fills more than one slot. Edit the window as text to give it "
                    + "another set of slots."),
    ADMIN_TILE_FILLED(
            "admin.tile-filled",
            "<etag:'ERROR'> <body>The plugin fills <value><tile><body> from a list, so the material you would set is "
                    + "never drawn."),
    ADMIN_SLOT_OFF_WINDOW(
            "admin.slot-off-window",
            "<etag:'ERROR'> <body>Slot <value><slot><body> is not on that window. The last one is "
                    + "<value><last><body>."),

    UNKNOWN_PLAYER("error.unknown-player", "<etag:'ERROR'> <body>This server has never seen <value><player><body>."),
    UNKNOWN_SECTION("error.unknown-section", "<etag:'ERROR'> <body>There is no section called <value><section><body>."),
    UNKNOWN_LINE("error.unknown-line", "<etag:'ERROR'> <body>That is not something this shop trades."),
    UNKNOWN_SHOP("error.unknown-shop", "<etag:'ERROR'> <body>There is no shop here."),
    NOT_A_NUMBER("error.not-a-number", "<etag:'ERROR'> <body><value><input><body> is not a number."),
    EMPTY_HAND("error.empty-hand", "<etag:'ERROR'> <body>You are holding nothing."),
    NO_CATALOGUE("error.no-catalogue", "<etag:'ERROR'> <body>This shop has nothing in it yet."),
    MENU_MISSING(
            "error.menu-missing",
            "<etag:'ERROR'> <body>The <value><menu><body> window is not on this server. Use the command instead."),

    BOUGHT(
            "shop.bought",
            "<tag:'SHOP'> <body>Bought <value><amount> <item><body> for <money><caps><price></caps><body>."),
    SOLD("shop.sold", "<tag:'SHOP'> <body>Sold <value><amount> <item><body> for <money><caps><price></caps><body>."),
    TAX_TAKEN("shop.tax", "<tag:'SHOP'> <body>The server kept <money><caps><tax></caps><body> of that."),
    CANNOT_AFFORD(
            "shop.cannot-afford",
            "<etag:'ERROR'> <body>That costs <money><caps><price></caps><body> and you have <money><caps><balance></caps><body>."),
    NO_ROOM("shop.no-room", "<etag:'ERROR'> <body>You have no room for that."),
    OUT_OF_STOCK("shop.out-of-stock", "<etag:'ERROR'> <body>Only <value><left><body> left."),
    OUT_OF_STOCK_NONE("shop.out-of-stock-none", "<etag:'ERROR'> <body>There are none left."),
    QUOTA_REACHED(
            "shop.quota-reached",
            "<etag:'ERROR'> <body>You have used your <value><cap><body>. It starts again in <value><time><body>."),
    LINE_NO_PERMISSION("shop.no-permission", "<etag:'ERROR'> <body>You cannot trade that."),
    CONDITION_FAILED("shop.condition-failed", "<etag:'ERROR'> <body>You do not meet <value><reason><body>."),
    BLACKLISTED("shop.blacklisted", "<etag:'ERROR'> <body><value><item><body> cannot be traded on this server."),
    WRONG_DIRECTION("shop.wrong-direction", "<etag:'ERROR'> <body>That cannot be traded that way."),
    CURRENCY_NOT_READY(
            "shop.currency-not-ready",
            "<etag:'ERROR'> <body>The <value><currency><body> currency is not ready. Tell an operator."),
    ROLLED_BACK(
            "shop.rolled-back",
            "<etag:'ERROR'> <body>Something went wrong and nothing moved. The console holds the reason."),
    NOTHING_TO_TRADE("shop.nothing-to-trade", "<etag:'ERROR'> <body>You do not have that item."),
    NOTHING_TO_TRADE_STRICT(
            "shop.nothing-to-trade-strict",
            "<etag:'ERROR'> <body>This line takes that item exactly, and yours is not the same one."),
    OWN_SHOP("shop.own-shop", "<etag:'ERROR'> <body>You cannot trade with your own shop."),
    OWNER_CANNOT_AFFORD("shop.owner-cannot-afford", "<etag:'ERROR'> <body>This shop cannot pay for that right now."),

    SELL_DONE(
            "sell.done", "<tag:'SHOP'> <body>Sold <value><amount><body> items for <money><caps><price></caps><body>."),
    SELL_NOTHING("sell.nothing", "<etag:'ERROR'> <body>Nothing you are carrying can be sold here."),
    SELL_REFUSED("sell.refused", "<tag:'SHOP'> <body>Kept <value><amount><body> items this shop does not buy."),
    SELL_WINDOW_EMPTY("sell.window-empty", "<tag:'SHOP'> <body>You put nothing in."),
    MENU_SELL_TITLE("menu.sell.title", "Sell"),

    VALUE_NONE("value.none", "<etag:'ERROR'> <body>This shop does not trade that."),
    VALUE_BUY("value.buy", "<tag:'SHOP'> <body>One costs <money><caps><price></caps><body>."),
    VALUE_SELL("value.sell", "<tag:'SHOP'> <body>One sells for <money><caps><price></caps><body>."),
    VALUE_CARRIED(
            "value.carried",
            "<tag:'SHOP'> <body>You carry <value><amount><body>, worth <money><caps><price></caps><body>."),

    SHOP_OPENED("myshop.opened", "<tag:'SHOP'> <body>Your shop is open. Click the container to fill it."),
    SHOP_CLOSED("myshop.closed", "<tag:'SHOP'> <body>Your shop is closed and <value><amount><body> items came back."),
    SHOP_TOO_MANY("myshop.too-many", "<etag:'ERROR'> <body>You may own <value><limit><body> shops."),
    SHOP_ALREADY("myshop.already", "<etag:'ERROR'> <body>That container is already a shop."),
    SHOP_NOT_YOUR_LAND(
            "myshop.not-your-land", "<etag:'ERROR'> <body>Open the container first, so we know you may use it."),
    SHOP_NOT_ALLOWED("myshop.not-allowed", "<etag:'ERROR'> <body>Only the owner may do that."),
    SHOP_TOO_MANY_OFFERS("myshop.too-many-offers", "<etag:'ERROR'> <body>A shop holds <value><limit><body> lines."),
    SHOP_CURRENCY_REFUSED(
            "myshop.currency-refused",
            "<etag:'ERROR'> <body>A shop cannot price in <value><currency><body>, because it cannot pay you while you are away."),
    SHOP_NOT_ENOUGH_ITEMS(
            "myshop.not-enough-items", "<etag:'ERROR'> <body>You are carrying <value><amount><body> of those."),
    SHOP_OFFER_SAVED("myshop.offer-saved", "<tag:'SHOP'> <body>Saved. The line holds <value><stock><body>."),
    SHOP_SAVED("myshop.saved", "<tag:'SHOP'> <body>Saved."),
    SHOP_OFFER_REMOVED("myshop.offer-removed", "<tag:'SHOP'> <body>That line is gone."),
    SHOP_STOCKED(
            "myshop.stocked", "<tag:'SHOP'> <body>Put <value><amount><body> in. The line holds <value><stock><body>."),
    SHOP_WITHDRAWN(
            "myshop.withdrawn",
            "<tag:'SHOP'> <body>Took <value><amount><body> out. The line holds <value><stock><body>."),
    SHOP_STAFF_ADDED("myshop.staff-added", "<tag:'SHOP'> <body><value><player><body> may now restock and reprice."),
    SHOP_STAFF_REMOVED("myshop.staff-removed", "<tag:'SHOP'> <body><value><player><body> no longer works here."),
    SHOP_SWITCH_ON("myshop.switch-on", "<tag:'SHOP'> <body><value><switch><body> is <good>on<body>."),
    SHOP_SWITCH_OFF("myshop.switch-off", "<tag:'SHOP'> <body><value><switch><body> is <bad>off<body>."),
    SHOP_OWNER_SOLD(
            "myshop.owner-sold",
            "<tag:'SHOP'> <body><value><player><body> bought <value><amount> <item><body> for <money><caps><price></caps><body>."),
    SHOP_OWNER_BOUGHT(
            "myshop.owner-bought",
            "<tag:'SHOP'> <body><value><player><body> sold you <value><amount> <item><body> for <money><caps><price></caps><body>."),
    SHOP_NONE("myshop.none", "<tag:'SHOP'> <body>You have no shop yet."),
    SHOP_BLOCK_PROTECTED(
            "myshop.block-protected",
            "<etag:'ERROR'> <body>A shop stands here. Its owner closes it with the shop command."),
    SHOP_SEARCH_EMPTY("myshop.search-empty", "<tag:'SHOP'> <body>No shop is selling that."),
    SHOP_FOUND(
            "myshop.found",
            "<dim>• <value><item> <muted>at <money><caps><price></caps><muted>, <value><stock><muted> left"),

    REPORT_HEADER("report.header", "<h:'Profits'>"),
    REPORT_ROW(
            "report.row",
            "<dim>• <value><item> <muted>sold <value><sold><muted>, bought <value><bought><muted>, kept <money><caps><net></caps>"),
    REPORT_LOSS(
            "report.loss",
            "<dim>• <value><item> <muted>sold <value><sold><muted>, bought <value><bought><muted>, down <bad><loss>"),
    REPORT_EMPTY("report.empty", "<tag:'SHOP'> <body>Your shops have traded nothing yet."),
    REPORT_CLEARED("report.cleared", "<tag:'SHOP'> <body>Your report starts again."),

    LOG_HEADER("log.header", "<h:'Trades'> <dim>(<value><page><dim>)"),
    LOG_ROW(
            "log.row",
            "<dim>• <muted><when> <value><player> <body><direction> <value><amount> <item> <muted>for <money><caps><price></caps>"),
    LOG_EMPTY("log.empty", "<tag:'SHOP'> <body>Nothing to show."),
    LOG_BOUGHT("log.bought", "bought"),
    LOG_SOLD("log.sold", "sold"),
    STATE_ON("state.on", "On"),
    STATE_OFF("state.off", "Off"),
    STATE_BOTH("state.both", "Bought and sold"),
    STATE_BUY_ONLY("state.buy-only", "Sold to you"),
    STATE_SELL_ONLY("state.sell-only", "Bought from you"),
    STATE_EMPTY("state.empty", "Out of stock"),
    STATE_LOCKED("state.locked", "Not for you"),
    STATE_NONE("state.none", "None"),
    STATE_UNLIMITED("state.unlimited", "Unlimited"),

    LANGUAGE_CURRENT("language.current", "<tag:'SHOP'> <body>You read this in <value><language><body>."),
    LANGUAGE_CHOICES("language.choices", "<tag:'SHOP'> <body>You may read it in <value><languages><body>."),
    LANGUAGE_CHANGED("language.changed", "<tag:'SHOP'> <body>You now read this in <value><language><body>."),
    LANGUAGE_ALREADY("language.already", "<tag:'SHOP'> <body>You already read this in <value><language><body>."),
    LANGUAGE_RESET("language.reset", "<tag:'SHOP'> <body>You no longer have a language of your own."),
    LANGUAGE_SEPARATOR("language.separator", "<dim>, "),
    LANGUAGE_UNKNOWN(
            "language.unknown",
            "<etag:'ERROR'> <body>This server has no <value><input><body>. It has <value><languages><body>."),
    LANGUAGE_FORCED(
            "language.forced",
            "<etag:'ERROR'> <body>This server reads one language, and it is <value><language><body>."),
    LANGUAGE_SET_PLAYER("language.set-player", "<tag:'SHOP'> <value><player><body> now reads <value><language><body>."),
    LANGUAGE_SET_PLAYER_AWAY(
            "language.set-player-away",
            "<tag:'SHOP'> <value><player><body> is away and reads <value><language><body> from their next join."),
    LANGUAGE_RESET_PLAYER(
            "language.reset-player", "<tag:'SHOP'> <value><player><body> no longer has a language of their own."),
    LANGUAGE_RESET_PLAYER_AWAY(
            "language.reset-player-away",
            "<tag:'SHOP'> <value><player><body> is away, and their language is cleared at their next join."),
    LANGUAGE_FORCED_ANYWAY(
            "language.forced-anyway",
            "<tag:'SHOP'> <body>It is kept, and everyone reads <value><language><body> while that is forced."),
    LANGUAGE_UNKNOWN_PLAYER(
            "language.unknown-player", "<etag:'ERROR'> <body>Nobody called <value><input><body> has played here."),

    COMMAND_NO_PERMISSION("command.no-permission", "<etag:'ERROR'> <body>You do not have permission to do that."),

    COMMAND_PLAYER_ONLY("command.player-only", "<etag:'ERROR'> <body>Only a player can run this command."),
    COMMAND_INVALID_VALUE(
            "command.invalid-value",
            "<etag:'ERROR'> <body><value><input><body> is not a valid <value><argument><body>."),
    COMMAND_INVALID_VALUE_WHY(
            "command.invalid-value-why",
            "<etag:'ERROR'> <body><value><input><body> is not a valid <value><argument><body>: <subtext><reason>"),
    COMMAND_NOT_ONE_OF(
            "command.not-one-of",
            "<etag:'ERROR'> <body><value><input><body> is not a valid <value><argument><body>. Try one of <value><allowed><body>."),
    COMMAND_INVALID_ARGUMENT("command.invalid-argument", "<etag:'ERROR'> <body><detail>"),
    COMMAND_BAD_ARGUMENT("command.bad-argument", "<etag:'ERROR'> <body>That argument is not valid."),
    COMMAND_INTERNAL_ERROR(
            "command.internal-error",
            "<etag:'ERROR'> <body>Something went wrong while running this command. The console holds the reason."),
    COMMAND_ON_COOLDOWN(
            "command.on-cooldown", "<etag:'ERROR'> <body>Wait <value><time><body> before you use this again."),
    COMMAND_USAGE_HEADER("command.usage-header", "<h:'Usage'>"),
    COMMAND_HELP_HEADER(
            "command.help-header", "<h:'Help'> <dim>/<value><command> <dim>(<value><page><dim>/<value><pages><dim>)"),
    COMMAND_HELP_ENTRY("command.help-entry", "<value>/<command><dim><arguments> • <subtext><description>"),
    COMMAND_HELP_ENTRY_BARE("command.help-entry-bare", "<value>/<command><dim><arguments>"),
    COMMAND_HELP_FILL_HINT("command.help-fill-hint", "<subtext>Click to write this command."),
    COMMAND_HELP_PAGE_HINT("command.help-page-hint", "<subtext>Page <value><page>"),
    COMMAND_HELP_PREVIOUS("command.help-previous", "<value>« previous"),
    COMMAND_HELP_NEXT("command.help-next", "<value>next »"),

    DOCTOR_HEADER("admin.doctor.header", "<h:'How this plugin is'>"),
    DOCTOR_OK("admin.doctor.ok", "<good>ok<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_WARN("admin.doctor.warn", "<warn>warn<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_FAIL("admin.doctor.fail", "<bad>fail<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_WELL("admin.doctor.well", "<tag:'SHOP'> <body>Everything answered."),
    DOCTOR_UNWELL(
            "admin.doctor.unwell",
            "<etag:'ERROR'> <body>Something is wrong above. The console carries the whole of it."),
    DOCTOR_CHECK_STORAGE("admin.doctor.check.storage", "storage"),
    DOCTOR_CHECK_WINDOWS("admin.doctor.check.windows", "menus"),
    DOCTOR_CHECK_PLACEHOLDERS("admin.doctor.check.placeholders", "placeholders"),
    DOCTOR_STORAGE_ANSWERED("admin.doctor.storage.answered", "the database answered: <where>"),
    DOCTOR_STORAGE_SILENT(
            "admin.doctor.storage.silent", "the storage did not answer, so no shop, stock or trade works"),
    DOCTOR_WINDOWS_NONE("admin.doctor.windows.none", "no menu file was read, so no menu can open"),
    DOCTOR_WINDOWS_READ("admin.doctor.windows.read", "<count> read"),
    DOCTOR_PLACEHOLDERS_PUBLISHED("admin.doctor.placeholders.published", "published"),
    DOCTOR_PLACEHOLDERS_ABSENT(
            "admin.doctor.placeholders.absent",
            "PlaceholderAPI is not on this server, so our placeholders show nothing; the rest works");
    public static final String DOCTOR_CHECKS = "admin.doctor.check";

    private final String path;
    private final String defaultTemplate;

    Keys(String path, String defaultTemplate) {
        this.path = path;
        this.defaultTemplate = defaultTemplate;
    }

    @Override
    public String path() {
        return path;
    }

    @Override
    public String defaultTemplate() {
        return defaultTemplate;
    }
}
