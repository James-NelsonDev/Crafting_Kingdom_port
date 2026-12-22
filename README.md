# Crafting Kingdom Access

An independent, screen-reader-first rebuild of **Crafting Kingdom**, the idle crafting game by
MetalPop, written from scratch in Kotlin and Jetpack Compose for Android.

It is not the original game and it is not a wrapper around it. There is no Unity runtime, no web
view and no server. The game logic, the interface and the accessibility model are new code; the
data tables and the sound effects were read out of the original APK so the numbers and the sounds
are the ones players already know.

Built at the request of a blind player who wanted the game to work properly with TalkBack.

Current build: **0.9.2** (`CraftingKingdomAccess-0.9.2.apk`, included in this repository).

---

## What the original game is

Crafting Kingdom is an idle crafting and trading game. You buy production sites on a map, choose
what each production slot makes, wait for goods to appear in your storage, then sell them in the
city for gold. Gold buys more sites, more slots, faster production and automation. Quests reward
permanent upgrades, a princess hands out a daily gift that improves sale prices, and an estate
grows in the background and makes your storage bigger. Ascending resets your progress but keeps
every quest reward you have earned.

The original is a Unity game (`com.MetalPop.CraftingKingdom`, Unity 6000.3.22f1, IL2CPP), still on
Google Play. Its data is what this port reproduces: 8 production sites, 48 products, 20 boosts and
725 quests.

---

## What this port does differently

**Accessibility is the design, not a layer on top.** Every screen is a list of spoken lines. Each
line is one focusable element that announces exactly once, with the same list driving both TalkBack
and the built-in voice. There is a self-voiced mode for when TalkBack is not running: swipe left and
right to move, double tap to act, and the app speaks for itself. Results are announced as sentences
rather than as visual changes, and no information is carried by colour, position or animation.

**No monetisation of any kind.** Gems, advertisements, in-app purchases and the whole shop are
removed. There is nothing to buy, nothing to watch and nothing to wait for except the game itself.

**Boost slots are free.** The original gates boost slots behind quests and purchases. Here all five
are available, and boost quest rewards pay five more minutes of boost duration instead of an extra
slot, because a slot reward would be worthless once all five are open.

**Gold is the only currency.** Every cost the original expressed in gems is expressed in gold at a
gold price: unlocking sites, extra slots, automations, storage extensions, rerolls, boosts and the
estate's gold route.

**Sixteen extra products.** The jeweler and the later sites gained Barrel, Cart, Cheese, Stew,
Cut Stone, Marble Block, Quartz, Platinum Ore, Steel, Alloy, Horseshoe, Sword, Tiara, Crown, Rug and
Gown, with their own recipes, prices and production times, and their own quest chains. They exist
so the late game has somewhere to go.

**Quests keep their history.** A claimed quest stays on the screen with its status and the next step
in its chain underneath it, so you can see where you are on the ladder. A newly unlocked step starts
counting from zero at the moment it opens rather than inheriting your lifetime totals.

**Rerolls are deliberately unchanged.** Rerolling a quest gives you a different product at the same
step for gold. It is kept exactly as it was, because that behaviour is part of the game.

**Numbers are written out.** One million, two billion, three trillion, never `1.2M` or `3.4B`, in
both languages.

**Two languages.** English and Indonesian, with an in-app language choice that overrides the phone's
language and defaults to following it.

---

## How the game works

### Sites and production

There are eight sites: Lumberyard, Farm, Quarry, Blacksmith, Furnace, Workshop, Mine and Jeweler.
Each is bought once for gold and starts with a number of production slots. A slot can be pointed at
any product that site makes, provided the recipe is unlocked.

Production takes a fixed time per product and consumes ingredients from storage. When it finishes
the output goes into storage; if storage is full, production stops until you sell something.

### Automation

Automation is bought once per slot and then owned forever. While it is running, the slot keeps
producing on its own, including while the app is closed, and restarting it after it expires is free.
Automation runs for a fixed number of minutes, extended by quest rewards.

### Storage

Storage is shared across every product and is the main brake on progress. Extensions cost gold and
rise in price with each purchase, and every estate level increases how much each extension adds.

### The city

The city is where goods become gold. You sell a whole stack or everything at once. Sale prices are
raised by quest rewards, by active boosts and by the princess's favour, and the effects stack.

### Quests

725 quests, arranged in chains per product and per activity. A chain's steps unlock in order: the
next step only becomes available when the previous one is claimed. Tasks are things like sell a
number of a product, keep a certain amount of gold in the bank, own a number of slots, buy
automations, use boosts or open chests. Rewards are permanent: higher sale prices, faster or
cheaper production, more output per cycle, cheaper unlocks, longer automation, longer boosts, more
gold from chests, and one-off gold.

Quest categories filter the board to what you can actually act on, so an owned site's products and
your unlocked recipes are the only things offered.

### Boosts

Twenty boosts, five slots, each with its own timer. A boost costs gold to activate and lasts a fixed
duration. The same boost in several slots stacks additively, each with its own timer. Bag of Gold
pays gold every second at a per-minute rate, with the remainder carried so a full minute pays its
rate exactly.

### The princess

A daily gift of gold and a permanent percentage on all sale prices. The favour grows with each gift
and resets if you miss a day. The reset is on a UTC day boundary.

### The estate

Twenty levels. Each level can be paid for with goods from storage or with gold at a price derived
from the goods' value. Every level increases the size of storage extensions.

### Ascension

Ascending resets your gold, sites, slots, recipes and storage, and starts a new round. Quest rewards
are kept, which is the point: the next round is faster. The chest and boost counters carry over.

### Treasure chests

A chest appears on the map from time to time and announces itself. Opening it pays gold, scaled by
quest rewards and by the round number.

---

## Building it

### Toolchain

- JDK 17
- Android SDK with platform 34 and build tools 34
- Gradle 8.7, or the included wrapper (`./gradlew`)

### Commands

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/android-sdk

./gradlew testDebugUnitTest    # 47 unit tests
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
```

`local.properties` must point at your SDK (`sdk.dir=/path/to/android-sdk`), or set `ANDROID_HOME`.

### Source layout

```
app/src/main/java/com/instinct/craftingkingdom/
  MainActivity.kt   the screens, the item list, the Compose UI, TalkBack and self-voiced input
  Game.kt           all game rules and state: production, selling, quests, boosts, princess, estate
  Data.kt           the data tables loaded from assets, and name lookups
  Texts.kt          every spoken word, resolved from resources, plus Msg (text + its sound)
  Settings.kt       volumes, mute switches, notifications, language
  Language.kt       the language override and how it wraps a context
  Sound.kt          SoundPool effects and MediaPlayer music, both honouring the sliders
  Levels.kt         the gain every effect plays at, and the two streams the finish cue starts
  WatchService.kt   the background watcher that notifies when production stops
app/src/main/assets/gamedata.json   sites, products, price tables, estate levels, boosts, quests
app/src/main/res/values/strings.xml     English, and the source of truth for all text
app/src/main/res/values-in/strings.xml  Indonesian
app/src/main/res/raw/                   the sound effects and the music
app/src/test/java/...                   unit tests for the rules, the text and the accessibility rules
```

### Text and translation

Every word the game says lives in `res/values/strings.xml`, keyed, with positional placeholders
(`%1$s`, `%2$d`). Nothing user-facing is hardcoded in Kotlin, and a test fails the build if that
changes. Site, product and boost names are strings too, resolved through lookup tables in `Data.kt`,
so the data file keeps its internal ids and the save file stays valid across languages.

To add a language, copy `values/strings.xml` to `values-<tag>/strings.xml` and translate the values,
keeping the placeholders and their numbers exactly. Two tests enforce that: one checks both files
carry the same keys with the same placeholders, the other formats every sentence to prove no
placeholder is left behind.

### Tests

47 unit tests run on the JVM with no device. They cover the rules (production, storage, automation,
selling, quests and their chains, boosts, princess, estate, ascension, save and load), the text
(every message and quest phrase resolves, no internal id is ever spoken), and the accessibility
rules (no node carries both text and a content description, so nothing is announced twice). The
tests read the same `strings.xml` the app ships, so a changed word is a tested word.

---

## Credits and provenance

The original game is **Crafting Kingdom** by **MetalPop**, published on Google Play. This is an
independent reimplementation written from scratch, built at a player's request, from an APK of the
original game. The sound effects and the music in `res/raw` are the original game's audio, and the
data tables in `gamedata.json` were read out of the original game's assets.

Three of those sound files are not exactly as they were extracted: `production.wav`,
`production_lumberyard.wav` and `treasurechest_accessible.wav` have each had one limiter pass to a
-1.0 dBFS peak (`tools/relevel_sfx.py`), because as the original mixed them a loop played several
dB under the music and could not be heard running. Nothing else about them changed: same mono, same
sample rate, same length, same audio, only brought up to full scale. The other 21 effects and the
music are untouched.

This project claims no rights over MetalPop's game, its name, its artwork or its audio, and it is
not affiliated with or endorsed by MetalPop. It is not distributed on any store.

Everything else, the code, the interface, the accessibility model and the text, was written for this
project.

---

## Signing key

Every Crafting Kingdom Access build is signed with one key, committed in this repository so an update always installs over the build already on the phone:

- Keystore: `keys/craftingkingdom.keystore`
- Key alias: `craftingkingdom`
- Store password: `Bejn8LD0DiD95MzKoaKspE99`
- Key password: `Bejn8LD0DiD95MzKoaKspE99`
- Certificate: `CN=Crafting Kingdom Access, O=James, C=MY`, SHA-256 `9C:D0:9B:1B:8D:58:CC:83:32:80:DB:67:48:F9:B5:77:79:AC:23:38:11:09:14:2E:FE:50:C4:15:50:BE:13:10`

`app/build.gradle.kts` points both the `debug` and the `release` build types at this keystore, and the build stops with an error if the file is missing, so it never falls back to whatever debug key the machine happens to generate. Build as usual:

    export JAVA_HOME=<jdk17>
    export ANDROID_HOME=<android-sdk>
    gradle --no-daemon assembleDebug

This key signs James's personal build only. It is not a Play Store key and must not be used for anything else. Replacing or losing it means the next build cannot install over the one on his phone without an uninstall, and an uninstall wipes his save.
