# Crafting Kingdom Access for Windows

An idle crafting game played entirely by ear. Buy production sites, choose what each slot makes,
sell the goods in the city, and spend the gold on more sites, more slots, automation, boosts and
quest rewards. It runs on Windows as a single executable, needs no installation, and speaks through
NVDA, JAWS, ZDSR or any other screen reader NVGT can see, with the built-in voice as a fallback.

This is our own implementation in NVGT of the game James Nelson rebuilt for Android as
[Crafting Kingdom Access](https://github.com/James-NelsonDev/Crafting_Kingdom_port). The original
game is by MetalPop. No code and no audio from either is used: the rules and the data tables come
from that open port, and every sound here is synthesised. See `SOURCES.txt`.

## Running it

Unzip and run `crafting_kingdom.exe`. The game reads its introduction and waits for Enter.

Command line options, all optional:

- `--selftest` runs the built-in checks, writes them to `crafting_kingdom_startup.log` beside the
  executable, and exits. This is what the repository's Windows workflow runs.
- `--nosound` runs without sound effects.
- `--nosr` skips the screen reader and uses the built-in voice.

`crafting_kingdom_startup.log` records every stage of startup, so if anything goes wrong the last
line says how far it got. `crafting_kingdom_save.txt` beside the executable is the save.

## Keys

| Key | What it does |
| --- | --- |
| Up and down arrows | Move through the list; each row is read as you pass it |
| Enter or Space | Open the row, or do what it says |
| Escape | Go back one screen; on the world map it saves and quits |
| C | In a workshop: choose a different product for the slot |
| A | In a workshop: buy or restart that slot's automation. In the castle: ascend |
| R | In the castle: reroll the quest under the cursor |
| Left and right arrows | In the options: change a volume. In the city: how much of each product Enter sells (10, 100, 1000, or all) |
| S | Say a summary: your gold, what each workshop is making and when the next thing is ready, what is worth selling, your boosts, the chest and the princess |
| Backspace | Do the last thing again (start a slot, sell, claim, automate, buy a slot, extend storage) |
| 1 to 8 | On the map: jump straight to a workshop. In the castle: pick a quest category |
| P | Start every slot that is ready, on the map for every workshop or on a workshop for its own |
| E | On the map: sell everything in the store |
| B | Open the message buffers, or close them again |
| L | Open the leaderboard: your best, the board, and the row that sends your score |
| Comma and period | In the buffers: the previous and the next entry |
| Shift with comma or period | In the buffers: jump to the first or the last entry |
| Left and right brackets | In the buffers: change category |
| M, Home, End | In the buffers: mute or unmute the buffer, jump to the oldest or newest entry. The arrows and Home and End still work as before |
| 1 to 8 | In the castle: pick a quest category (All, Selling, Boosts, Gold, Chests, Storage, Automations, Slots) |
| H | Read the keys again |
| / | Start a chat line: type, Enter sends, Escape leaves. /who lists the players, /motd and some text sets the message of the day, /help lists the commands |
| F1 | Who is online |
| Application (menu) key | On the player list: the staff menu for the highlighted player, for staff only |
| X | The codex: every product, site, boost and estate level written out |
| 1 to 4 | In the codex: products, sites, boosts, estate |
| Y | Your statistics: gold and your best, rounds, quests, goods made and sold, time played |
| U | Your upgrades: everything your quests have earned, grouped by what it affects |
| T | On the castle board: follow the quest under the cursor, up to three |
| F2 | The server's ping |
| F3 | The server's uptime |
| F4 | The message of the day |
| Control with F1 | Read the introduction again |
| Control with F4 | Repeat the last thing the game said |

## What is in the game

- **Eight sites**, each with slots you buy and expand: Lumberyard, Farm, Quarry, Blacksmith,
  Furnace, Workshop, Mine and Jeweler.
- **Fifty-two products**, some needing a recipe you unlock with gold, some needing ingredients
  from other products, including the four above the Crown: Regalia, Sceptre, Throne and Reliquary.
- **Production** runs in real time, with a spoken line when goods finish. Automation keeps a slot
  going for a stretch of minutes and can be restarted for free.
- **Storage** fills up; the city buys everything, and storage extensions get bigger with each
  estate level.
- **Quests**: 789 of them, in chains. Each pays a permanent bonus: higher sale prices, faster
  production, cheaper slots, automation or recipes, longer boosts, more output, more gold. A quest
  can be rerolled into a different product at the same step for gold, keeping the same reward.
- **Boosts**: five slots, twenty boosts, each running on its own timer, including the Bag of Gold
  that pays gold while it runs. Every "have this much gold in the bank" quest claimed doubles what
  Bag of Gold pays a minute, for ever.
- **The princess** gives a gift once a day (UTC) that grows with each visit, and her favour adds a
  percentage to every sale price. Missing a day resets the favour.
- **The estate** asks for goods, or gold instead, and each level makes storage extensions bigger.
- **Treasure chests** appear on the map every few minutes with gold inside.
- **Ascension** starts a new round: gold, storage, sites, goods, recipes and quest progress reset,
  while the quest rewards you have claimed stay, and every gold price and reward scales with the
  round number. Your estate, the princess's favour, any boost still running and the chest on the
  map carry over, exactly as they do in the Android port.
- **Message buffers on B**: everything the game says is kept in a history, sorted into All,
  Production, Money, Quests and System. Comma and period step through the entries, shift with
  either jumps to the first or last, the brackets change category, Enter hears a line again, and M
  mutes a buffer, which keeps new lines without speaking them. Each line carries how long ago it
  happened. The arrow keys, Home and End do the same things, so the older layout still works.
- **A spoken summary on S**: one sentence with the gold, what each workshop is producing and when
  the next thing is ready, the three most valuable things in the store and what they are worth,
  the running boosts, whether a chest or the princess's gift is waiting, and the round.
- **Repeat on Backspace**: the last action again, whatever it was.
- **Idle reasons**: a slot that is not working says why, whether it is waiting for ingredients, for
  room in the store, or simply has not been started.
- **Options** on the map: music volume, effects volume, mute switches for each, production
  announcements on or off, and exporting or importing the save (the export goes to a file beside
  the executable and to the clipboard).

## The balance

The tables are the Android port's 0.9.22 ones: 52 products, 789 quests and 20 estate levels,
including the four goods above the Crown and their chains, the eight gold rungs up to 192 billion,
and the gentler quest scaling the Android game uses for them. `gamedata.json` is a copy of that
port's, and `gen_data.py` turns it into `ck_data.nvgt`, so the two games are read from one source.

The numbers are the Android port's, value for value. The values it marks PLACEHOLDER are kept as
they are there: the storage extension price curve, the automation length, the boost cost and
duration, the princess gift, favour and maximum, the estate gold multiplier, the chest timers, and
the reroll and boost base costs. Three of its fixes are here as well, because they change what he
earns: a percentage on money received rounds up rather than down, the storage extension price stops
at a quadrillion instead of running past what the number holds, and every "have this much gold in
the bank" quest claimed doubles what Bag of Gold pays a minute instead of paying flat gold.

Ascension resets exactly what the Android port resets and keeps exactly what it keeps; the estate,
the princess, running boosts, the chest and the lifetime counters all survive it.

One deliberate change: rerolling a quest in the Android port changed the sentence it read out but
progress still counted the original product. Here the rerolled quest asks for the new product and
starts counting from zero at the moment of the reroll. The reward and the step are unchanged.

What this port does not have, compared with the Android one: the game speaks and reads English
only (the Android port also translates its product, site and boost names into Indonesian); it has
no background service, so finished production is announced while the game is running rather than
by a notification when it is closed; and the save is a plain text file rather than JSON.

## Chat and the server

Chat, the player list and the message of the day are off unless a server is set, so a player with
no server never sees any of it; F1 to F4 and the slash key simply say that no server is set.

- **/** starts a chat line. Type and press Enter to send, Escape to leave. `/who` lists the players,
  `/help` lists the commands, and `/motd` followed by some text sets the message of the day.
- Every chat line, incoming or his own, lands in the **Chat** buffer beside the others, so it can be
  read back with B like anything else. Incoming lines are fetched every few seconds while a server
  is set.
- **F1** lists who is online with their rank, **F2** says the server's ping, **F3** its uptime and
  **F4** the message of the day. The introduction moved to **Control with F1** and the last thing
  said to **Control with F4**.
- **Ranks**: player, manager, developer and admin. Only a manager, a developer or an admin can set
  the message of the day, and the client checks that against the rank the server gave it, never one
  it chose itself; the server checks again.
- `tests/leaderboard_stub.py` also serves the chat, the server status and the message of the day, so
  the whole layer is proven without a host. `--onlinetest <url>` drives it end to end. Nothing is
  deployed.

## Upgrades, hints and following quests

- **U opens Upgrades**: everything the claimed quests have earned, added up by what it affects.
  Sale prices site by site, the princess's favour, production speed, output per cycle, slot and
  automation costs, storage prices, boost and automation length, recipe discounts, chest value and
  Bag of Gold. This is the screen that answers "what have all those quests actually done for me".
- **The map opens with a hint** saying what is worth doing next, and it changes as the game moves on:
  open the lumberyard, choose what a slot makes, sell what is in the store, claim a finished quest,
  buy the next site, try a boost.
- **On the castle board, T follows the quest under the cursor.** Up to three can be followed; they
  come first on the board with their progress, and the S summary names them. Following changes what
  he hears first, not what the game pays.

## The codex and the statistics

Two screens that are only for reading, so a player can look things up without leaving the game or
guessing.

- **X opens the codex**, with every entry in the game written out in words: every product with where
  it is made, how long it takes, what it sells for, what it is made of and what it is used in; every
  site with what it makes, what it costs to open, and what the next slot and automation cost; every
  boost with what it does, what it costs and what unlocks it; and every estate level with what it
  wants and what it can be built with instead. The number keys **1 to 4** change the section, and X
  again closes it.
- **Y opens the statistics**: the gold you have and the most you have ever held, the round and the
  ascensions, quests completed out of 789, products you can make and recipes unlocked, sites open,
  the estate, storage, goods made and sold, chests opened, boosts used, the princess's favour, and
  the time you have played across every round.
- Both are read only: nothing in either screen spends, changes or unlocks anything.

## Staff on the server

Staff tools live on the player list, and only for staff. They are off unless a server is set, and
the rank always comes from the server, never from the game.

- On **F1**, with a player highlighted, the **application (menu) key** opens the staff menu for that
  player: promote to manager, developer or admin, demote, kick, ban, a temporary ban of 5, 30 or 60
  minutes or one day, lift a ban, take a feature away (chat, leaderboard, saves, trading), give it
  back, give a warning, clear the warnings, and back. Escape leaves without doing anything.
- If the server has not said you are staff, the key says so plainly and sends nothing: "Your rank is
  player, so there is no staff menu." A player cannot reach the menu at all.
- The game never decides who may do what. It sends the action to `<origin>/staff` and reads the
  answer: "Tester is banned from the server", or "The server refused: your rank is not allowed to do
  that to Tester." A refusal is always spoken, never silent.
- Everything that could hurt another player asks first, in plain words: "Ban Tester from the server.
  They cannot come back until the ban is lifted." Enter does it, Escape does not.
- `tests/leaderboard_stub.py` answers `/staff` as well, and `--stafftest <url>` drives every action
  as an admin, then a manager being refused, then a player. Nothing is deployed.

## Saves

The game saves to `crafting_kingdom_save.txt` beside the executable every minute, on leaving the
map, and when it closes. Every save keeps the last good copy beside it as
`crafting_kingdom_save.txt.bak`: if the save cannot be read when the game starts, the good copy is
put back and the game says so, rather than quietly starting a new round over the top of it. Loading
a save from Options takes two taps and says what it replaces.

## Leaderboard

The port can send your best score to a leaderboard server, in the same shape the mini games
launcher uses: `GET <origin>/scores?game=crafting-kingdom` for the board and
`POST <origin>/scores` with exactly `game`, `name`, `value` and `device_id`.

- The score is **gold held at once**: the highest gold you have ever had. The game slug is
  `crafting-kingdom`, the order is high, and the maximum is one trillion gold.
- Nothing is ever sent without you confirming it: the send row asks first, and only offers when
  your best beats what you have already sent.
- Your name and the server go in `crafting_kingdom_settings.txt` beside the executable:
  `leaderboard https://example.com` and `name Your Name`. They can also be given at startup with
  `--leaderboard <origin>` and `--name <your name>`.
- A device id is generated once, kept in the same file, and sent as a lowercase UUID v4; the
  server hashes it and never stores it as sent.
- If the server is busy the game says so and when to try again; if it refuses, the game says the
  code it gave.

`tests/leaderboard_stub.py` is a local stub of that contract, used to test the client without a
real server. It is not deployed anywhere.

## Sound

Every sound is the original game's, taken from the Android port's `res/raw` folder and used for the
same events it uses them for:

| Event in this port | Original file |
| --- | --- |
| Moving between rows | `focus_leave.wav` |
| Enter on a row | `button_tap.wav` |
| Changing a volume | `click.wav` |
| Anything refused | `error.wav` |
| A slot starts producing at the Lumberyard, Farm or Quarry | `production_lumberyard.wav`, `production_farm.wav`, `production_quarry.wav` |
| A slot starts producing anywhere else | `production.wav` |
| Goods are ready | `production_finished.wav` |
| Selling in the city | `selling_goods.wav` |
| A site, slot, recipe or automation is bought | `new_building.wav` |
| A boost starts | `boost_activated.wav` |
| Storage is extended | `storage_up.wav` |
| A chest is opened | `open_chest.wav` |
| A chest appears on the map | `treasurechest_accessible.wav` |
| The princess's gift | `gem.wav` |
| Automation bought or restarted | `automate_building.wav` |
| A screen opens, a screen closes | `popup_open.wav`, `popup_close.wav` |
| A quest reward is claimed | `interact.wav` |
| Background music | `bg_music.ogg` |

Not used, because the port has no moment that matches them: `bounds_reached.wav` (the Android list
stops at the ends, this one wraps), `chargeup_sale.wav` (the Android city charges a sale up over
several taps, this port sells in one press), `whoosh.wav` and `focus_enter.wav` (the port plays
`focus_leave` while moving and `popup_open` on entering, which is what those two do there).

The sounds are MetalPop's, from the original game. The Android port carries them and credits them,
and this port does the same; see `SOURCES.txt`.

## Files

| File | What it is |
| --- | --- |
| `crafting_kingdom.nvgt` | The game itself: startup, speech, sounds, keys, the map, the workshop screens and the main loop |
| `ck_screens.nvgt` | The city, castle, boosts, princess and estate screens |
| `ck_engine.nvgt` | The rules: modifiers, prices, production, selling, storage |
| `ck_engine2.nvgt` | Quests, princess, estate, boosts, chests, ascension |
| `ck_save.nvgt` | The plain text save |
| `ck_options.nvgt` | Settings, the music, and exporting and importing a save |
| `ck_types.nvgt` | The shapes of the tables and of a saved game |
| `ck_data.nvgt` | The game tables, generated, do not edit by hand |
| `gamedata.json` | The tables as the Android port ships them: the source of truth |
| `gen_data.py` | Turns `gamedata.json` into `ck_data.nvgt` |
| `sounds/` | The original game's sound effects and music, unchanged from the Android port's `res/raw` |
| `test_ck.nvgt` | Headless tests of the rules |
| `run_test.sh` | Runs the tests and fails on any assertion or compiler error |

To change the tables, edit `gamedata.json` and run:

    python3 gen_data.py gamedata.json ck_data.nvgt

## Testing

    NVGT=/path/to/nvgt ./run_test.sh

The tests load all 789 quests and 52 products and check the rules against the numbers in the data:
site and slot prices, production timing, ingredients and recipes, storage limits and extensions,
selling, quest baselines and rewards, the save round trip, and ascension. `--selftest` additionally
walks the real interface rows: it buys the lumberyard from the map, picks Logs from the product
list, starts production and checks it runs, checks every sound file is beside the executable, and
builds every screen once so a broken row cannot reach a player.

`crafting_kingdom.exe --autoplay 30` runs the game itself with no keyboard: a scripted player buys
a site, starts production, sells in the city, reads a quest, opens the boosts, takes the princess's
gift, tries the estate, changes the volumes, exports and imports the save and ascends, while the
real main loop ticks production, boosts and chests, redraws and autosaves. It writes every step to
the startup log and exits when the time is up. That is the bug test used before each build.

What has not been verified by us: how it sounds on real hardware with a screen reader attached.
That needs ears, and that is the next step.
