-- The whole schema of uxmShop.
--
-- Two halves share this database and nothing else. The counters and the prices belong to the operator's
-- catalogue, the shops and the offers belong to the players, and the trade table carries both because an
-- operator investigating a player asks one question and wants the whole answer.
--
-- Every amount of money is written as text rather than as a floating point number. A double loses a
-- fraction on every third addition, and a shop that loses a fraction per sale prints money over a week.

-- Where an id comes from. SQLite and MySQL spell their own auto increment differently and a migration
-- file is one text for both, so the number is allocated here instead, inside the transaction that uses it.
CREATE TABLE IF NOT EXISTS {prefix}sequence (
    name  VARCHAR(32) NOT NULL,
    value BIGINT      NOT NULL,
    PRIMARY KEY (name)
);

-- A server stock or a player quota. One shape for both: the player column is empty for the counter the
-- whole server shares. used counts what has been taken since the window opened, and window_ends_at is
-- when the refill or the reset is due.
CREATE TABLE IF NOT EXISTS {prefix}counter (
    section         VARCHAR(32) NOT NULL,
    line            VARCHAR(48) NOT NULL,
    direction       VARCHAR(4)  NOT NULL,
    player          VARCHAR(36) NOT NULL,
    used            INTEGER     NOT NULL,
    window_ends_at  BIGINT      NOT NULL,
    PRIMARY KEY (section, line, direction, player)
);

-- Where one line sits inside its band, as a multiple of its base price. normalised_at is how far the
-- walk home has been paid, so a server that was down owes nothing extra when it comes back.
CREATE TABLE IF NOT EXISTS {prefix}price (
    section       VARCHAR(32) NOT NULL,
    line          VARCHAR(48) NOT NULL,
    multiplier    VARCHAR(40) NOT NULL,
    normalised_at BIGINT      NOT NULL,
    PRIMARY KEY (section, line)
);

-- A price change an operator set for one player. The level says how narrowly it applies, and the
-- narrowest one that names a trade wins. They never stack.
CREATE TABLE IF NOT EXISTS {prefix}modifier (
    player  VARCHAR(36) NOT NULL,
    level   VARCHAR(8)  NOT NULL,
    section VARCHAR(32) NOT NULL,
    line    VARCHAR(48) NOT NULL,
    factor  VARCHAR(40) NOT NULL,
    PRIMARY KEY (player, level, section, line)
);

-- A player's shop. The block is a handle: nothing about the stock is read from it, so a hopper, an
-- explosion or another plugin removing it costs no item.
--
-- admin marks a shop an operator opened. The server is the counterparty there, so it never runs out and
-- nobody's balance moves but the visitor's. Every product in this market calls that an unlimited shop.
CREATE TABLE IF NOT EXISTS {prefix}shop (
    id                VARCHAR(36) NOT NULL,
    owner             VARCHAR(36) NOT NULL,
    world             VARCHAR(64) NOT NULL,
    x                 INTEGER     NOT NULL,
    y                 INTEGER     NOT NULL,
    z                 INTEGER     NOT NULL,
    sells_to_players  INTEGER     NOT NULL,
    buys_from_players INTEGER     NOT NULL,
    tells_owner       INTEGER     NOT NULL,
    admin             INTEGER     NOT NULL,
    created_at        BIGINT      NOT NULL,
    PRIMARY KEY (id)
);

CREATE INDEX {prefix}shop_owner ON {prefix}shop (owner);

CREATE INDEX {prefix}shop_block ON {prefix}shop (world, x, y, z);

-- One line of a player's shop. item_bytes is the item as the server wrote it, and it is never read by
-- anything but the adapter that wrote it. material and item_name are beside it so a search and a menu
-- never have to decode the bytes to draw a row.
CREATE TABLE IF NOT EXISTS {prefix}offer (
    id         BIGINT       NOT NULL,
    shop_id    VARCHAR(36)  NOT NULL,
    material   VARCHAR(64)  NOT NULL,
    item_name  VARCHAR(128) NOT NULL,
    item_bytes TEXT         NOT NULL,
    signature  TEXT         NOT NULL,
    buy_price  VARCHAR(40)  NOT NULL,
    sell_price VARCHAR(40)  NOT NULL,
    currency   VARCHAR(32)  NOT NULL,
    match_mode VARCHAR(96)  NOT NULL,
    stock      BIGINT       NOT NULL,
    wanted     BIGINT       NOT NULL,
    PRIMARY KEY (id)
);

CREATE INDEX {prefix}offer_shop ON {prefix}offer (shop_id);

CREATE INDEX {prefix}offer_material ON {prefix}offer (material);

-- Who else may work in a shop. Staff restock and reprice, and never delete the shop or take the money.
CREATE TABLE IF NOT EXISTS {prefix}staff (
    shop_id VARCHAR(36) NOT NULL,
    player  VARCHAR(36) NOT NULL,
    PRIMARY KEY (shop_id, player)
);

-- Every finished trade, from both halves. subject_kind says which half, and the two names under it are
-- the section and the line, or the shop and the offer.
CREATE TABLE IF NOT EXISTS {prefix}trade (
    id            BIGINT      NOT NULL,
    at_ms         BIGINT      NOT NULL,
    player        VARCHAR(36) NOT NULL,
    counterparty  VARCHAR(36) NOT NULL,
    direction     VARCHAR(4)  NOT NULL,
    subject_kind  VARCHAR(16) NOT NULL,
    subject_first VARCHAR(48) NOT NULL,
    subject_last  VARCHAR(48) NOT NULL,
    material      VARCHAR(64) NOT NULL,
    quantity      INTEGER     NOT NULL,
    amount        VARCHAR(40) NOT NULL,
    currency      VARCHAR(32) NOT NULL,
    reported      INTEGER     NOT NULL,
    PRIMARY KEY (id)
);

CREATE INDEX {prefix}trade_player ON {prefix}trade (player, at_ms);

CREATE INDEX {prefix}trade_owner ON {prefix}trade (counterparty, reported);
