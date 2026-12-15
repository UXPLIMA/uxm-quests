<p align="center">
  <img src="docs/images/banner.jpg" alt="uxmQuests: daily boards, catalogues and a battle pass" width="100%">
</p>

<p align="center">
  <a href="https://github.com/UXPLIMA/uxm-quests/releases/latest"><img alt="Release" src="https://img.shields.io/badge/dynamic/json?url=https%3A%2F%2Fraw.githubusercontent.com%2FUXPLIMA%2Fuxm-quests%2Fmain%2F.release-please-manifest.json&query=%24%5B%27.%27%5D&label=release&prefix=v&color=4c9a2a"></a>
  <a href="https://github.com/UXPLIMA/uxm-quests/actions/workflows/ci.yml"><img alt="CI" src="https://github.com/UXPLIMA/uxm-quests/actions/workflows/ci.yml/badge.svg"></a>
  <img alt="Paper | Folia 26.2+" src="https://img.shields.io/badge/Paper%20%7C%20Folia-26.2%2B-62b47a">
  <img alt="GPL-3.0" src="https://img.shields.io/badge/license-GPL--3.0-blue">
</p>

**uxmQuests** gives a Paper server quests in any number of languages. A group of quests either deals each player
a board of daily quests that resets on a schedule, or publishes a catalogue the player starts quests from by
hand. An optional battle pass with a free and a premium track sits on top and is fed by finished quests and by
raw play. Quests, passes, windows, messages and commands are plain files, in seven languages.

One jar, nothing else required. PlaceholderAPI, Vault, CoreProtect, mcMMO, Floodgate and Geyser are used when
present.

**[Download](https://github.com/UXPLIMA/uxm-quests/releases/latest)** ·
**[Manual](https://docs.uxplima.com/minecraft/plugins/uxmquests)** ·
**[Report a bug](https://github.com/UXPLIMA/uxm-quests/issues)**

## What it does

### A board every day

<img src="docs/images/daily.jpg" alt="The daily quests window with Raise the walls hovered: place 167 blocks, progress 0 of 167, in progress" width="100%">

`/quests` opens every group. A daily group deals each player their own board, resets on the schedule you set,
and lets them swap a quest they do not like. A catalogue group lists quests the player starts by hand. Each
quest is one or more objectives from over fifty types, from breaking blocks and killing mobs to trading,
riding and playtime, plus a `trigger` type any plugin can feed with one command. Three anti-glitch levels stop
the same block being placed and broken for progress.

### A battle pass on top

<img src="docs/images/pass.jpg" alt="The season pass: claimed tiers as empty minecarts, tier 5 locked as a furnace minecart" width="100%">

Turn the pass on and finished quests and everyday play earn pass experience. Each tier shows at a glance
whether it is claimed, ready or still locked, on a free and a premium track. Run several passes at once, such
as a season beside an event, with boosters for one player or the whole server and a leaderboard per pass.

### Built for a network

Rewards are commands, money, titles, sounds and messages, and milestones pay for overall progress. A group can
also be one board the whole server works on, each player paid for their own share. Every quest name,
description and objective line is read in the player's own language. Progress is kept in SQLite or in a shared
MySQL, MariaDB or PostgreSQL database.

## Install

Download `uxmQuests-<version>.jar` from the [latest release](https://github.com/UXPLIMA/uxm-quests/releases/latest),
check it against `SHA256SUMS`, put it in `plugins/` and start the server. Paper or Folia 26.2 or later, Java 25.
More in [the manual](https://docs.uxplima.com/minecraft/plugins/uxmquests).

## Build

```sh
./gradlew build       # format check, static analysis, the shaded jar and its check
./gradlew runServer   # a local Paper server with the plugin
```

More in [docs/README.md](docs/README.md). Every picture on this page was taken in game on a test server.

By [UXPLIMA](https://github.com/UXPLIMA) · GPL-3.0
