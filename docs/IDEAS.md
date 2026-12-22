# Crafting Kingdom Access - the idea ledger

Every idea any round of this programme has produced, one row each, with the lens it came from and where it stands today.

It exists because round one's 50 ideas lived only in the conversation that produced them. Nothing in the repo recorded them, so every round-two brainstormer had to rebuild them from the transcript by hand; two did it independently and both reported the same gap. This file is the record from now on.

## The rule

Read this file before proposing anything. Every brainstormer, every round, first.

- If your idea is already here, say which id it is and skip it. If yours is different, say what is different.
- A row with status `built` is in the tree. Do not propose it again.
- A row with status `rejected` was turned down by a decision. Quote the decision, do not re-argue it.
- A row with status `below the 7.5 floor` was scored under 7.5 by the ten-agent panel and came out or went back.
- A row with status `queued` is a live candidate. `round two` means it is one of the items in the round two build brief; `later round` means it is waiting for a round after that.

## Status vocabulary

| Status | Means |
|---|---|
| built | In the tree on main. The commit is in the last column. |
| queued | Not built. Still a candidate. The last column says which round has it. |
| rejected | A decision went against it. The last column quotes the decision. |
| below the 7.5 floor | The panel scored it under 7.5 and it came out or went back to the coders. |

## Ids

`R<round>-<lens letter><number>`, for example `R1-A3` is round one, accessibility lens, third idea.

The letters per round:

| Round | Letters |
|---|---|
| 1 | A accessibility, E economy and progression, T technical quality, R retention, C content |
| 2 | A audio and sound, E long-term economy, S speed and responsiveness, U untouched screens, O new-player onboarding |

Ids are permanent. Never renumber a row, never delete one, never reuse an id. A row that gets built keeps its id and its status changes to `built`.

## How to add a round

Append one table per lens, or one table per round in the same shape as the two below. Fill every column. A row whose status you cannot justify from the code or a commit does not go in until you can say why.

## Where the programme stands

- Round one: five lenses, 50 ideas, shipped at `eea23ce` on main. Signing commit `5d37b9c` sits on top of it.
- Round two: five lenses, 49 ideas, reported 22 Dec 2026. The build brief is cut from `5d37b9c`.
- Totals: 99 ideas recorded. 17 built, 82 queued, 0 rejected, 0 below the 7.5 floor as a whole idea.

Two built features were sent back by the round one panel and came out again (see R1-A1). Round one's CHANGELOG has no entry for its own build; the round one work is read from the 23 commits between `7100102` and `eea23ce`, which is what the `built` column cites.

## Round one - 22 Dec 2026

Five lenses, 50 ideas, shipped at `eea23ce`. Base was `7100102`.

### Accessibility

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R1-A1 | Accessibility | 1 | Announce the screen he lands on | Every navigation played a sound and swapped the list, so nothing named the new screen and TalkBack was left in a list that no longer existed. | built | The announcement half shipped (`b7ad25f`). The focus half was reverted at the panel: the accessibility delegate replaced Compose's own and left TalkBack one blank view (`6e3b819`). The spoken heading is the only thing that names a screen today. |
| R1-A2 | Accessibility | 1 | A Messages buffer and repeat last message | One message was kept, drawn as the top row of the scroll, so a sale total could only be re-heard by scrolling up and a second message overwrote it. | queued | Not built. The announcement row still holds one line. No `Messages.kt` in the tree at `5d37b9c`. |
| R1-A3 | Accessibility | 1 | Stop the castle board growing without limit | The board emitted every claimed step of every chain, so a mid-game board was over a hundred rows and the claimable ones were scattered through it. | built | Built as James chose it: a claimed step leaves the board at once (`0d3e38a`, `QuestBoardTrimTest`). Not the collapsed-chain view this idea proposed; he was asked and said remove them. |
| R1-A4 | Accessibility | 1 | Stop the site screen rebuilding once a second | The clock bumped `revision` every second on a site screen, rebuilding every row, and a producing slot's line carried seconds, so TalkBack re-read under his focus. | queued | Still one `revision++` per second. `R2-S5` is the measured slice of this. |
| R1-A5 | Accessibility | 1 | Say what happens while he is on another screen | A quest becoming claimable, automation running out, a boost ending, a chest appearing off the map and the gift opening were all silent. | built | One coalesced line, with a count where a count is what he needs (`e4342e8`), refined in `bda48fb`. |
| R1-A6 | Accessibility | 1 | One status row that saves eight screen visits | The map said how many boosts were active and how many slots produced, but not what or when, so he opened every site and held the times in his head. | queued | Not built. No status row or screen in the tree. |
| R1-A7 | Accessibility | 1 | One row per slot, other actions as custom actions | Three rows per slot made a five-slot site fifteen rows before the buy-slot row. | queued | Not built. The three rows remain, though each now names its site and slot (`9696f17`). |
| R1-A8 | Accessibility | 1 | Lazy list, stable keys, focus follows the row acted on | A plain Column with no keys composed every row, so a chest insertion, a claim or a returning picker shifted rows under the reader. | queued | Not built. No `LazyColumn` and no `key(` in `MainActivity.kt` at `5d37b9c`. `R2-S9` covers it again. |
| R1-A9 | Accessibility | 1 | A verbosity setting and headings for groups | Every row was written at one length and the only heading on a screen was its header. | queued | Not built. No verbosity strings or setting. |
| R1-A10 | Accessibility | 1 | An in-app help screen | There was no way inside the game to learn the gestures or what each screen holds. | built | `HelpScreen.kt`, wired in `25e52f5`, wording corrected in `bda48fb`. Its "read once on first launch" half was not built; `R2-O9` covers that. |
| R1-A11 | Accessibility | 1 | Announcement priority | Every message interrupted, so a production finish cut him off mid-sentence while he read a long quest line. | built | NOW and LATER, with routine lines held and dropped if he acts first (`b7ad25f`). `R2-S8` refines it. |

### Economy and progression

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R1-E1 | Economy | 1 | Bag of Gold's doubling ladder is the whole late game | Twenty gold quests each doubled the boost's rate while an activation cost about 3,000 gold, so one repeated row out-earned the entire factory. | queued | The cost half shipped on his call: an activation now costs one minute of what it pays (`0d3e38a`, `b7b7be1`, `BoostCostTest`). The doubling itself is untouched, so the dominance stands. `R2-E2` is the round two take on the top of that ladder. |
| R1-E2 | Economy | 1 | The Jeweler's recipe prices are a wall only the exploit crosses | Five recipes cost 3.9 billion against a 30 million site unlock, about 590 hours of the whole factory, and the game says the number with no scale attached. | queued | Not built. Needs James on how long the late game should be. |
| R1-E3 | Economy | 1 | Say what a craft is worth | The product line gave price, time and ingredients but never what the ingredients cost or what the slot earns an hour. | queued | Not built. The codex got the reverse edge (`R1-C3`), not the value line. |
| R1-E4 | Economy | 1 | Four recipes destroy value and two add nothing | Cut Stone, Rug, Ladder, Fishing Rod, Cheese and Alloy sold for what their goods cost or less, and the estate then asked for 800 Ladder and 900 Fishing Rod. | built | Eight products repriced, including the two below them (`23d2809`), held by `RecipeValueTest` for all 52. |
| R1-E5 | Economy | 1 | A slot's price climbs and its output never does | Every slot at a site produces the same while prices climb 1.5 times a step, so the correct play is to stop at ten slots and pour everything into the Jeweler, and nothing says so. | queued | Not built. `R2-E3` extends the curve past 36 slots instead of flattening it. |
| R1-E6 | Economy | 1 | About 220 quest rewards do nothing | The minus 90 percent caps meant 212 rewards changed no number when claimed, 124 of them automation. | built | Percentage rewards compound instead of summing into a clamp, and a None reward means every site (`0d3e38a`). The automation floor (`0f7162d`) leaves 22 past it. |
| R1-E7 | Economy | 1 | Three automation quests can never be completed | MinAutomationCount counted slots running automation right now, so 150, 250, 500 and 1,000 were impossible at 296 slots. | built | Counts slots that own automation, and the ladder is rescaled to 5, 25, 50, 150, 250, 280, 296 (`0d3e38a`, `b7b7be1`, `0f7162d`). |
| R1-E8 | Economy | 1 | Ascending is a pure loss | A reset took gold, sites, slots, recipes and storage and gave back bigger chests, while boost and reroll costs multiplied with the round. | queued | Not built. `R2-E5` is the round two take, charters. |
| R1-E9 | Economy | 1 | The two daily hooks pay flat amounts that stop mattering | The princess gift was 100 times the gift count and chests 200 to 1,000, so by day thirty both were noise while the favour and the chest quests were the real value. | queued | Not built. `R2-E6` is the round two take. |
| R1-E10 | Economy | 1 | Nothing makes him change what he produces | The best product per slot never changes, so the game is one decision repeated, and the city screen has no reason to exist. | queued | Not built. `R2-E7` contracts and `R1-C1` orders are the two proposals in this space. |

### Technical quality

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R1-T1 | Technical | 1 | Take the save off the UI thread | Every action and every finished production serialised the whole round on the drawing thread, and a failed write was swallowed. | built | One writer thread, a debounce, a synchronous write on leaving, and a spoken failure once per streak (`b7ad25f`), snapshotted on the drawing thread in `2e11cc7`. |
| R1-T2 | Technical | 1 | Index the data tables | Every lookup walked all 789 quests, once per claim and once per row, so a city screen did about 620,000 comparisons per product. | built | Tables indexed and a reward total cached until a claim or a boost changes it (`b7ad25f`). |
| R1-T3 | Technical | 1 | Version the save and keep a known-good copy | `toJson` wrote no version, so nothing could be migrated or refused, and the `.bak` was overwritten every save. | built | A save shape, a migration hook, a per-version copy, and a save from a newer build refused rather than opened (`b7ad25f`, shape 3 in `2e11cc7`). |
| R1-T4 | Technical | 1 | Make state observable instead of a manual revision counter | The UI refreshed only because each mutation site remembered `revision++`, so one forgotten call showed stale gold or a slot that was not producing. | queued | Not built. The counter is still the mechanism. |
| R1-T5 | Technical | 1 | Lazy rows | Every row was composed and formatted even off screen, and the castle board rebuilt whenever a production finished. | queued | Not built. `R2-S9` covers it. |
| R1-T6 | Technical | 1 | Stable row identity | The chest row was inserted mid-list, shifting every row below it, so the focused row silently became a different row. | queued | Not built. `R2-S9` covers it. |
| R1-T7 | Technical | 1 | Say what happened while he was away | Production, automation and Bag of Gold were reconciled from timestamps in silence on the first tick. | built | The away report (`71db961`), counting every cycle and naming a full store (`bda48fb`). |
| R1-T8 | Technical | 1 | A crash that saves itself and leaves a note | No uncaught handler existed, so a crash lost everything since the last save and left him with nothing to report. | built | `CrashGuard.kt` writes the round, keeps one stack line with the version, and Options exports it (`402d173`), with the write lock and fsync in `6e3b819`. |
| R1-T9 | Technical | 1 | WatchService schedules instead of polling | It re-read and re-parsed the whole save every 60 seconds and its alert key meant a second automation ending never notified. | queued | Not built. `WatchService.kt` still does `delay(60_000)`. |
| R1-T10 | Technical | 1 | Startup: say something immediately | Data parse, save load, music decode and TTS init all ran before the first composition, so launch was seconds of silence. | queued | Not built. `R2-S10` covers it. |
| R1-T11 | Technical | 1 | A harness that runs the app, not its source text | All the tests were JVM only and several were greps over `MainActivity.kt`, so focus loss and double speech were untestable. | queued | Not built. No `androidTest` in the tree. |

### Retention

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R1-R1 | Retention | 1 | While-you-were-away report | One spoken line on open saying how long, what finished, what is in storage and what it is worth, what is still automated and whether the gift waits. | built | `71db961`, corrected to count automated cycles and to name a full store (`bda48fb`). |
| R1-R2 | Retention | 1 | Say when a quest is ready to claim | A completed quest was silent; the castle header counted them and nothing else in the app mentioned it. | built | Part of the coalesced notices (`e4342e8`), which never announce a chest while he is on the map (`bda48fb`). |
| R1-R3 | Retention | 1 | A daily three | Three short goals resetting with the princess, drawn from quests already unlocked, giving a session a beginning and an end. | queued | Not built. |
| R1-R4 | Retention | 1 | Make the princess streak visible and forgiving | Show the streak and the next gift time, notify when it opens, and allow one missed day instead of zeroing favour without warning. | queued | Not built. `R2-U8` states the streak without changing it. |
| R1-R5 | Retention | 1 | One next-up line on the map | One row naming the thing closest to done, turning the board from a browse into a target. | queued | Not built. `R2-O1` names the next action for a fresh save only, for six steps. |
| R1-R6 | Retention | 1 | Ascension that pays | A permanent spoken bonus per round, said in the confirmation, so the reset reads as a trade. | queued | Not built. `R2-E5` charters is the round two take. |
| R1-R7 | Retention | 1 | Start everything that is ready | Restarting every free automation by hand is about 290 swipes per ten-minute cycle. | queued | round two, as `R2-S3`. |
| R1-R8 | Retention | 1 | Codex and statistics | Both existed in the Windows port and neither existed on Android. | built | `Codex.kt`, `CodexScreen.kt`, `StatisticsScreen.kt`, wired in `25e52f5`; the two counters it needed in `e4049c2`. |
| R1-R9 | Retention | 1 | A first-session ladder | Five spoken steps until they are done, so day one is not eight sites he cannot afford and no statement of what to do next. | queued | round two, as `R2-O1`, which is the six-step version. |
| R1-R10 | Retention | 1 | Chests that scale with what he owns | A 3 to 8 minute chest paying at most 1,800 gold is a nag by day thirty, and its chime trains him to ignore the app. | queued | Not built. `R2-E6` is the round two take. |

### Content

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R1-C1 | Content | 1 | City orders | Two or three standing orders asking for goods in quantity, refreshing on a timer, giving the 18 sell-only goods a reason to be held. | queued | Not built, and it needs his yes first: it is a new design in the territory of the merchant he killed for good. `R2-E7` contracts are the same shape with a deadline. |
| R1-C2 | Content | 1 | Site sets | Each site's goods become a set to complete, one line per site, with a one-off reward. | queued | Not built. |
| R1-C3 | Content | 1 | Used-in lines and a supply reference | A product line never said what the good is for, so the ingredient graph was invisible and 18 dead ends looked like any other good. | built | `Codex.usedIn`, with the chain read-out (`67d6341`, `e519697`, wording in `bda48fb`). |
| R1-C4 | Content | 1 | Mixed-goal quests | Quests asking for two things at once, with a progress line saying which half is done. | queued | Not built. |
| R1-C5 | Content | 1 | Estate rooms | Twenty identical transactions become levels with a spoken purpose, and the top four goods get a consumer. | queued | Not built. `R2-E4` extends the estate instead of giving the levels purposes. |
| R1-C6 | Content | 1 | A voice per site | Each site gets its own finish sound, so what finished is audible without reading a line. | queued | Not built. The round two audio lens threw out the pitch-by-site version on his own Showdown objection. |
| R1-C7 | Content | 1 | Round goals for ascension | Each round gets one named goal with a permanent reward, shown above the quest board. | queued | Not built. |
| R1-C8 | Content | 1 | Two recipes for one good | A quick cheap run and a slow rich run for the same product, chosen per slot. | queued | Not built. The expensive kind of data change: it changes what a slot means. |
## Round two - 22 Dec 2026

Five lenses, 49 ideas, reported against `5d37b9c`. Nothing in this round is built yet, so every row is `queued`; the last column says whether the item is in the round two build brief or waiting for a round after it.

### Long-term economy

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R2-E1 | Long-term economy | 2 | The sell ladders end in a wall of years | All 52 chains run 14 steps to the same target regardless of how fast the good is made, so the last step of Reliquary is 3,987 days and thirteen chains need over half a year. | queued | round two, brief `E1`: cap each step at the product's sustainable rate times a time budget, keeping every reachable target. |
| R2-E2 | Long-term economy | 2 | The top eight Bank rungs should ask for stock | Rungs 13 to 20 ask only for gold and each doubles the boost, so the top of the ladder is climbed by the boost it feeds and the factory is never involved. | queued | later round. Needs a new MinStored task type. |
| R2-E3 | Long-term economy | 2 | Slots carry on past 36 | Every price table stops at 36 slots, a hard ceiling of 288 and no sink for gold past it. | queued | round two, brief `E3`: slot n above 36 costs slot 36 times 1.5 to the n minus 36, first 36 unchanged. |
| R2-E4 | Long-term economy | 2 | The estate runs to 40 levels | The upper twenty are paid in the goods nothing else eats and each one gives a slot. | queued | later round. |
| R2-E5 | Long-term economy | 2 | Ascending pays in charters | One charter point per ascension plus one per 100 quests, six charters of three ranks, all structure rather than percentages. | queued | later round. |
| R2-E6 | Long-term economy | 2 | The three daily loops stop being pocket change | Princess gift, chest and reroll each take the larger of today's number and a share of the factory's income. | queued | later round. Nothing is ever lowered. |
| R2-E7 | Long-term economy | 2 | The city posts three contracts with a deadline | Three standing orders paying a premium if delivered in time, refreshed on a timer, so what he produces changes every hour or two. | queued | later round. Merchant-adjacent, so it needs his yes. |
| R2-E8 | Long-term economy | 2 | Selling in bulk lowers the price for a while | Each good carries a pressure counter so dumping a day's output tanks its price and he rotates what he makes. | queued | later round. The one idea here that punishes sell-all, which is the only fast action a blind player has; it needs the multiplier spoken per row before it could ship. |
| R2-E9 | Long-term economy | 2 | Each site gets one charter per round | Once per round each site takes Works, Pace or Trade, worth about 15 percent each, held until the next ascension. | queued | later round. |

### Speed and responsiveness

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R2-S1 | Speed | 2 | Sell everything at the top of the City | It was row 24 of 26, 1,092 characters and 24 swipes from the top, and it is the action he repeats every session. | queued | round two, brief `S1`: row 3, 57 characters, 3 swipes, kept adjacent to sell-an-amount. |
| R2-S2 | Speed | 2 | Claim every finished quest in one row | Claimable quests were scattered through 65 quest rows and about 50 reroll rows, so claiming five cost five searches of up to 120 rows. | queued | round two, brief `S2`: one row at index 3 calling `Engine.claim` per quest. |
| R2-S3 | Speed | 2 | Restart every automation in one row | 24 slots across four sites meant about 290 swipes per ten-minute cycle, roughly 1,700 an hour. | queued | round two, brief `S3`: one row per site and one on the map, restarting only slots that own automation. Also `R1-R7`. |
| R2-S4 | Speed | 2 | A site row that says whether entering is worth it | The map row did not say that automation had stopped or the store was full, so he entered every site to find out. | queued | later round. |
| R2-S5 | Speed | 2 | Stop rebuilding the screen every second | 60 rebuilds a minute on a site screen, and a focused row's text changing under TalkBack's focus. | queued | later round. The measured slice of `R1-A4`. |
| R2-S6 | Speed | 2 | Self-voiced input: one swipe, one row | A 300 px swipe moved 15 to 20 rows, and the gesture handler was re-created on every rebuild, cancelling a gesture in flight. | queued | later round. Self-voiced mode only. |
| R2-S7 | Speed | 2 | Shorten the quest reward phrase | A quest row is 105 characters and 65 of them make up 6,825 of the castle's 9,193, about two minutes of listening per pass. | queued | later round. These are words he approved, so it needs his ok. |
| R2-S8 | Speed | 2 | Announcement queue discipline | A tap waits 2.5 to 7 seconds behind a routine line because every message queues as an announcement. | queued | later round. Refines `R1-A11`. |
| R2-S9 | Speed | 2 | Lazy rows with stable keys | 127 nodes on the castle and 26 on the city, all composed, all handed to TalkBack on every swap. | queued | later round. Also `R1-A8`, `R1-T5`, `R1-T6`. Needs a device test before it ships. |
| R2-S10 | Speed | 2 | Cold start: the first screen before the quest table is parsed | 263 KB of data parsed on the main thread before the first composition, then the save inside it, so launch is silence. | queued | later round. Also `R1-T10`. |

### Untouched screens

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R2-U1 | Untouched screens | 2 | Sell part of a stack without typing | The pick rows gave a name and a count, then the amount screen wanted a number typed with TalkBack, on a flow committed after the last build he heard. | queued | round two, brief `U1`: price and stack total on the pick row, up to five quick amount rows labelled with the money. |
| R2-U2 | Untouched screens | 2 | The Sell row quotes what it will pay, and a refusal clears the field | The action row said only Sell and a refusal left the rejected text in the field to be deleted digit by digit. | queued | round two, brief `U2`: the label becomes the quote, recomputed as he types, and one Clear row. |
| R2-U3 | Untouched screens | 2 | The city warns before he sells what the estate is waiting for | Each stack row sells the whole stack on one tap with no buy-back, and the estate's needs live on another screen. | queued | round two, brief `U3`: the row names the need, and a keep row sells count minus need. |
| R2-U4 | Untouched screens | 2 | The estate screen says what he is short of | Needs and holdings were two rows apart, so he paired two lists by ear and did the subtraction. | queued | later round. |
| R2-U5 | Untouched screens | 2 | Buying a site takes two taps | The largest purchase in the game, 30,000,000 gold, bought on one double tap with no confirmation and no you-have. | queued | later round. The two-tap safety already exists for ascend and import. |
| R2-U6 | Untouched screens | 2 | Each city stack says what it is worth, and the storage row says what is free | The stack total and the free room were a multiplication and a subtraction away, on the screen he uses most. | queued | later round. |
| R2-U7 | Untouched screens | 2 | The boosts screen says how to unlock the sixteen locked boosts | A locked row said only that it was locked, while the codex already knew the reason. | queued | later round. |
| R2-U8 | Untouched screens | 2 | The princess screen says what her favour is worth | Favour was spoken only as a percentage, with no gold figure and no time left today. | queued | later round. States the mechanic, does not change it; `R1-R4` owns the forgiving streak. |
| R2-U9 | Untouched screens | 2 | The city says why a price is what it is | The unit price folded base, quest percentage, favour and boosts together, so he could not tell which one moved it. | queued | later round. |
| R2-U10 | Untouched screens | 2 | The picker marks the current product and whether a choice can run | Nothing marked the slot's product and nothing said a choice would stall on missing ingredients. | queued | later round. Close to `R1-C3`; if both land they belong on separate rows. |

### New-player onboarding

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R2-O1 | New-player onboarding | 2 | The heading names the next action, once | A fresh save met a heading of numbers and silence, and nothing said to buy the Lumberyard. | queued | round two, brief `O1`: one sentence from a six-step ladder, advancing on real events, one saved field, no new map row. Also `R1-R9`. |
| R2-O2 | New-player onboarding | 2 | Ask for notifications after the first sale | A system permission dialog was the first thing met, before any game content. | queued | later round. |
| R2-O3 | New-player onboarding | 2 | The first ten minutes run themselves | The first slot is automated free for ten minutes, on the house, so the first session is the idle loop and not a tap treadmill. | queued | later round. A balance gift of 10 gold once, derived rather than saved. |
| R2-O4 | New-player onboarding | 2 | The first finishes say where the goods went | Finished producing Logs, and an idle slot, with no location, worth or next action. | queued | later round. |
| R2-O5 | New-player onboarding | 2 | The first claim says the new price in gold | Ten percent higher sale prices at Lumberyard cannot be converted into money by a player who cannot see the prices. | queued | later round. |
| R2-O6 | New-player onboarding | 2 | The first sell rung is 10, not 100 | The first claim sits six to ten minutes away, and the rung he set is sell 100. | queued | later round. Needs his yes: it contradicts the ladder he specified. |
| R2-O7 | New-player onboarding | 2 | Storage full teaches the brake when it bites | The full-store line gave no worth and no price for room, at the one moment it matters. | queued | later round. |
| R2-O8 | New-player onboarding | 2 | Hold the first chest until the loop is learned | A chest worth up to ten times the first hour can arrive before the first sale. | queued | later round. |
| R2-O9 | New-player onboarding | 2 | A re-readable where-you-are | The nudge is spoken once and then lives in a row TalkBack cannot focus, and the next message overwrites it. | queued | later round. Covers the half of `R1-A10` that was not built. |
| R2-O10 | New-player onboarding | 2 | Say what he can afford | The site rows gave a price while his own gold sat only in the heading. | queued | later round. |

### Audio and sound

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R2-A1 | Audio | 2 | A fixed gain table for all 24 effects | The one-shot spread was 18.6 dB, so the cue that a cycle ended was 7.4 dB quieter than a button tap, and two files peaked at 0.0 dBFS. | queued | round two, brief `A1`: a per-file gain in a new `Levels.kt`, target peak minus 3.0 dBFS, attenuation only. |
| R2-A2 | Audio | 2 | The finish cue and the chest loop become audible | No gain can raise the finish cue without clipping it, and the chest loop sat 9 dB under the music. | queued | round two, brief `A2`: the finish cue as two layers, and one limiter pass on three loop files, noted in the README. |
| R2-A3 | Audio | 2 | The music has three levels instead of one | The music bed sits above the finish cue and above both loops. | queued | later round. Depends on how his phone ducks for TalkBack. |
| R2-A4 | Audio | 2 | The loops fade instead of snapping | A loop that starts and stops at full gain is a click on every site change, in the middle of speech. | queued | later round. |
| R2-A5 | Audio | 2 | Storage full gets a sound, and it comes back | A full store silently stops every slot and is one spoken line, up to 20 seconds late. | queued | later round. The single most expensive thing to miss. |
| R2-A6 | Audio | 2 | The last minute of an automation ticks down | Restarting is free but only from inside the app, and until he notices, every slot at that site is idle. | queued | later round. One slot only, never per site. |
| R2-A7 | Audio | 2 | One earcon for each thing the notices bundle | Quest ready, boost ended and chest appeared all wait for one bundled spoken line. | queued | later round. |
| R2-A8 | Audio | 2 | Two more streams, and the loops cannot be stolen | A burst of taps can kill a loop, because everything plays at the same priority. | queued | later round. Ships with `R2-A1` or not at all. |
| R2-A9 | Audio | 2 | A sound test screen in Options | A blind player has no way to learn what a chime means except by accident. | queued | later round. |
| R2-A10 | Audio | 2 | Audio focus, and what happens when the headphones come out | Another app's music plays over ours, and pulling the jack moves a looping production sound to the speaker in public. | queued | later round. |

## What round two is building

The round two build brief (cut from `5d37b9c`) takes eleven ledger rows. The brief calls them ten items and then lists eleven ids; the eleven are what the four coders were given.

| Brief id | Ledger id | Idea |
|---|---|---|
| E1 | R2-E1 | Cap the sell ladders at the product's sustainable rate times a time budget |
| E3 | R2-E3 | Slots past 36 at 1.5 times the last price |
| S1 | R2-S1 | Sell everything at row 3 of the City |
| S2 | R2-S2 | Claim every finished quest in one row |
| S3 | R2-S3 | Restart every automation in one row |
| U1 | R2-U1 | Sell part of a stack without typing |
| U2 | R2-U2 | The Sell row quotes what it will pay |
| U3 | R2-U3 | The city warns before he sells what the estate wants |
| O1 | R2-O1 | The heading names the next action, once |
| A1 | R2-A1 | A fixed gain table for all 24 effects |
| A2 | R2-A2 | The finish cue and the chest loop become audible |

The other 38 round two ideas are queued for a round after this one:

- Long-term economy: R2-E2, R2-E4, R2-E5, R2-E6, R2-E7, R2-E8, R2-E9
- Speed and responsiveness: R2-S4, R2-S5, R2-S6, R2-S7, R2-S8, R2-S9, R2-S10
- Untouched screens: R2-U4, R2-U5, R2-U6, R2-U7, R2-U8, R2-U9, R2-U10
- New-player onboarding: R2-O2, R2-O3, R2-O4, R2-O5, R2-O6, R2-O7, R2-O8, R2-O9, R2-O10
- Audio and sound: R2-A3, R2-A4, R2-A5, R2-A6, R2-A7, R2-A8, R2-A9, R2-A10

Six round one rows are also being carried forward by a round two row rather than built on their own: R1-R7 by R2-S3, R1-R9 by R2-O1, R1-A4 by R2-S5, R1-A8 by R2-S9, R1-T5 and R1-T6 by R2-S9, and R1-T10 by R2-S10. The round one row keeps its own id and status; the round two row is the one that gets built.

## Ideas that need James before anyone builds them

- R1-E2, R1-E5, R1-E8 and R2-O6 change how long the game is or how it opens; he set the numbers those would move.
- R1-C1 and R2-E7 are new mechanics in the territory of the merchant he killed for good.
- R2-S7 rewrites words he approved.
- R2-A3's cheapest fix is the 40 and 80 volume defaults he said to keep.
