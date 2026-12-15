<p align="center">
  <img src="docs/images/banner.jpg" alt="uxmShop: a server shop and player shops in one jar" width="100%">
</p>

<p align="center">
  <a href="https://github.com/UXPLIMA/uxm-shop/releases/latest"><img alt="Release" src="https://img.shields.io/badge/dynamic/json?url=https%3A%2F%2Fraw.githubusercontent.com%2FUXPLIMA%2Fuxm-shop%2Fmain%2F.release-please-manifest.json&query=%24%5B%27.%27%5D&label=release&prefix=v&color=4c9a2a"></a>
  <a href="https://github.com/UXPLIMA/uxm-shop/actions/workflows/ci.yml"><img alt="CI" src="https://github.com/UXPLIMA/uxm-shop/actions/workflows/ci.yml/badge.svg"></a>
  <img alt="Paper | Folia 26.2+" src="https://img.shields.io/badge/Paper%20%7C%20Folia-26.2%2B-62b47a">
  <img alt="GPL-3.0" src="https://img.shields.io/badge/license-GPL--3.0-blue">
</p>

**uxmShop** is two shops in one plugin: an operator's catalogue where the server is the counterparty, and player
shops where another player is. They share the currencies, the trade log, the storage and the menu grammar.
Every section, line, window and message is a plain file, in seven languages.

One jar, nothing else required. The shipped catalogue is priced in experience, so a server with no economy can
trade from the start. Vault, VaultUnlocked, PlayerPoints, EcoBits, Treasury, PlaceholderAPI, mcMMO, Geyser and
Floodgate are used when present.

**[Download](https://github.com/UXPLIMA/uxm-shop/releases/latest)** ·
**[Manual](https://docs.uxplima.com/minecraft/plugins/uxmshop)** ·
**[Report a bug](https://github.com/UXPLIMA/uxm-shop/issues)**

## What it does

### The server shop

<img src="docs/images/blocks.jpg" alt="The Blocks section with glass hovered: buy 128 XP, sell 32 XP, left unlimited" width="100%">

`/shop` opens the catalogue the operator writes in `shops/<section>.conf`: left click to buy, right click to
sell. `/sell hand`, `/sell all` and `/sell window` sell in bulk, and `/value` says what an item is worth. A line
can carry a permission, conditions, actions after a purchase, server stock and per player quotas, and a
dynamic band that moves its price with every trade and walks it back home over time.

### As many as you need

<img src="docs/images/amount.jpg" alt="The How many window for glass: amount 1, total 128 XP, buttons beside it change how many" width="100%">

A purchase picks its amount in its own window before it is paid, and the total is shown before the click.

### Player shops

A container in the world becomes a shop a visitor clicks, with a hologram above it. The stock is a number in
the database, never the container's contents, so an explosion, a hopper or an unloaded chunk costs nobody an
item. Claims are checked, limits come from a numbered permission, an owner can add staff to restock and
reprice, and an operator can open shops with the server behind them.

### Any currency

Every price is in one currency of `currencies.conf`, and nothing is ever converted: experience, Vault and its
successors, PlayerPoints, EcoBits, Treasury or a placeholder. Every trade is logged, and `/shopedit` changes the
catalogue and the menus from in game. Bedrock players get the menus as forms.

## Install

Download `uxmShop-<version>.jar` from the [latest release](https://github.com/UXPLIMA/uxm-shop/releases/latest),
check it against `SHA256SUMS`, put it in `plugins/` and start the server. Paper or Folia 26.2 or later, Java 25.
More in [the manual](https://docs.uxplima.com/minecraft/plugins/uxmshop).

## Build

```sh
./gradlew build       # format check, static analysis, the shaded jar and its check
./gradlew runServer   # a local Paper server with the plugin
```

More in [docs/README.md](docs/README.md). Every picture on this page was taken in game on a test server.

By [UXPLIMA](https://github.com/UXPLIMA) · GPL-3.0
