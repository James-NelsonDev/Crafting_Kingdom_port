# Changelog

## 2.1, December 2026

Three of the things the original game has and ours did not, in our own words.

- **U opens Upgrades**, the screen a player could otherwise never hear: everything the quests he has
  claimed have earned him, added up and grouped by what it affects. Sale prices site by site, the
  princess's favour on top, production speed, output per cycle, slot and automation costs, storage
  prices, how long boosts and automation last, recipe discounts, chest value and what Bag of Gold
  pays a minute. Before anything is claimed it says so and points him at the castle.
- **A hint on the map**, which changes as the game moves on instead of being one more thing to read
  at the start: open the lumberyard, choose what a slot makes, sell what is in the store, claim a
  finished quest, buy the next site, try a boost. It teaches by saying what to do next.
- **Quests he follows**: on the castle board T follows the quest under the cursor, up to three, and
  the ones he follows come first with their progress and are named in the summary. Following does
  not change what can be claimed or what it pays; it decides what he hears first. The original's own
  version, where a player picks a few quests from a pool and gains more by ascending, is a different
  quest economy, and it would have to be done on the Android side first so the two stay the same
  game.
- **Notification settings**: Options now has three switches of its own for the store filling up, for
  production stopping for want of materials, and for an automation running out, next to the existing
  production announcements switch. Each one is saved with the rest of the settings.
- **No cloud saves.** There is no server of ours to put a save on and nothing deployed, so rather
  than pretend, the game keeps a good copy of the save beside it, and export and import move a game
  between machines by hand.

## 2.0, December 2026

The Windows port catches up with the Android game's 0.9.22, and takes the behaviour fixes that
came with it.

- **The tables are 0.9.22's**: 52 products including Regalia, Sceptre, Throne and Reliquary, 789
  quests with the eight gold rungs up to 192 billion, and 20 estate levels. Taken from the Android
  game's own data file, which is now kept beside the port so the two can be compared.
- **Money never touches a floating point value**, the storage extension price stops at a cap instead
  of wrapping, and a percentage reward rounds up so a one percent quest pays something.
- **A save that cannot be read is not a lost round any more**: every save keeps the last good copy
  beside it, a save that will not read is replaced from that copy, and the game says so when it
  starts. This is the one change in this release that protects something he cannot get back.
- **Automation keeps producing for the minutes he paid for**, even when the game was closed, instead
  of stopping at the first cycle it missed.
- **Automation is quiet**: a slot that restarts itself says nothing. What he does hear, once, is the
  store filling up, and it now says what is in there so he knows what to sell.
- **Loading a save takes two taps** and says what it replaces, so a stray enter cannot throw away
  the round he is playing.
- **Smaller things the Android game now says**: the chest says what it holds before he opens it, the
  city says what everything in the store is worth, a reward that covers every site says "every site"
  instead of "at None", the picker says what a product is made of and how many a cycle makes, and a
  long wait is said in minutes rather than hundreds of seconds.
- **The map opens with Options, the codex and the statistics**, as the Android game does, and
  Options carries a row saying which version this is and which Android release it follows.

## 2.0, December 2026

The Android port's 0.9.22 tables, and the three fixes that change what a player earns.

- **The tables are 0.9.22's**: 52 products, 789 quests, 20 estate levels. That brings the four goods
  above the Crown (Regalia, Sceptre, Throne, Reliquary) with their chains, the eight gold rungs up to
  192 billion, and the gentler quest scaling that goes with them. `gamedata.json` is now that port's
  file, and `gen_data.py` reads the big quest targets as 64 bit numbers, which the last gold rungs
  need.
- **Percentage rewards round up.** Rounding down meant a one percent reward on a cheap good came to
  the same price again, so about 150 quests paid nothing at all. A sale price is worked out with
  rounding up now, as it is in the Android game.
- **The storage extension price stops at a quadrillion** instead of growing by half for ever and
  eventually running past what a 64 bit number holds.
- **Bag of Gold doubles.** Every "have this much gold in the bank" quest claimed doubles what it
  pays a minute, from 200 up, twenty times over to 209,715,200. Those quests no longer pay flat
  gold; they say what the rate is now instead. The doubling is worked out from the quests already
  claimed, so an older save picks it up as it loads.
- The selftest and the tests check the new counts, that the four goods are in the tables, that a
  bank rung's 192 billion target is read as a 64 bit number, the rounding, the cap, the twenty
  doublings and the doubled payment.

## 1.9, December 2026

More to look at, none of it changing the game underneath.

- **X opens the codex**, a written-out reference to everything in the game. Products: where each one
  is made, how many per cycle and how long that takes, what it sells for, what it is made of and what
  it is used in. Sites: what each one makes, what it costs to open, what the next slot and automation
  cost, and a line about the place itself. Boosts: what each does, what it costs, how long it lasts,
  and what unlocks it while it is still locked. Estate: every level with the goods it wants and the
  gold it can be built with instead. The number keys 1 to 4 change the section.
- **Y opens the statistics**: gold now and the best ever held, the round and ascensions, quests
  completed, products and recipes unlocked, sites open, estate level, storage, goods made and sold,
  chests opened, boosts used, the princess's favour, and the time played across every round.
- The save now keeps the time played, so the figure carries over rather than starting again each
  time the game is opened.
- Both keys work from anywhere, and the same key closes the screen again. Nothing in either screen
  changes the game: no gold moves, nothing unlocks, and the balance is exactly the Android source's.

## 1.8, December 2026

The staff tools, on the player list, proven against the local stub.

- **The application key on F1** opens a staff menu for the highlighted player: promote to manager,
  developer or admin, demote, kick, ban, temporary ban for 5, 30, 60 minutes or a day, lift a ban,
  disable a feature, enable a feature, warn, clear warnings, back. The obvious neighbours of the list
  Arvin gave are the ones added: unban, clear warnings, the ban lengths and the feature toggle.
- **The client never decides a rank or a permission.** It sends `action`, `target` and `value` to
  `<origin>/staff` and shows what the server answers, refusals included, in plain words.
- **Anything destructive asks first**, naming the player and saying what will happen to them:
  "Ban Tester from the server. They cannot come back until the ban is lifted."
- The menu is closed unless a server is set and the server's own answer says the player is staff;
  otherwise the key says so and contacts nothing.
- The stub answers `/staff` too, and `--stafftest <url>` walks the whole menu as an admin, then as a
  manager being refused, then as a player who has no menu.

## 1.7, December 2026

The parts of the online layer that do not need a live server, built and proven against a local stub.

- **Slash opens a chat line**: type, Enter sends, Escape leaves. `/who` lists the players, `/help`
  lists the commands, `/motd` and some text sets the message of the day.
- **Chat has its own buffer**: every line, incoming or his own, lands in the Chat buffer beside All,
  Production, Money, Quests and System, and is fetched every few seconds while a server is set.
- **F1 to F4** show who is online with their ranks, the server's ping, its uptime and the message of
  the day. The introduction moved to Control with F1 and repeating the last line to Control with F4.
- **Ranks**: player, manager, developer and admin. The message of the day can only be set by the
  last three, checked against the rank the server gives, and the server checks it again.
- All of it is off unless a server is set: with none, the keys say so and nothing is contacted.
- `tests/leaderboard_stub.py` now serves chat, server status and the message of the day too, and
  `--onlinetest <url>` drives the whole layer against it.

## 1.6, December 2026

The buffer keys Arvin asked for, laid out the way Ultra World and Ultimate Life do it.

- **Comma and period** step back and forward through the entries of the buffer he is in.
- **Shift with comma or period** jumps to the first or the last entry.
- **Left and right brackets** change the buffer category.
- Nothing was taken away: up and down still step through entries, left and right still change
  category, Home and End still jump to the ends, Enter still hears a line again and M still mutes.
- The buffer header and the help both name the new keys.

## 1.5, December 2026

A leaderboard client, matching the mini games launcher's contract.

- **L opens the leaderboard**: your best, the server in use, a row that fetches the board, and a
  row that sends your best after asking first. The board comes back as rank, name and value.
- The score is gold held at once, the highest you have ever had. Slug `crafting-kingdom`, order
  high, maximum one trillion gold.
- A name and a server live in `crafting_kingdom_settings.txt` (`name`, `leaderboard`), or can be
  passed at startup with `--name` and `--leaderboard`. The device id is a lowercase UUID v4 made
  once and kept.
- Nothing is sent unless the player confirms, and only when his best beats what he has already
  sent. Busy and refused answers are spoken in plain words, including the server's code.
- `tests/leaderboard_stub.py` implements the contract locally so the client can be tested without
  a server; nothing is deployed.

## 1.4, December 2026

Message buffers, the way Ultra World and Ultimate Life keep them.

- **B opens the buffers.** Everything the game says is kept in a history sorted into All,
  Production, Money, Quests and System, so a line that arrived while he was elsewhere can be heard
  again. Up and down step through it, left and right change buffer, Enter hears a line again, Home
  and End jump to the ends, and Escape or B closes it. Every line carries how long ago it happened
  ("just now", "20 seconds ago", "5 minutes ago").
- **M mutes the buffer he is in**: new lines are still kept but not spoken as they arrive, which is
  what makes a busy Production buffer bearable while he is selling.
- Each buffer keeps its last 200 lines and drops the oldest first.
- The summary on S, the repeat on Backspace, the sell amount, produce-all and the idle reasons are
  unchanged; no balance numbers were touched.

## 1.3, December 2026

Four things to make it quicker to play by ear, and one to make it clearer. No balance changes.

- **S speaks a summary**: gold, what each workshop is producing and when the next thing is ready,
  the three most valuable things in the store and their worth, the running boosts, whether a chest
  or the princess's gift is waiting, and the round.
- **Backspace repeats the last action**: starting a slot, selling, claiming, automating, buying a
  slot or extending storage, whatever it was.
- **P starts everything that is ready**, at the workshop he is on or, from the map, everywhere at
  once, and says how many started and how many could not.
- **The city sells an amount**: left and right choose 10, 100, 1000 or all, and the row says what
  that amount is worth before Enter sells it.
- **Idle slots say why**: waiting for ingredients, waiting for room in the store, or not started.
- **The estate says what he already holds** of each good it wants, and **the princess says when
  her next gift is**.
- The number keys on the map jump straight to a workshop, and E on the map sells everything.

## 1.2, December 2026

- Sound is now the original game's: the effects and the music are the files the Android port
  carries in `res/raw`, wired to the same events, and the port no longer generates any audio of
  its own. `make_sounds.py` is gone. The mapping is in the README and the credit in `SOURCES.txt`.
- `--autoplay <seconds>` runs the real game loop with a scripted player, for the bug test.
- Escape from a workshop now goes back to the map; it used to stay on the workshop.
- The selftest checks that every sound file and the music are beside the executable.
- Android fixes on this branch, not on main: a boost that unlocks on production was checking
  lifetime sales instead of lifetime production, and a rerolled quest now really asks for its new
  product and starts counting from zero, so what it says and what it counts are the same thing.

## 1.1, December 2026

Checked against the Android port's main branch and brought in line with it where it differed.

- Ascension now resets exactly what the source resets: gold, storage cap, extensions, the next
  storage price, storage, lifetime sales and production, recipes, sites, rerolls and quest
  baselines, keeping claimed quest rewards and adding one to the round count. The estate, the
  princess (stamp, favour and last gift day), any boost still running, the chest on the map and
  the lifetime chest and boost counters now survive an ascension, as they do in the source. A test
  ascends and checks every one of those fields.
- An Options screen on the map: music volume, effects volume, mute switches for each, production
  announcements on or off, and save export and import. Settings are kept in
  `crafting_kingdom_settings.txt` beside the executable, so a save or an ascension never changes
  them. The export writes a file beside the executable and copies the save to the clipboard; the
  import reads the clipboard, falling back to the exported file.
- Background music, generated by `make_sounds.py` like every other sound, following the music
  volume and mute switch.
- The README now says plainly what the port does not have: English only, no background
  notifications when the game is closed, its own sounds rather than the original's.

## 1.0, December 2026

First Windows release.

- The whole game loop: eight production sites, forty-eight products, recipes and ingredients,
  storage, selling in the city, five boost slots, the princess, the estate, treasure chests,
  quests and ascension.
- The balance is the Android port's, value for value, including the numbers it marks PLACEHOLDER
  (the storage price curve, the automation length, the boost cost and duration, the princess
  numbers, the estate gold multiplier, the chest timers and the reroll and boost base costs).
- Every screen is one spoken list: up and down move, enter acts, escape goes back. The header of
  each screen is read on entry, and each row is read as you pass it.
- Speech goes through NVDA, JAWS, ZDSR or any other screen reader that NVGT can see, and through
  the built in voice when no screen reader is running. With no sound output device the game still
  speaks everything; sounds are simply left out.
- Saves are plain text beside the executable, written on exit and every minute, and read back at
  start.
- One deliberate change from the Android port: rerolling a quest there only changed the sentence it
  read out, while progress still counted the original product. Here a rerolled quest really does
  ask for the new product, and it starts counting from zero at the moment of the reroll. The
  reward and the step stay the same, so the balance is unchanged.
- Numbers are spoken in full: thousand, million, billion, trillion, never M, B or T.
