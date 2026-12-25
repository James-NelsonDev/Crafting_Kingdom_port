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
| deferred | Wanted, and pushed to a named later round by a decision rather than by the panel. The last column says which round and whose decision. |
| below the 7.5 floor | The panel scored it under 7.5 and it came out or went back to the coders. |

## Ids

`R<round>-<lens letter><number>`, for example `R1-A3` is round one, accessibility lens, third idea.

The letters per round:

| Round | Letters |
|---|---|
| 1 | A accessibility, E economy and progression, T technical quality, R retention, C content |
| 2 | A audio and sound, E long-term economy, S speed and responsiveness, U untouched screens, O new-player onboarding |
| 5 | V reversibility, D decision support, N the game outside the app, P tempo, G records and recognition |
| 6 | F finding, H house rules, B blockages, L the clock, K keeping the save |
| 7 | W the words, M the watcher's life, Y memory, X the edges, I how he checks it |
| 8 | Q the quantities, J the refusals, Z the phone around the game, S the tap that spends, W what it claims |

Rounds three and four have no letter because they ran no brainstorm: they were carry-over rounds and their rows keep the round two ids they were written under.

Ids are permanent. Never renumber a row, never delete one, never reuse an id. A row that gets built keeps its id and its status changes to `built`.

## How to add a round

Append one table per lens, or one table per round in the same shape as the tables below. Fill every column. A row whose status you cannot justify from the code or a commit does not go in until you can say why.

## Where the programme stands

- Round one: five lenses, 50 ideas, shipped at `eea23ce` on main. Signing commit `5d37b9c` sits on top of it.
- Round two: five lenses, 49 ideas, built at `4f612f2`, which is 0.9.23, the build he confirmed.
- Round three: no new lens. Six rows round two left queued, built at `924e2f3` (0.9.24).
- Round four: no new lens. Five rows round two left queued, built at `4e1f6d7` (0.9.25), plus one row this ledger never had, `R4-F1`.
- Round five: five lenses, 35 ideas, reported 23 Dec 2026 against `badfc0b` (0.9.25) and built at
  `f9eacc6` and `c0b6a0e`, shipped as 0.9.26 on 23 Dec 2026.
- Round six: five lenses, 27 ideas, reported 23 Dec 2026 against `8a6cd2f` (0.9.26). It carries the
  three round five rows that did not ship, `R5-N1`, `R5-N2` and `R5-G1`, and it defers `R6-K1` to
  round seven by the assistant's call, not by James's. Nine of its ten rows are built at `f9e2493`
  and shipped as 0.9.27 on 23 Dec 2026; `K1` is deferred again, to round eight.
- Round seven: five lenses, 30 ideas, reported 23 Dec 2026 against `f9e2493` (0.9.27). All ten of
  the rows it set out to build are in the tree: the words and the record of nothing at `3f3b1a5`,
  the watcher's life and the test alert at `dde0c9c`, memory and the resume report at `56b8bec`,
  with the background save that keeps the watcher honest at `ba5d4e4`, merged at `4bf750c`,
  `5bbd386` and `8442bf4` and shipped as 0.9.28 at `e027dea`. Three of its rows are still queued for
  a later round and seventeen were rejected. `R6-K1` was deferred a second time, to round eight.
- Round eight: five lenses, 30 ideas, reported 24 Dec 2026 against `e027dea` (0.9.28). Ten rows to
  build now, six queued for a later round, sixteen rejected. `R6-K1` is carried into it and goes
  first, and `R2-A10` is carried with it.
- Totals: 223 rows recorded. 67 built, 91 queued, 65 rejected, 0 deferred, 0 below the 7.5 floor
  as a whole idea. The 67 is 66 ideas built plus one defect fixed rather than proposed (`R5-X1`).
  The ten rows round eight is building are counted as queued until they land, which is how every
  round before it was counted. `R6-K1` is no longer deferred: it is queued for round eight, first.

Rounds three and four were carry-over rounds, not lens rounds: each took rows an earlier round had already written and left queued. That is why the ledger names no lens for them and why the lenses spent after four rounds were still the ten from rounds one and two.

Round five was a lens round again and spent five more, so fifteen lenses are spent in all and round six must not reuse any of them. The fifteen, in order: accessibility, economy, technical quality, retention, content (round one); long-term economy, speed and responsiveness, untouched screens, new-player onboarding, audio and sound (round two); reversibility, decision support, the game outside the app, tempo, records and recognition (round five); finding, house rules, blockages, the clock, keeping the save (round six), so twenty are spent and round seven must not reuse any of them. Round seven spent five more - the words, the watcher's life, memory, the edges and how he checks it - and round eight five more - the quantities, the refusals, the phone around the game, the tap that spends and what it claims - so thirty are spent and round nine must not reuse any of them.

Two built features were sent back by the round one panel and came out again (see R1-A1). Round one's CHANGELOG has no entry for its own build; the round one work is read from the 23 commits between `7100102` and `eea23ce`, which is what the `built` column cites.

## Round one - 22 Dec 2026

Five lenses, 50 ideas, shipped at `eea23ce`. Base was `7100102`.

### Accessibility

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R1-A1 | Accessibility | 1 | Announce the screen he lands on | Every navigation played a sound and swapped the list, so nothing named the new screen and TalkBack was left in a list that no longer existed. | built | The announcement half shipped (`b7ad25f`). The focus half was reverted at the panel: the accessibility delegate replaced Compose's own and left TalkBack one blank view (`6e3b819`). The spoken heading is the only thing that names a screen today. |
| R1-A2 | Accessibility | 1 | A Messages buffer and repeat last message | One message was kept, drawn as the top row of the scroll, so a sale total could only be re-heard by scrolling up and a second message overwrote it. | built | Built in round nine, 0.9.30: 3568bf9 (a ten-line buffer, a repeat row, and a Messages screen under Options). Not built. The announcement row still holds one line. No `Messages.kt` in the tree at `5d37b9c`. |
| R1-A3 | Accessibility | 1 | Stop the castle board growing without limit | The board emitted every claimed step of every chain, so a mid-game board was over a hundred rows and the claimable ones were scattered through it. | built | Built as James chose it: a claimed step leaves the board at once (`0d3e38a`, `QuestBoardTrimTest`). Not the collapsed-chain view this idea proposed; he was asked and said remove them. |
| R1-A4 | Accessibility | 1 | Stop the site screen rebuilding once a second | The clock bumped `revision` every second on a site screen, rebuilding every row, and a producing slot's line carried seconds, so TalkBack re-read under his focus. | queued | Still one `revision++` per second. `R2-S5` is the measured slice of this. |
| R1-A5 | Accessibility | 1 | Say what happens while he is on another screen | A quest becoming claimable, automation running out, a boost ending, a chest appearing off the map and the gift opening were all silent. | built | One coalesced line, with a count where a count is what he needs (`e4342e8`), refined in `bda48fb`. |
| R1-A6 | Accessibility | 1 | One status row that saves eight screen visits | The map said how many boosts were active and how many slots produced, but not what or when, so he opened every site and held the times in his head. | built | Built in round nine, 0.9.30: 6f0ed8f, placed last in a1b9d4d (one map row, after the eighth site so no site row moves). Not built. No status row or screen in the tree. |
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
| R1-E3 | Economy | 1 | Say what a craft is worth | The product line gave price, time and ingredients but never what the ingredients cost or what the slot earns an hour. | built | Built in round ten, 0.9.31: 938ccd1 (the picker row says what the ingredients are worth). Not built. The codex got the reverse edge (`R1-C3`), not the value line. |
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
| R2-E1 | Long-term economy | 2 | The sell ladders end in a wall of years | All 52 chains run 14 steps to the same target regardless of how fast the good is made, so the last step of Reliquary is 3,987 days and thirteen chains need over half a year. | built | Built in round two, `dd6e1a3`: each step from 4 asks for what the whole factory makes in `Tuning.SELL_CAP_HOURS` hours and never for more than it asked before, so every reachable target stayed reachable. Held by `SellLadderCapTest`. |
| R2-E2 | Long-term economy | 2 | The top eight Bank rungs should ask for stock | Rungs 13 to 20 ask only for gold and each doubles the boost, so the top of the ladder is climbed by the boost it feeds and the factory is never involved. | queued | later round. Needs a new MinStored task type. |
| R2-E3 | Long-term economy | 2 | Slots carry on past 36 | Every price table stops at 36 slots, a hard ceiling of 288 and no sink for gold past it. | built | Built in round two, `dd6e1a3`: slot n above 36 costs slot 36 times 1.5 to the n minus 36, first 36 unchanged, capped at `MAX_SLOT_PRICE`. `SlotAboveTheTableTest`. |
| R2-E4 | Long-term economy | 2 | The estate runs to 40 levels | The upper twenty are paid in the goods nothing else eats and each one gives a slot. | built | Built in round four, `15e29c6`: levels 21 to 40 are paid in Regalia, Sceptre, Throne and Reliquary, and each one hands him a free slot (`Tuning.ESTATE_FREE_SLOT_FROM`). `EstateFortyTest`. |
| R2-E5 | Long-term economy | 2 | Ascending pays in charters | One charter point per ascension plus one per 100 quests, six charters of three ranks, all structure rather than percentages. | queued | later round. |
| R2-E6 | Long-term economy | 2 | The three daily loops stop being pocket change | Princess gift, chest and reroll each take the larger of today's number and a share of the factory's income. | built | Built in round four, `15e29c6`: the gift, a chest and a reroll each take the larger of their old number and a share of income, and nothing is ever lowered. `DailyLoopsScaleTest`. |
| R2-E7 | Long-term economy | 2 | The city posts three contracts with a deadline | Three standing orders paying a premium if delivered in time, refreshed on a timer, so what he produces changes every hour or two. | queued | later round. Merchant-adjacent, so it needs his yes. |
| R2-E8 | Long-term economy | 2 | Selling in bulk lowers the price for a while | Each good carries a pressure counter so dumping a day's output tanks its price and he rotates what he makes. | queued | later round. The one idea here that punishes sell-all, which is the only fast action a blind player has; it needs the multiplier spoken per row before it could ship. |
| R2-E9 | Long-term economy | 2 | Each site gets one charter per round | Once per round each site takes Works, Pace or Trade, worth about 15 percent each, held until the next ascension. | queued | later round. |

### Speed and responsiveness

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R2-S1 | Speed | 2 | Sell everything at the top of the City | It was row 24 of 26, 1,092 characters and 24 swipes from the top, and it is the action he repeats every session. | built | Built in round two, `83a1bc0`: sell everything is the third row of the city, under the heading, the way back and the store row. `CityRoundTwoTest`. |
| R2-S2 | Speed | 2 | Claim every finished quest in one row | Claimable quests were scattered through 65 quest rows and about 50 reroll rows, so claiming five cost five searches of up to 120 rows. | built | Built in round two, `491959b`: one row under the castle heading claims every finished quest on the board through the same `Engine.claim` each row uses. `ClaimAllTest`. |
| R2-S3 | Speed | 2 | Restart every automation in one row | 24 slots across four sites meant about 290 swipes per ten-minute cycle, roughly 1,700 an hour. | built | Built in round two, `491959b`: one row per site and one on the map, restarting only slots that own automation. `RestartAllTest`. |
| R2-S4 | Speed | 2 | A site row that says whether entering is worth it | The map row did not say that automation had stopped or the store was full, so he entered every site to find out. | queued | later round. |
| R2-S5 | Speed | 2 | Stop rebuilding the screen every second | 60 rebuilds a minute on a site screen, and a focused row's text changing under TalkBack's focus. | queued | later round. The measured slice of `R1-A4`. |
| R2-S6 | Speed | 2 | Self-voiced input: one swipe, one row | A 300 px swipe moved 15 to 20 rows, and the gesture handler was re-created on every rebuild, cancelling a gesture in flight. | queued | later round. Self-voiced mode only. |
| R2-S7 | Speed | 2 | Shorten the quest reward phrase | A quest row is 105 characters and 65 of them make up 6,825 of the castle's 9,193, about two minutes of listening per pass. | queued | later round. These are words he approved, so it needs his ok. |
| R2-S8 | Speed | 2 | Announcement queue discipline | A tap waits 2.5 to 7 seconds behind a routine line because every message queues as an announcement. | built | Built in round four, `532e6ef`: `Announcement.QUIET_MS` holds a routine line for five quiet seconds and `ROUTINE_MAX_CHARS` caps the spoken form at 60 characters, while his own answers never wait. `RoundFourScreensTest`, `AnnouncementTest`. |
| R2-S9 | Speed | 2 | Lazy rows with stable keys | 127 nodes on the castle and 26 on the city, all composed, all handed to TalkBack on every swap. | queued | later round. Also `R1-A8`, `R1-T5`, `R1-T6`. Needs a device test before it ships. |
| R2-S10 | Speed | 2 | Cold start: the first screen before the quest table is parsed | 263 KB of data parsed on the main thread before the first composition, then the save inside it, so launch is silence. | queued | later round. Also `R1-T10`. |

### Untouched screens

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R2-U1 | Untouched screens | 2 | Sell part of a stack without typing | The pick rows gave a name and a count, then the amount screen wanted a number typed with TalkBack, on a flow committed after the last build he heard. | built | Built in round two, `83a1bc0`: the pick row carries the unit price and the stack total, and the amount screen offers up to five quick amounts labelled with the money. `CityRoundTwoTest`. |
| R2-U2 | Untouched screens | 2 | The Sell row quotes what it will pay, and a refusal clears the field | The action row said only Sell and a refusal left the rejected text in the field to be deleted digit by digit. | built | Built in round two, `83a1bc0`: the sell row is the quote, recomputed as he types, with one Clear row beside it (`Selling.quote`). `SellAmountTest`. |
| R2-U3 | Untouched screens | 2 | The city warns before he sells what the estate is waiting for | Each stack row sells the whole stack on one tap with no buy-back, and the estate's needs live on another screen. | built | Built in round two, `83a1bc0`: the stack row names what the estate is waiting for, and a keep row sells the count minus that need. `CityRoundTwoTest`. |
| R2-U4 | Untouched screens | 2 | The estate screen says what he is short of | Needs and holdings were two rows apart, so he paired two lists by ear and did the subtraction. | built | Built in round three, `7568e4f`: the estate names the shortfall in goods and in gold before he tries to build, and the gold route carries his purse. `EstateCityRoundThreeTest`. |
| R2-U5 | Untouched screens | 2 | Buying a site takes two taps | The largest purchase in the game, 30,000,000 gold, bought on one double tap with no confirmation and no you-have. | built | Built in round four, `532e6ef`: a site he can afford takes two taps and says what the purchase leaves him; one he cannot afford answers on the first tap with the shortfall. `RoundFourScreensTest`. |
| R2-U6 | Untouched screens | 2 | Each city stack says what it is worth, and the storage row says what is free | The stack total and the free room were a multiplication and a subtraction away, on the screen he uses most. | built | The stack total was already on the row from `83a1bc0`; the room left was added in round four, `532e6ef`. |
| R2-U7 | Untouched screens | 2 | The boosts screen says how to unlock the sixteen locked boosts | A locked row said only that it was locked, while the codex already knew the reason. | built | Built in round three, `1252dad`: every boost row says what it does and what it costs, and a locked row says the requirement before the slot is bought. `BoostUnlockRowsTest`. |
| R2-U8 | Untouched screens | 2 | The princess screen says what her favour is worth | Favour was spoken only as a percentage, with no gold figure and no time left today. | built | Built in round three, `1252dad` and `2071d30`: her favour is given in gold, on the best good he holds and the best he could make, plus the countdown. `PrincessFavourWorthTest`. |
| R2-U9 | Untouched screens | 2 | The city says why a price is what it is | The unit price folded base, quest percentage, favour and boosts together, so he could not tell which one moved it. | built | Built in round three, `7568e4f`: the best sale row attributes the price to quests, princess favour and boosts separately, and leaves out whatever is zero. |
| R2-U10 | Untouched screens | 2 | The picker marks the current product and whether a choice can run | Nothing marked the slot's product and nothing said a choice would stall on missing ingredients. | built | Built in round three, `1252dad`: the picker marks the product the slot already holds and says whether the choice can run. `PickerChoiceTest`. |

### New-player onboarding

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R2-O1 | New-player onboarding | 2 | The heading names the next action, once | A fresh save met a heading of numbers and silence, and nothing said to buy the Lumberyard. | built | Built in round two, `491959b`: `Onboarding` puts one sentence in the map heading from a six-step ladder that advances on real events, kept on the phone. `OnboardingTest`. |
| R2-O2 | New-player onboarding | 2 | Ask for notifications after the first sale | A system permission dialog was the first thing met, before any game content. | queued | later round. |
| R2-O3 | New-player onboarding | 2 | The first ten minutes run themselves | The first slot is automated free for ten minutes, on the house, so the first session is the idle loop and not a tap treadmill. | queued | later round. A balance gift of 10 gold once, derived rather than saved. |
| R2-O4 | New-player onboarding | 2 | The first finishes say where the goods went | Finished producing Logs, and an idle slot, with no location, worth or next action. | queued | later round. |
| R2-O5 | New-player onboarding | 2 | The first claim says the new price in gold | Ten percent higher sale prices at Lumberyard cannot be converted into money by a player who cannot see the prices. | queued | later round. |
| R2-O6 | New-player onboarding | 2 | The first sell rung is 10, not 100 | The first claim sits six to ten minutes away, and the rung he set is sell 100. | queued | later round. Needs his yes: it contradicts the ladder he specified. |
| R2-O7 | New-player onboarding | 2 | Storage full teaches the brake when it bites | The full-store line gave no worth and no price for room, at the one moment it matters. | queued | later round. |
| R2-O8 | New-player onboarding | 2 | Hold the first chest until the loop is learned | A chest worth up to ten times the first hour can arrive before the first sale. | queued | later round. |
| R2-O9 | New-player onboarding | 2 | A re-readable where-you-are | The nudge is spoken once and then lives in a row TalkBack cannot focus, and the next message overwrites it. | built | Built in round nine, 0.9.30: 3568bf9 (the where-you-are hint is the second row of that screen). later round. Covers the half of `R1-A10` that was not built. |
| R2-O10 | New-player onboarding | 2 | Say what he can afford | The site rows gave a price while his own gold sat only in the heading. | queued | later round. |

### Audio and sound

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R2-A1 | Audio | 2 | A fixed gain table for all 24 effects | The one-shot spread was 18.6 dB, so the cue that a cycle ended was 7.4 dB quieter than a button tap, and two files peaked at 0.0 dBFS. | built | Built in round two, `f039f26`: `Levels.kt` holds a gain per file, attenuation only, aimed at a peak of minus 3 dBFS. `SoundLevelsTest`. |
| R2-A2 | Audio | 2 | The finish cue and the chest loop become audible | No gain can raise the finish cue without clipping it, and the chest loop sat 9 dB under the music. | built | Built in round two, `f039f26`: the finish cue is two layers and the three loops were levelled once, noted in the README. |
| R2-A3 | Audio | 2 | The music has three levels instead of one | The music bed sits above the finish cue and above both loops. | queued | later round. Depends on how his phone ducks for TalkBack. |
| R2-A4 | Audio | 2 | The loops fade instead of snapping | A loop that starts and stops at full gain is a click on every site change, in the middle of speech. | queued | later round. |
| R2-A5 | Audio | 2 | Storage full gets a sound, and it comes back | A full store silently stops every slot and is one spoken line, up to 20 seconds late. | built | Built in round three, `1252dad`: a full store plays the bounds cue, a second tap behind it, four bounded repeats, and nothing in the first seconds after opening. `FullStoreTest`. |
| R2-A6 | Audio | 2 | The last minute of an automation ticks down | Restarting is free but only from inside the app, and until he notices, every slot at that site is idle. | queued | later round. One slot only, never per site. |
| R2-A7 | Audio | 2 | One earcon for each thing the notices bundle | Quest ready, boost ended and chest appeared all wait for one bundled spoken line. | queued | later round. |
| R2-A8 | Audio | 2 | Two more streams, and the loops cannot be stolen | A burst of taps can kill a loop, because everything plays at the same priority. | queued | later round. Ships with `R2-A1` or not at all. |
| R2-A9 | Audio | 2 | A sound test screen in Options | A blind player has no way to learn what a chime means except by accident. | queued | later round. |
| R2-A10 | Audio | 2 | Audio focus, and what happens when the headphones come out | Another app's music plays over ours, and pulling the jack moves a looping production sound to the speaker in public. | built | Built in round eight, 0.9.29: 9f498b7 (duck on a transient loss, pause and hand over on a permanent one, quiet when the jack lets go). round eight, brief `A10`: carried into a lens round for the first time since round two, because the watcher work made the phone itself part of what the game does. |


## What round two built

The round two brief was cut from `5d37b9c` and called its items ten and listed eleven ids; the eleven are what the four coders were given, and all eleven are in the tree at `4f612f2`.

| Brief id | Ledger id | Idea | Commit |
|---|---|---|---|
| E1 | R2-E1 | The sell ladders ask for what the factory can make | `dd6e1a3` |
| E3 | R2-E3 | Slots past 36 at 1.5 times the last price | `dd6e1a3` |
| S1 | R2-S1 | Sell everything at row 3 of the City | `83a1bc0` |
| S2 | R2-S2 | Claim every finished quest in one row | `491959b` |
| S3 | R2-S3 | Restart every automation in one row | `491959b` |
| U1 | R2-U1 | Sell part of a stack without typing | `83a1bc0` |
| U2 | R2-U2 | The Sell row quotes what it will pay | `83a1bc0` |
| U3 | R2-U3 | The city warns before he sells what the estate wants | `83a1bc0` |
| O1 | R2-O1 | The heading names the next action, once | `491959b` |
| A1 | R2-A1 | A fixed gain table for all 24 effects | `f039f26` |
| A2 | R2-A2 | The finish cue and the chest loop become audible | `f039f26` |

The 38 rows round two left queued are still queued except the ones the next two rounds took, which are marked `built` in the table above with the round that took them.

Six round one rows keep their own id and their own status because a round two row carried the work instead, and five of those round two rows are now built: R1-E5 by `R2-E3`, R1-E9 and R1-R10 by `R2-E6`, R1-R4's statement of the streak by `R2-U8`, R1-R7 by `R2-S3`, and R1-R9 by `R2-O1`. R1-A4, R1-A8, R1-T5, R1-T6 and R1-T10 are still waiting on `R2-S5`, `R2-S9` and `R2-S10`, none of which is built.

## Round three and round four - no new lens

Neither round ran a brainstorm. Round three was cut from the untouched-screens and audio rows round two left queued and shipped as 0.9.24; round four was cut from the long-term economy and untouched screens rows and shipped as 0.9.25. Both are recorded here so a later round does not propose their work again.

### Round three, 0.9.24, built at `924e2f3`

| Ledger id | Idea | Commit |
|---|---|---|
| R2-U4 | The estate screen says what he is short of | `7568e4f` |
| R2-U9 | The city says why a price is what it is | `7568e4f` |
| R2-U7 | The boosts screen says how to unlock the sixteen locked boosts | `1252dad` |
| R2-U8 | The princess screen says what her favour is worth | `1252dad`, corrected in `2071d30` |
| R2-U10 | The picker marks the current product and whether a choice can run | `1252dad` |
| R2-A5 | Storage full gets a sound, and it comes back | `1252dad` |

### Round four, 0.9.25, built at `4e1f6d7`

| Ledger id | Idea | Commit |
|---|---|---|
| R2-E6 | The three daily loops stop being pocket change | `15e29c6` |
| R2-E4 | The estate runs to 40 levels | `15e29c6` |
| R2-U5 | Buying a site takes two taps | `532e6ef` |
| R2-U6 | Each city stack says what it is worth, and the storage row says what is free | `532e6ef` |
| R2-S8 | Announcement queue discipline | `532e6ef` |
| R4-F1 | A free slot can be placed at the site he is looking at | `8cd1a65` |

`R4-F1` is the one row this ledger did not already hold. Round four's engine item gave one free slot per estate level from 21, and no screen let him place one, so the reward could be announced and never spent. The screens coder added a row to each site's own screen rather than a site picker, and it is recorded here so no later round proposes it as new.

### A defect fixed in 0.9.26, not an idea

| Ledger id | What was wrong | Fix |
|---|---|---|
| R5-X1 | Three list separators ended in a space, and Android's resource compiler trims a trailing space from a string resource, so the space was already gone in every shipped build: 0.9.25's compiled `list_separator` is a bare comma in both languages. English lists ran together ("100 in the store, worth 100,1 still automated"), and in Indonesian it was worse because a comma is the decimal mark, so a clause ending on a number read as a different number ("bernilai 100,1 masih otomatis"). The other two were `chain_separator` and `chain_item_separator` in `strings_screens.xml`, which is why every codex recipe chain read "Flour, thenDough, thenBread". | Fixed in 0.9.26 (`d8fd0c7` for `list_separator`, and the two chain separators in the release commit `b1e1b09`). All four now write the space as `\u0020`, which survives compilation; the shipped artifact reads ", ", ", then ", ", lalu " and "; ". Any future string that starts or ends in whitespace has the same trap and needs the same escape, and the check is a dump of the compiled resources rather than the XML. |

## Round five - 23 Dec 2026

Five lenses, 35 ideas, reported against `badfc0b` (0.9.25) and shipped in 0.9.26 at `b1e1b09`. None of these five lenses is one of the ten spent in rounds one and two, and no row here repeats a row above. Seven of the rows were built this round, one defect that had no row was fixed beside them (`R5-X1`), and three rows are carried into round six.

The five were chosen for what the game still does not have: it never lets him take anything back, it never compares two options at the moment he has to choose, its one surface outside the app is a notification he cannot act on, it never says when something will happen, and it never marks what he has done.

### Reversibility

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R5-V1 | Reversibility | 5 | Undo the last sale | A stack row sells the whole stack on one tap with no buy-back, so one mis-tap on the city screen costs an hour of production and there is nothing to press afterwards. | built | Built in 0.9.26 (`616d4e0`, `bb35c11`, `11fae7d`, merged in `c0b6a0e`). The engine keeps the last sale in memory and the city offers one row under the selling rows that puts the goods back and takes back exactly the gold that was paid. Any other action clears it, so a sale that opened a ladder step cannot be undone after the step paid. Deliberately not in the save. |
| R5-V2 | Reversibility | 5 | One guard for every purchase over a tenth of his purse | Only a site and an ascension take two taps. A storage extension, a boost and the estate's gold route all spend on one tap, and the extension climbs 1.5 times a step, so the purchase that costs most later is the one with no guard at all. | built | Built in 0.9.26 (`30f6bf5`, `d8fd0c7`, merged in `c0b6a0e`). One rule, price at least a tenth of his gold and at least 1,000 gold takes two taps, and it now covers the site, the storage extension, the estate gold route, the boosts and a slot purchase. A purchase he cannot afford is never armed, so the existing refusal is still the first answer, and leaving the screen disarms it. The floor keeps the first 300 gold extension at one tap. |
| R5-V3 | Reversibility | 5 | Undo a mistaken estate build | A level eats the goods it asks for and cannot be taken back, and from level 21 its free slot goes with it. | queued | later round: it has to put back a level, a free slot and the goods together, which is more than the contained change `V1` is. |
| R5-V4 | Reversibility | 5 | A five-line record of what he just did | A mis-heard line is gone once the message row is overwritten, and nothing says what he did a minute ago or what it cost. | queued | later round. Close to R1-A2, which is a buffer of what the game said; this is what he did, which is what he needs after a double tap. |
| R5-V5 | Reversibility | 5 | Undo a reroll | A reroll spends gold and changes the product the quest asks for, and neither can be put back. | rejected | A refund plus a restore is a free re-draw of a quest he pays to reroll, and the reroll price is his (crafting-kingdom-remove-gems). The claim-reroll-leave trick he kept on purpose is a different one and does not need this. |
| R5-V6 | Reversibility | 5 | Undo a product change on a slot | Picking the wrong product for a slot loses the product it was set to. | rejected | R2-U10 now marks the product the slot already holds, so a wrong pick is one tap from being put right. |
| R5-V7 | Reversibility | 5 | Undo a site purchase | The largest purchase in the game could be taken back. | rejected | R2-U5 built the two taps and the what-you-will-have-left line, which is the same protection earlier. |
| R5-V8 | Reversibility | 5 | Undo the last storage extension | An extension could be given back. | rejected | An extension is never a loss, only gold he chose to spend, and `V2` already guards the tap. |

### Decision support

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R5-D1 | Decision support | 5 | The picker compares the candidate with what the slot makes now | The picker says what a product needs and whether the slot can run it, never whether it pays better than the product already in that slot, which is the only question he is being asked. | built | Built in 0.9.26 (`bd57a41` the rate model, `b455845` its words, `6f9abd5` the row, merged in `f9eacc6`). Each pick row now says more, less or the same as the product the slot holds, with the rate in gold a minute. |
| R5-D2 | Decision support | 5 | The map says what a site costs in hours of his own income | The Jeweler is 30,000,000 gold and the game attaches no scale to it, so he cannot tell a big purchase from an impossible one. | built | Built in 0.9.26 (`bd57a41`, `6f9abd5`, merged in `f9eacc6`). The site row adds about N hours of what the factory earns, and says nothing when the factory earns nothing. |
| R5-D3 | Decision support | 5 | The boosts screen says which of the twenty would change nothing today | Every boost says what it does and what it costs, and none says that a production boost for a good he does not make, or a site boost for a site he does not own, would do nothing at all. | built | Built in 0.9.26 (`6f9abd5`, merged in `f9eacc6`). The boost row says "Would change nothing today" from the boost's own affected product or site against what he owns, and says nothing when the boost would do something. No new numbers. |
| R5-D4 | Decision support | 5 | The city says which good to sell first when the store is nearly full | Selling one stack frees room for the next cycle, and the order is a multiplication he does in his head. | built | Built in round nine, 0.9.30: 6f0ed8f (the city names the good to sell first when the store is past eighty per cent). later round: it is a decision he only has when the store is tight, and sell everything answers it in one tap the rest of the time. |
| R5-D5 | Decision support | 5 | The castle names the one quest closest to done | The board becomes a target instead of a browse. | rejected | Duplicate: R1-R5 (queued) is the same idea and owns it. |
| R5-D6 | Decision support | 5 | A side-by-side compare of two goods in the codex | Two goods put against each other on one row. | rejected | The codex is a reference he reads, not a place he decides anything; the picker is where the choice is made. |
| R5-D7 | Decision support | 5 | The estate names the good that will take longest | A level asking for six goods has one that holds it up, and nothing says which. | queued | later round: the same rate model as `P3`, so it should ship with it or not at all. |
| R5-D8 | Decision support | 5 | The automation row says what the purchase buys against what the slot earns | The row could price automation against the ten minutes it buys. | rejected | Automation is bought once and restarts free forever, so a payback framing would read as a bad deal and steer him away from the best purchase in the game. |

### The game outside the app

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R5-N1 | The game outside the app | 5 | The alert can do the thing it is about | The alert says the store is full, and then he has to open the app, go to the city and find the row, while the notification already in his hand offers him nothing. | built | Built in 0.9.27 at `f9e2493`, on `61ae024` merged in `2e86de4`. The brief was: an action on the alert that opens the app and does it on the way in (sell everything, or restart every automation), so there is still one writer of the save. |
| R5-N2 | The game outside the app | 5 | The permanent notification says where he stands | The one line always in the shade is a fixed sentence, so the surface he meets most says nothing about the game. | built | Built in 0.9.27 at `f9e2493`, on `61ae024` merged in `2e86de4`. The brief was: the service already reads the save every minute, so the persistent line carries the store, the automations running and the next finish. |
| R5-N3 | The game outside the app | 5 | An alert that repeats while the problem lasts, then stops | One notification per change, so a missed alert is the only one he gets. | queued | later round: `FullStore` repeats inside the app and the notification does not repeat at all. |
| R5-N4 | The game outside the app | 5 | Quiet hours for notifications | He plays at night and the service alerts whenever the store fills. | queued | later round: a window in Options that the service honours. |
| R5-N5 | The game outside the app | 5 | A morning line in the notification, before he opens anything | What happened overnight, said without opening the game. | queued | later round: the away report only exists once the app is open. |
| R5-N6 | The game outside the app | 5 | The alert says what the store is worth | The alert carries the gold value of what is stuck in the store. | rejected | `N2` says it in the line that is always there, which is the better place for it. |
| R5-N7 | The game outside the app | 5 | Watch the save file instead of polling every minute | The service re-reads and re-parses the save every 60 seconds. | rejected | Duplicate: R1-T9 (queued) is the same change. |

### Tempo

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R5-P1 | Tempo | 5 | The store row says when it will be full | A full store stops every slot in the game at once and nothing says it is coming; he finds out when production stops. | built | Built in 0.9.26 (`309df07`, merged in `f9eacc6`). The city's store row adds full in about N, from the units the producing slots are turning out, and drops the clause when nothing is producing. |
| R5-P2 | Tempo | 5 | The away report ends with the two times that matter | The report says what happened while he was away and never when to come back, which is the only decision he has at that moment. | built | Built in 0.9.26 (`309df07`, merged in `f9eacc6`). The report closes with the store filling and the first automation ending, whichever exist, and the sentence ends where it always did when neither does. |
| R5-P3 | Tempo | 5 | The estate says how long the level's goods are away | A level's goods can be an hour or a day of production and nothing says which. | queued | later round: it needs the same rate model, and the estate screen already carries six goods at the deep levels. |
| R5-P4 | Tempo | 5 | Every quest row says how long the step is away | Each step could carry its own estimate. | rejected | 65 rows of estimates is noise, and R1-R5 (queued) already picks the one that matters. |
| R5-P5 | Tempo | 5 | The chest row says when the next chest is due | The chest row could name the next one. | rejected | The window is random by design, 3 to 8 minutes in `Tuning`, so any number would be a guess dressed as a fact. |
| R5-P6 | Tempo | 5 | The site row says when its next finish is | The map row for a site says what is about to finish there. | rejected | Duplicate: R2-S4 (queued) is that row. |
| R5-P7 | Tempo | 5 | The automation row says how long until it stops | The row says how long the automation has left. | rejected | Already built: the slot line carries the minutes left. |

### Records and recognition

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R5-G1 | Records and recognition | 5 | Records on the statistics screen, and one line when he beats one | The statistics screen reports totals and no bests, so nothing marks the hour he did better than any hour before, and nothing tells him when a change he made helped. | built | Built in 0.9.27 at `f9e2493`, on `08ebd81` and `ef256f9`, merged at `29d60d0`. The brief was: three records, best hour, biggest single sale and most goods held, kept in the save with a migration, shown on the statistics screen and said once when one is beaten. The panel should hold it to the bar: a record that changes nothing he knows is decoration. |
| R5-G2 | Records and recognition | 5 | Firsts: one line the first time each big thing happens | The first chest, the first estate level, the first ascension pass unremarked. | queued | later round: R2-O1's six-step ladder should own the first session, and firsts belong after it is finished. |
| R5-G3 | Records and recognition | 5 | This round against the last | The statistics screen compares this round with the one before it. | rejected | It needs a per-round history the save does not keep, and comparing two runs of different lengths says little. |
| R5-G4 | Records and recognition | 5 | A milestone ladder with no reward | Milestones named as they pass. | rejected | It only adds a number. |
| R5-G5 | Records and recognition | 5 | How long he has played this round, on the away report | The report says how long this round has been going. | rejected | The statistics screen already says it. |

## What round five built

Ten rows were briefed and seven shipped in 0.9.26. Four of them rested on one piece of work, a rate
model that says what a product, a slot or the whole factory earns a minute: it landed first in
`Rates.kt` with `RateWords.kt` beside it, and `D1`, `D2`, `P1` and `P2` each became a clause on a row
that already existed. `N1`, `N2` and `G1` were not built and are carried into round six, still
queued.

| Brief id | Ledger id | Idea | Where it lands | Work | How a tester proves it without sight |
|---|---|---|---|---|---|
| V1 | R5-V1 | Undo the last sale | `Game.kt` (a last-sale record and a restore on `GameState`, written by `Engine.sell` and `Engine.sellAll`), `CityScreen.kt` (one row under the sell rows), `MainActivity.kt` (`act` clears the record for every action except the undo), both `strings.xml` | engine and screen | Sell a stack, hear "Undo the sale of N X for Y gold" as the next row, press it, hear the goods back and the gold down by Y; the row is gone after any other money action. JVM test on the record and the restore; a screen test on the row's presence. |
| V2 | R5-V2 | One guard for every purchase over a tenth of his purse | `MainActivity.kt` (a general guard beside `SiteGuard`, used by the storage row, the boost rows and the estate gold row), both `strings.xml` | screen | With 20,000 gold, one tap on the storage extension says what it costs and what he will have left and does not spend; the second tap spends. With 1,200 gold the same row spends on one tap, because the floor is 1,000. |
| D1 | R5-D1 | The picker compares the candidate with what the slot makes now | a new rate file, `MainActivity.kt` (`pickerRows`), both `strings.xml` | engine and screen | Stand in a slot making Cart, open the picker, hear on the Barrel row "more than your Cart, about N gold a minute"; pick a good that pays less and hear "less than your Cart". |
| D2 | R5-D2 | The map says what a site costs in hours of his own income | rate file, `MainActivity.kt` (`mapRows`), both `strings.xml` | engine and screen | With sites producing, the Jeweler row says about N hours of what the factory earns; with every slot idle the row says only the price. |
| D3 | R5-D3 | The boosts screen says which of the twenty would change nothing today | `MainActivity.kt` (`boostRows`), `Game.kt` if the check belongs beside `boostUnlocked`, both `strings.xml` | engine and screen | On a save with the Lumberyard only, a Furnace boost row says it would change nothing today; the Lumberyard's own rows do not. |
| P1 | R5-P1 | The store row says when it will be full | rate file, `CityScreen.kt` (the store row), both `strings.xml` | engine and screen | With three slots producing, the store row says "full in about N minutes"; stop every slot and the clause disappears. |
| P2 | R5-P2 | The away report ends with the two times that matter | `AwayReport.kt`, both `strings.xml` | engine | Set the save's last-open back an hour with automation running and a part-full store, open the app, hear the report end with the two times; with no automation and an empty store the clause is absent. |
| N1 | R5-N1 | The alert can do the thing it is about | `WatchService.kt` (an action on the alert and a `PendingIntent` carrying what to do), `MainActivity.kt` (perform it on the way in and say it), `AndroidManifest.xml` if the intent needs a flag, both `strings.xml` | service and screen | With TalkBack on, let the store fill in the background, hear the alert, long-press it, hear "Sell everything", activate it, land in the app with the store sold and the sale said. |
| N2 | R5-N2 | The permanent notification says where he stands | `WatchService.kt` (`persistent()` reads what `checkOnce` already parses), both `strings.xml` | service | Read the shade with TalkBack: the permanent line says the store, the automations running and the next finish, and it changes when the store does. |
| G1 | R5-G1 | Records on the statistics screen, and one line when he beats one | `Game.kt` (`GameState` fields, `tick`, `SAVE_VERSION` 5 with a migration), `StatisticsScreen.kt`, `Notices.kt` or the action that sets it, both `strings.xml` | engine, screen and save | Play an hour that beats the last one and hear the line once; open Statistics and hear all three records; open a 0.9.25 save and see the records start at zero without the save being refused. |

Carried into round six, still queued: R5-N1, R5-N2, R5-G1.

The rest of round five is queued for a round after that:

- Reversibility: R5-V3, R5-V4
- Decision support: R5-D4, R5-D7
- The game outside the app: R5-N3, R5-N4, R5-N5
- Tempo: R5-P3
- Records and recognition: R5-G2

## Round six - 23 Dec 2026

Five lenses, 27 ideas, reported against `8a6cd2f` (0.9.26). None of these five is one of the fifteen spent, and no row here repeats a row above.

The five were chosen for five things the game still cannot do. It cannot be asked for a name: the codex browses one site's goods at a time and nothing takes a good he has just heard and answers where it is made. It makes him repeat a decision he has already made, every ten minutes and every time the store fills. It does not say when it has stopped: a slot says why it is idle, and the map says nothing about a factory that has stood still for an hour. It trusts the phone's clock, which every timer in the game is measured against, and never checks it. And its only copy of the round is the one file on disk.

### Finding

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R6-F1 | Finding | 6 | The codex finds a good by name | The codex browses the goods of one site at a time, so a good he cannot place is found only by opening eight sites in turn: the estate asks for 800 Ladder, a quest asks for Barrel, a boost names a product he has never made, and the game cannot be asked "where is that made". | built | Built in 0.9.27 at `f9e2493`, on `08ebd81` and `ef256f9`, merged at `29d60d0`. The brief was: a search row at the top of the codex, a typed name matched against every good's English and translated name, each result saying its site, its price and what it earns a minute, and picking one opening that good's own line. The matcher goes in a new `Find.kt` so the map row (`F2`) can use the same one. |
| R6-F2 | Finding | 6 | The map finds a site, a good or a screen by name | The map is the screen he starts from and it can only be walked, never asked: "where do I make Ladder" is four screens away and only if he remembers the Workshop. | queued | later round: it is `F1`'s matcher with a second entry point and navigation from a result, and `F1` alone answers the common question (which site, and what it is worth) without adding a screen. |
| R6-F3 | Finding | 6 | The last three screens he was on | He loses his place when a chest moves the map under him or a message pulls him elsewhere, and going back is a swipe per screen. | rejected | The navigation stack already remembers where he came from and every screen carries a way back; a third list of places would be a fourth way to move. |
| R6-F4 | Finding | 6 | Group headings on the city and the castle | The city is a couple of dozen rows and the castle over a hundred, each one flat list to a screen reader, and TalkBack can jump between headings but there is only one heading on each screen. | rejected | Duplicate: `R1-A9` (queued) owns headings for groups and is the cheapest way to fix finding on a long screen. Pull it forward rather than write it twice. |
| R6-F5 | Finding | 6 | A filter that hides what he cannot make yet | The codex could show only the goods whose recipe he owns. | rejected | A list that hides rows moves under his hands, and the codex is where he reads what exists; a search narrows the list without hiding what he has learned. |

### House rules

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R6-H1 | House rules | 6 | Keep the store clear | A full store stops every slot in the game at once, and the only fix is a trip to the city and a tap he repeats every session; the alert that tells him is the game asking him to come and do the same thing again. | built | Built in 0.9.27 at `f9e2493`, on `08ebd81` and `ef256f9`, merged at `29d60d0`. The brief was: a row on the city screen beside sell everything that keeps the store under nine tenths by selling what is in it, never what the estate is waiting for, and says one line with the gold when it does. It acts only while the app is open and never in the catch-up tick, so it cannot sell what he has not been told about yet, and it leaves no undo behind, because a sale he did not watch is not one to take back; the store-full alert stops arriving, because the store never fills. |
| R6-H2 | House rules | 6 | Restart automation by itself | Automation restarts are free forever, so every stopped slot is a slot he has paid for standing idle until he notices; the restart rows are a chore every ten minutes early on, not a decision. | built | Built in 0.9.27 at `f9e2493`, on `08ebd81` and `ef256f9`, merged at `29d60d0`. The brief was: a row on the site screen that restarts every automation the moment its minutes run out, only while the app is open, so the ten minutes he bought are never extended by time the app was shut. Silent, because it is the automation continuing rather than news. It also makes `R2-A6`'s countdown unnecessary while the app is open. |
| R6-H3 | House rules | 6 | Claim finished quests automatically | A finished quest pays nothing until it is claimed, and claiming is one tap he repeats. | rejected | It would fire the moment a quest completes and end the claim, reroll, leave the castle, come back trick he kept on purpose (crafting-kingdom-remove-gems); the castle's claim-everything row (`R2-S2`) already makes the claim one tap when he wants it. |
| R6-H4 | House rules | 6 | Place a free slot automatically | The estate's free slots could be placed for him. | rejected | There are twenty in a whole round and where a slot goes is one of the few real choices left; a rule that placed them would pick his best site for him. |
| R6-H5 | House rules | 6 | Reactivate a boost when it ends | A boost could restart itself for the same gold. | rejected | That spends gold without him, and every purchase in this game is his to make; the boosts screen already says what each one costs and whether it would do anything today. |
| R6-H6 | House rules | 6 | A threshold per good | Sell this good when the store holds more than N of it. | rejected | A rule per good is a settings screen with fifty-two rows and a number to type in each; the store is what fills, so one rule for the store covers it. |

### Blockages

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R6-B1 | Blockages | 6 | The map says when nothing in the factory is producing, and why | Each slot says why it is idle, but only inside its own site: from the map, a factory that stopped an hour ago looks exactly like one that is working, and the reason is behind a screen he has to guess at. | built | Built in 0.9.27 at `f9e2493`, on `08ebd81` and `ef256f9`, merged at `29d60d0`. The brief was: one row under the map heading, shown only when no slot anywhere is producing, naming why the factory is stopped (the store is full, N slots are short of ingredients, N slots have no good chosen, automation has run out) and the one thing that starts it again. |
| R6-B2 | Blockages | 6 | A stalled slot names the ingredient it is short of | "Not enough for the ingredients" is the whole sentence, on the most common stall in a crafting game: a slot set to a good whose ingredient he stopped making, with no way to hear which one or how many short. | built | Built in 0.9.27 at `f9e2493`, on `08ebd81` and `ef256f9`, merged at `29d60d0`. The brief was: the idle line names the first ingredient it cannot cover, how many it needs and how many he holds, from the recipe the slot is set to, so "make more Oak Logs" is the answer he can act on. One ingredient, not a list: the second one is only in the way after the first. |
| R6-B3 | Blockages | 6 | The way out of a stall, as a row on the map | The map could offer the sale that makes room. | rejected | The city's sell everything is one screen and one row from the map, and a second copy of a selling action on the map is a place to sell by accident. `B1` names the way out; the tap stays where selling lives. |
| R6-B4 | Blockages | 6 | Why income dropped since last hour | The statistics screen could compare income with an hour ago. | rejected | It needs an income history the save does not keep, and `G1`'s best hour is the cheaper answer to the same curiosity. |
| R6-B5 | Blockages | 6 | A site row that says how many of its slots are stopped | The map row for a site says how many slots it has and how many produce, never how many are stopped or why. | rejected | Duplicate: `R2-S4` (queued) is the same row, and `B1` answers it for the whole factory rather than site by site. |

### The clock

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R6-L1 | The clock | 6 | A clock that moved is caught, and the timers put right | Every timer in the game is a timestamp compared with the phone's clock, so a phone whose date is corrected or moved backwards leaves slots producing against a finish time in the future: nothing finishes, the store never fills, and the game is frozen and says nothing about it. The away report, the store-full estimate and every countdown inherit the same wrong clock. | built | Built in 0.9.27 at `f9e2493`, on `08ebd81` and `ef256f9`, merged at `29d60d0`. The brief was: at open, the clock is compared with the save's last open time; if it has gone backwards, every running timer is re-anchored before the catch-up tick, keeping what it had left rather than restarting it or extending it, the princess's day is clamped so today's gift is not lost, and one line says the phone's clock moved and what was put right. A clock that is right says nothing. |
| R6-L2 | The clock | 6 | The princess row gives the reset in his own clock | The gift resets at midnight UTC, which is eight in the morning where he lives; the countdown answers "how long" and nothing answers "eight in the morning", which is what he plans around. | built | Built in round nine, 0.9.30: fcbbf91 (the hour in his own clock on both princess rows and in her refusal). later round: one clause on the row she already has, from the same next-gift time and the phone's own zone, in both languages. |
| R6-L3 | The clock | 6 | The gift resets at his local midnight instead of UTC | His day would be his own. | rejected | He chose a UTC day for the gift so it fits everyone (crafting-kingdom-access), and moving it to his own midnight would change a rule he chose; `L2` says the same thing without touching the rule. |
| R6-L4 | The clock | 6 | Check the phone's clock against a time server | The game could ask the internet what time it is. | rejected | A network dependency in a game that has none, for a fault `L1` repairs offline. |
| R6-L5 | The clock | 6 | Every countdown says the wall-clock time as well | "Full in about 40 minutes" could also say when that is. | rejected | A countdown he can act on beats a clock time he has to subtract, and eight rows of clock times is a longer thing to listen to. `L2` is the one place a clock time is worth saying, because it is a daily event he plans around. |

### Keeping the save

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R6-K1 | Keeping the save | 6 | A copy of each day, and a screen to go back to one | One save, one rolling backup and one copy per app version: a round lost to a bad load, a crash mid-write or a phone that dies has no way back, and he cannot open a JSON file to look for one himself. | built | Built in round eight, 0.9.29: ebbbb1a (a copy on the first open of each day, seven kept, and a Restore screen under Options). Round eight, brief `K1`, and it goes first, as round seven said it would. Deferred to round seven by the assistant's call on 23 Dec 2026, not by the brainstormer's judgement and not by James, who has not seen this row. The grounds were that it is the only row in the round that adds files and the round can ship without it; it goes to round seven for the panel to weigh against that round's rows. Round seven weighed it and deferred it again, to round eight, by the assistant's call and not James's: the per-version copy, the rolling copy and the temp-and-rename already cover the load, the migration and the crash mid-write, so what is left is going back a day, which nothing exercises until the day it is needed. The brief stands as written: round six, brief `K1`: on the first open of each day the save is copied to a dated file, the last seven are kept, and a Restore screen under Options lists them newest first with the round, the gold and the estate level each one held, and restores the one he picks after two taps. Files only, no new dependency. |
| R6-K2 | Keeping the save | 6 | The round before an ascension is kept, and one row goes back to it | Ascending is the one action that throws a round away on purpose, and the two taps make it deliberate but not reversible. | queued | later round: it is `K1`'s file layer with a named snapshot taken at the ascend, and the restore row is the same one. |
| R6-K3 | Keeping the save | 6 | The restore screen says how healthy the save is | When it was last written, how big it is, which shape, and whether the last load had to fall back to the copy. | queued | later round: the rows `K1` builds already say the date and what each copy held, and a size in bytes is a number he cannot act on until there is a second one to compare it with. |
| R6-K4 | Keeping the save | 6 | A write that fails says so, and keeps a copy | A save that did not happen would look like one that did. | rejected | Built: `R1-T1` says it once per streak and the round stays marked, so the next quiet moment writes again. |
| R6-K5 | Keeping the save | 6 | Two save slots he can switch between | He could keep two rounds going. | rejected | More than a contained change, and a second round is a thing to manage rather than play; one round and seven daily copies is what a game he plays for months needs. |
| R6-K6 | Keeping the save | 6 | Import from the file the game wrote, not the clipboard | Loading a save means pasting JSON into the clipboard, which a blind player cannot do from a file manager. | rejected | `K1`'s restore screen is the local answer and needs no file picker; the clipboard route stays for moving a round to another phone with help. |

## What round six built

Nine rows to build now, three of them carried from round five and still worth building. All nine ask him for less: a tap, a swipe, a guess at why it stopped, or a clock he has to trust. The tenth row of the brainstorm, `K1`, the daily copy and the Restore screen, is deferred to round seven by the assistant's call on 23 Dec 2026 rather than by the panel's or James's, because it is the only row that adds files and the round can ship without it. Its brief is kept below as written for when it runs.

`G1`, `H1` and `H2` all add a field to the save, so they share one bump to `SAVE_VERSION` 5 with one `migrateFrom4` step rather than two migrations in one round. A 0.9.26 save opens with the records at zero and both rules off.

| Brief id | Ledger id | Idea | Where it lands | Work | How a tester proves it without sight |
|---|---|---|---|---|---|
| N1 | R5-N1 | The alert can do the thing it is about | `WatchService.kt` (the alert carries a `PendingIntent` saying what to do), `MainActivity.kt` (do it on the way in, before the away report, and say it), `AndroidManifest.xml` (`launchMode="singleTop"`, so the action lands in the app already running), both `strings.xml` | service and screen | With the app closed, let the store fill, hear the alert, swipe to its action, hear "Sell everything except what the estate is waiting for", activate it, and land in the app with the sale said and the store clear. The undo row is absent afterwards, because a sale he did not watch is not one to take back. |
| H1 | R6-H1 | Keep the store clear | `Game.kt` (the field and the rule), `Selling.kt` (the sale, reusing `sellAllButEstate`), `CityScreen.kt` (the row beside sell everything), both `strings.xml` | engine and screen | Turn the rule on with the store at nine tenths and one slot producing: the next tick sells, says the gold, and the store is clear. With the estate waiting for 50 Ladder, the 50 stay. With the rule off nothing sells. |
| B2 | R6-B2 | A stalled slot names the ingredient it is short of | `SlotStatus.kt` (the missing ingredient, what it needs and what he holds), `MainActivity.kt` (`locationRows` says it), both `strings.xml` | engine and screen | A slot set to Barrel with one Oak Log and a recipe wanting two hears "needs 2 Oak Logs, you have 1" instead of "not enough for the ingredients". A slot short of two things names the first. |
| H2 | R6-H2 | Restart automation by itself | `Game.kt` (the field, and the rule in `tick`'s expired-automation branch), `MainActivity.kt` (the toggle row on the site screen), both `strings.xml` | engine and screen | With the rule on, let an automation's ten minutes run out with the app open: the slot restarts at the moment it lapsed and nothing is said. With the rule off the slot is idle until the restart row. Close the app for an hour with the rule on: the catch-up pass does not restart it, so no production is granted for time the app was shut. |
| N2 | R5-N2 | The permanent notification says where he stands | `WatchService.kt` (`checkOnce` already parses the save; `persistent()` takes the line and the service re-posts the same notification when it changes), both `strings.xml` | service | With three slots automated and a part-full store, read the shade: the line says the store, the automations running and the next finish, and it changes after a finish. With the app closed for an hour it shows the last save's numbers rather than today's fixed sentence. |
| G1 | R5-G1 | Records on the statistics screen, and one line when he beats one | `Game.kt` (`GameState` fields, `tick` for the best hour and the most goods held, `Engine.sell` and `sellAll` for the biggest sale, `SAVE_VERSION` 5 and `migrateFrom4`), `StatisticsScreen.kt`, `Notices.kt` (one `LATER` line), both `strings.xml` | engine, screen and save | An hour that pays 4,100 against a best of 4,000 says the line once; Statistics lists all three bests; a 0.9.26 save opens with them at zero, nothing refused, and version 5 written back. |
| B1 | R6-B1 | The map says when nothing in the factory is producing, and why | a new `Blocked.kt` (whether anything produces, and the one reason), `MainActivity.kt` (`mapRows`, one row under the heading), both `strings.xml` | engine and screen | Fill the store until every slot stops and hear the map say so with the reason. Let one slot run and the row is gone. Sell a slot's ingredient away and hear the other reason. |
| F1 | R6-F1 | The codex finds a good by name | a new `Find.kt` (the matcher over `Data.products`, English and translated names), `CodexScreen.kt` (a search row above the sections and a results list), `MainActivity.kt` (the query state, with the `TextInput` the sell amount already uses), both `strings.xml` | screen | Type "lad" in the codex and hear Ladder with its site, price and rate; pick it and land on its line. Clear the search and the codex browses as it did. A name in Indonesian finds the same good. |
| L1 | R6-L1 | A clock that moved is caught, and the timers put right | `Game.kt` (`reanchor(s, now, lastOpen)` and the princess day clamp), `MainActivity.kt` (called in the open `LaunchedEffect` before the catch-up tick), both `strings.xml` | engine | A save whose last open is two hours in the future and a slot five minutes from finishing: on open the line says the phone's clock moved, and the slot finishes in five minutes rather than in two hours. A save with a correct clock says nothing and behaves as it does today. |
| K1 | R6-K1 | A copy of each day, and a screen to go back to one | `Game.kt` (`Engine.snapshot`, `Engine.snapshots`, `Engine.restore`), a new `RestoreScreen.kt`, `MainActivity.kt` (the Options row and the screen), both `strings.xml` | engine, screen and files | Open the app on three different days with the phone's date moved: three dated copies, seven at most. The screen lists them newest first with the round, the gold and the estate level each held. Restoring the oldest puts that round back after two taps and says so. A corrupt copy is skipped with its reason. |

If the round has to be smaller, `K1` is the one to defer: it is the only row that adds files, and `K2` and `K3` wait on it anyway.

The rest of round six is queued for a round after this:

- Finding: R6-F2
- The clock: R6-L2
- Keeping the save: R6-K2, R6-K3

## Round seven - 23 Dec 2026

Five lenses, 30 ideas, reported against `f9e2493` (0.9.27). None of these five is one of the twenty spent, and no row here repeats a row above.

The five were chosen for five things six rounds of building have left alone. Its words have never been read as words: the same place carries two names in each language, the Indonesian Mine is called a landmine, and every count of one is spoken as a plural. The one thing that runs while the app is shut has never been treated as a thing that can stop running. The game forgets where he was every time it closes. Nobody has walked to its edges, where a number is zero and the reset is worth nothing. And nothing in it lets him check that a build works, which the last two rounds needed most: the alert's action shipped without ever running on a phone.

### The words

Six rounds have added strings to two files in two languages, and nothing has ever read them together; round six alone added ten. These are what a listener hears, not what the files hold.

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R7-W1 | The words | 7 | One name for the store | The same place is "storage" in nineteen English strings and "the store" in eighteen, and in Indonesian "penyimpanan" in nineteen and "gudang" in the seven newest of them: the away report, the blocked line, the two house rules, the record and the statistics. Every later round has drifted to the shorter word, so the newest lines and the oldest disagree about the thing he sells from. | built | `3f3b1a5` (0.9.28). Round seven, brief `W1`: one word per language, in both resource files. "the store" and "gudang" win, because the shorter word is the one he hears twenty times a session; the city keeps its own name. My call, not his. |
| R7-W2 | The words | 7 | The Mine is called a landmine in Indonesian | `site_Mine` is "Ranjau", which means a landmine, and the word a mine should have, "Tambang", is on the Quarry. An Indonesian player is told his ore comes out of a bomb, and the stone site is carrying the ore site's name. | built | `3f3b1a5` (0.9.28). Round seven, brief `W2`: Mine "Tambang", Quarry "Penggalian". My call: "Tambang batu" for the Quarry would put the Mine's own word at the front of it, which is the confusion being fixed. |
| R7-W3 | The words | 7 | "1 slots" | There is no plural resource in the project, so a count of one is written with a plural noun: "1 slots" on the map row of a fresh game, "1 quests in this category", "1 minutes longer automation", "1 quests are ready to claim". One place already dodges it with a second string (`watch_now_one_automation`), which is the shape of the fix everywhere. | built | `3f3b1a5` (0.9.28). Round seven, brief `W3`: a plural resource and a helper for the nouns that take a count, used by the rows that carry one. English only; Indonesian does not inflect. |
| R7-W4 | The words | 7 | The decimal point in Indonesian | `Engine.fmt` writes "1.5" with a point in both languages, and Indonesian writes a decimal with a comma. | rejected | `scaled` chose the point on purpose and R5-X1 is why: a comma in Indonesian is also the list separator, and "100,1" already read as a different number once in this project. A speech engine reads a decimal in the language it is speaking, so the point is spoken as the language says it while the file stays unambiguous. |
| R7-W5 | The words | 7 | The estate is a plantation | The estate's Indonesian name is "Perkebunan", a plantation, and the Farm is "Pertanian". | rejected | It is a plantation by another name, it does not collide with the Farm, and it is a word he has heard on the map for six rounds. A rename would move a row he already knows for no gain he could hear. |
| R7-W6 | The words | 7 | Two goods at the Workshop sound like one | "Tools" is "Peralatan" and "Metal Parts" is "Peralatan logam", two goods of one site that differ by one word at the end, in the picker where he chooses between them. | queued | later round: "Komponen logam" is the better translation, but a product name reaches every quest line and the codex, and this round already renames two sites. It belongs in a round that is touching product names anyway. |

### The watcher's life

Round five looked at what the notification says and round six at what its button does. Neither asked whether the thing that posts it is running, and the app is shut for most of every day.

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R7-M1 | The watcher's life | 7 | The watcher comes back after the phone restarts | Nothing starts `WatchService` except leaving the app: there is no boot receiver and no `RECEIVE_BOOT_COMPLETED`. After the phone restarts, the watcher is gone and the permanent line with it, and Options still says notifications are on, so a day can pass with no alert and nothing saying why. | built | `dde0c9c` (0.9.28). Round seven, brief `M1`: a boot receiver that starts the watcher when notifications are on, a heartbeat the service writes on every pass, and one Options row that reads it and says either that the watcher is watching or when it last looked, so a dead watcher is visible instead of assumed. |
| R7-M2 | The watcher's life | 7 | Android is blocking the notifications and the game says nothing | The notification permission is asked for once on launch and the answer is thrown away. Denied once, the permanent line and the full-store alert can never arrive, and Options still offers to turn notifications on. | built | `dde0c9c` (0.9.28). Round seven, brief `M2`: one Options row, shown only while Android is blocking them, saying what that costs and opening the app's own notification settings. The check is the system's answer, at app level and on the alerts channel. |
| R7-M3 | The watcher's life | 7 | The watcher comes back after a force-stop | A force-stopped app cannot be restarted by anything it ships. | rejected | Android is right to refuse and nothing the app carries can undo it. `M1`'s heartbeat is the honest answer: the next open says it was not watching rather than pretending it was. |
| R7-M4 | The watcher's life | 7 | Ask to be exempt from battery optimisation | A system dialog could stop the service being killed. | rejected | Most people refuse it, it buys little over the foreground service he already runs, and he said he does not mind the permanent notification. |
| R7-M5 | The watcher's life | 7 | The permanent line says when it last looked | The standing notification could carry the time of the last check. | rejected | The line already carries the store, the automations and the next finish. A timestamp that moves every minute would make the notification rewrite itself once a minute and TalkBack re-read a line that never settles. |
| R7-M6 | The watcher's life | 7 | Watch the save file instead of polling every minute | | rejected | Duplicate: `R5-N7` and `R1-T9` own it. |

### Memory

Every row here is something the game knew a second before it closed and does not know when it opens.

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R7-Y1 | Memory | 7 | The castle remembers his category | `questCategory` is a `remember` that starts at Selling on every launch, so a player working through Automations or Slots re-picks it every session, eight rows down a board of up to a hundred. | built | `56b8bec` (0.9.28). Round seven, brief `Y1`: the category kept in Settings, restored on open, Selling for a save that has never chosen one. |
| R7-Y2 | Memory | 7 | The codex remembers where he was | Section and site reset to products and the list of sites on every launch, and the find text goes with them. | built | `56b8bec` (0.9.28). Round seven, brief `Y2`: section and site kept in Settings; the find text is cleared on open, because a search is a question he asked once and not a place he was in. My call. |
| R7-Y3 | Memory | 7 | Coming back is not arriving | The away report is built in the open `LaunchedEffect` only, so it runs on a cold open and never on a resume. An hour in another app comes back to the tick's line and nothing about the store, the automations or the gift, while the same hour with the game shut says all of it. | built | `56b8bec` (0.9.28). Round seven, brief `Y3`: the same `AwayReport.build` on a resume after a minute away, said instead of the tick's own line, the way the cold open already suppresses the burst. |
| R7-Y4 | Memory | 7 | Open on the screen he left | | rejected | Duplicate grounds of `R6-F3`: the stack already carries the way back, and a launch into a screen he did not choose is worse than the map. |
| R7-Y5 | Memory | 7 | Put the site he was last in first on the map | | rejected | He set the map order himself at 12:10 PM, and a map that reorders itself moves rows under his thumb. |
| R7-Y6 | Memory | 7 | Remember the amount he last sold | | rejected | An amount that survived a session is a number he did not type this time, on a screen that spends it in one tap. |

### The edges

Six rounds have built the middle of the game. These are its ends: the first minute, the last reset, and the states where the number is zero.

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R7-X1 | The edges | 7 | A record of nothing says so | `G1` shipped three records in 0.9.27 and Statistics lists them straight away, so a round a minute old hears best hour 0, biggest sale 0, most goods held 0: three achievements of nothing, on the screen he opens to see how far he has come. | built | `3f3b1a5` (0.9.28). Round seven, brief `X1`: a record that has never been set says there is no record yet, and the row carries a number once it is set. |
| R7-X2 | The edges | 7 | Ascending with nothing to keep | The confirmation says what he keeps, and at the start of a round that is nothing: "you keep 0 quest rewards" while the gold, the sites, the slots and the storage all go. The one action that throws a round away says the least at the moment it costs the most. | built | Built in round ten, 0.9.31: 938ccd1 (the ask lists what goes when nothing is banked). later round: it is one sentence in the confirmation and belongs in a round that is touching the castle anyway. |
| R7-X3 | The edges | 7 | A quest category with nothing in it | | rejected | "0 quests in this category" is the answer, and an empty category is what claiming them all looks like. |
| R7-X4 | The edges | 7 | The last estate level | | rejected | Already built: `estate_done` says it. |
| R7-X5 | The edges | 7 | The store at zero | | rejected | Already built: `storage_empty` answers the sale, and the city row says what is used and what is free. |
| R7-X6 | The edges | 7 | The map when every site is his | | rejected | There is nothing to say. Every row already says yours, and the heading carries the round. |
| R7-X7 | The edges | 7 | A search that finds nothing | | rejected | Already built in round six: `codex_find_none` says the query back to him. |

### How he checks it

He is the only tester this game has, and a row nobody can make happen cannot be tested. Everything here is a way to check the game from inside it.

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R7-I1 | How he checks it | 7 | A test alert in Options | The full-store alert and its action shipped in 0.9.27 and have never run on a phone, because the only way to meet one is to wait for the store to fill while the app is shut. | built | `dde0c9c` (0.9.28). Round seven, brief `I1`: an Options row that posts the same alert now, armed with its own token and carrying the same action, so he can press it and land in the app in seconds; the answer is the real one, including "the store is not full now, so nothing was sold". |
| R7-I2 | How he checks it | 7 | A report he can send | When something goes wrong he has one crash line, and nothing of what the game said in the minute before it. | queued | later round: it needs a record of what was said, which is `R1-A2`'s buffer, and building a second one here would be the same work twice. |
| R7-I3 | How he checks it | 7 | What is new in this build | A row listing what the build added. | rejected | The message that carries the build says what shipped, and a list inside the game would be rewritten every round to be read once. |
| R7-I4 | How he checks it | 7 | A self-check screen for the round's features | A screen that runs through the new rows and says whether each is alive. | rejected | It would test the tests. Every row this round carries a JVM test and a sentence he hears when he uses it, which is the check that matters. |
| R7-I5 | How he checks it | 7 | The version row | The build's version, in Options. | rejected | Already in the tree at `f9e2493` and never recorded in this ledger; it is written here so no later round proposes it as new. |

## What round seven is building

Ten rows. Every one of them is visible the moment it lands: a word, a name, a count, a row that says whether the watcher is alive, a category that stays where he left it, a report on a resume, a record that does not claim zero, and an alert he can fire himself. None touches a number he set, none needs a decision from him, and none of them can make his early game worse.

`K1` is not among them, and this is my call rather than the panel's and not James's, who has still not seen the row. Round six deferred it because it was the only row that added files; the reason has changed and the answer has not. What it protects against is narrower than it looks: a crash mid-write is already covered by the temp file and the rename, a bad load already falls back to the rolling copy, and a migration already keeps the old build's save under its own version, which is exactly what last round's bump to version 5 relied on. What is left is going back a day, and nothing exercises that until the day it is needed, which is the kind of row round six taught this programme to distrust. It also adds a screen whose two taps can throw a round away. It goes to round eight, and it goes first there rather than last, because a row deferred twice by two different rounds is a row that will be deferred forever otherwise.

| Brief id | Ledger id | Idea | What he does differently | Where it lands | Work | What must be wired for it to be alive | How a tester proves it without sight |
|---|---|---|---|---|---|---|---|
| W1 | R7-W1 | One name for the store | He hears one word for the place his goods sit, on every screen, in either language. | both `strings.xml` and `strings_screens.xml`, both languages | screen | Nothing to wire, and that is the risk: a test that fails on the losing word in either language, so the next round's strings cannot reintroduce it. | Read the city, the map heading, the away report, the blocked line, the two house-rule rows and the statistics in English, then in Indonesian: one word for the store each time. |
| W2 | R7-W2 | The Mine is not a landmine | He hears the ore site called a mine and the stone site called something that is not a mine. | `values-in/strings.xml` (`site_Mine`, `site_Quarry`) | screen | Nothing to wire; a test that asserts the two names differ and that neither is the other's word with a prefix. | Switch to Indonesian and read the map: "Tambang" for the Mine, "Penggalian" for the Quarry, and the two do not share their first word. |
| W3 | R7-W3 | "1 slot", not "1 slots" | Every count of one reads as one thing instead of a plural. | a new `Counts.kt` and a `plurals.xml` in both languages, and the rows that carry a count: `loc_yours`, `quests_in_category`, `notice_quests_ready`, `quest_reward_automation_duration`, `quest_reward_boost_duration`, the codex headers | screen and engine | The helper has to be called by each row builder; a plural resource nobody reads is the dead code round six warned about, so a test renders a count of one through every one of those builders. | On a fresh game, read the map row of the one site he owns, the castle heading, a boost duration reward and the notice line: each says one of the thing. Indonesian is unchanged and is read to prove it. |
| M1 | R7-M1 | The watcher survives a restart, and says so | He can restart his phone and still be told the store filled, and Options tells him when nothing is watching. | a new `BootReceiver.kt`, `AndroidManifest.xml` (`RECEIVE_BOOT_COMPLETED` and the receiver), `WatchService.kt` (the heartbeat, written in its own loop), `Settings.kt` (the key), `MainActivity.kt` (the Options row), both strings | service and screen | The receiver has to read `Settings.notifications` before starting, or it watches for someone who turned it off; the heartbeat has to be written by the service, not by the app, or the row says watching when nothing runs; the Options row has to read the heartbeat rather than the toggle. | Restart the phone with notifications on, fill the store without opening the game, hear the alert. Then turn notifications off, restart, and Options says when the watcher last looked instead of claiming it is on. |
| M2 | R7-M2 | Android's block is said | He is told when Android is stopping the alerts, and can go and fix it from the row. | `MainActivity.kt` (the Options row, read as the screen is drawn), both strings | screen | The row must read the system's answer every time Options is drawn, not once at launch, or it lies the moment he changes the setting; the intent must open the game's own notification page, not the general settings. | Deny the permission at launch and open Options: one row says Android is blocking them and what it costs. Activate it, allow them there, come back: the row is gone. |
| Y1 | R7-Y1 | The castle remembers his category | He opens the castle on the category he was working in. | `Settings.kt` (the key), `MainActivity.kt` (`questCategory` read at first composition and written on the change), both strings | screen | The write has to happen on the change, not on close, or a process killed in the background loses it; a test that starts the app twice with a category set. | Pick Automations, close the game, open it, go to the castle: the heading says Automations. Clear the game's data and it opens on Selling again. |
| Y2 | R7-Y2 | The codex remembers its place | He opens the codex on the site and section he left it in, with the find field empty. | `Settings.kt`, `MainActivity.kt` (`codexSection`, `codexSite`, `codexQuery`) | screen | Same write-on-change as `Y1`; the query must be cleared on open rather than restored, or he lands in results for a search he has forgotten. | Open the codex, choose Workshop, close the game, open it and go to the codex: the Workshop's goods are showing. Type in the find row, close and open: the field is empty and the browse is still the Workshop. |
| Y3 | R7-Y3 | Coming back says the same report as arriving | After a call or another app he hears what happened while he was away, in one line. | `MainActivity.kt` (a resume counter and the same `AwayReport.build` call), `AwayReport.kt` unchanged | engine and screen | The resume path must suppress the tick's own finished line for that tick, or he hears the same finishes twice; and it must not run on the first composition, or the cold open says the report twice. | Open the game, leave it in the background for five minutes, come back: one report with the store, what finished, the automations and the gift, and no second line about the same finishes. Leave for ten seconds and nothing is said. |
| X1 | R7-X1 | A record of nothing says so | Statistics does not claim a best of zero. | `StatisticsScreen.kt`, both strings | screen | The beat line must not fire at zero either, or the first sale of a round is announced as a new record; the row reads "no record yet" only while the record is zero. | A fresh round: the three record rows say there is no record yet. Beat an hour and the row carries the number. A 0.9.27 save with zero records opens the same way. |
| I1 | R7-I1 | A test alert he can fire himself | He can prove the alert and its button work without waiting for the store to fill. | `MainActivity.kt` (the Options row), `WatchService.kt` (a `postTestAlert` that arms a token and posts the real alert), both strings | service and screen | It must post the same notification through the same builder and arm a real token, not a copy, or the test proves a path that does not ship; the press must go through `AlertAction.perform`. | Press the row: the alert arrives in the shade. Swipe to its action and press: the app opens and answers, with the sale if the store is full and "the store is not full now" if it is not. Press the same alert twice: the second press does nothing. |

The rest of round seven is queued for a round after this:

- The words: R7-W6
- The edges: R7-X2
- How he checks it: R7-I2

## Round eight - 24 Dec 2026

Five lenses, 30 ideas, reported against `e027dea` (0.9.28). None of these five is one of the twenty-five spent, and no row here repeats a row above.

The five were chosen for five things the game still does badly, and every one of them came out of reading the tree rather than the wishlist, because the last two rounds proved that the value is in the defects rather than the features. Its quantities are still wrong at the edges: a count of one is a plural in nine rows, and a minute that has not run out is said as zero. Its refusals give him two numbers and leave the subtraction to him. The phone it lives on is asked for nothing: the game takes the speakers and gives them back only when he leaves, and the permanent line rewrites itself every minute. Its biggest tap is not guarded: a recipe costs up to 1.92 billion gold on one tap, and the guard built in round five never saw it. And the screen that explains the game is five rounds old.

### The quantities

Round seven gave the project a plural resource and a `Counts` helper, then left the rows that carry a count outside its scope and wrote the list down in its branch report. This lens reads every number in the game as a number: the count of one, the zero that is not zero, and the rounding that goes the wrong way.

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R8-Q1 | The quantities | 8 | The counts of one that round seven left | Nine strings still write a plural noun after a count: `location_here`, `screen_header`, `codex_site_row`, `codex_site_owned`, `duration_minutes`, `automation_bought`, `automation_restarted`, `boost_active` and `boosts_header`. Three of them say "1 slots" on every site he owns with a single slot, which is every site on the day he buys it. Round seven's report named `codex_site_row` as the one that can reach one today, and that is wrong: every site in `gamedata.json` has six products or ten, so that row cannot say one at all. The rows that do say it are `codex_site_owned` ("Yours, 1 slots"), `screen_header` and `location_here`. | built | Built in round eight, 0.9.29: 2e9a901 (every count through Counts, in both languages). round eight, brief `Q1`: every count through `Counts`, in both languages, with a test that renders one through each builder. My call, not his. |
| R8-Q2 | The quantities | 8 | A minute that has not run out is not zero minutes | `locationRows` and `BoostLine` both work out the minutes left as `(end - now) / 60000`, which truncates: a slot automated with 59 seconds left says "automated for 0 more minutes", and a boost in its last minute says "1 minutes left". Everywhere else in the game a length of time goes through `Durations`, which rounds up so it never promises something sooner than it comes; these four rows are the only ones that do not. | built | Built in round eight, 0.9.29: 2e9a901 (Minutes.left, and the countdown no longer truncates). round eight, brief `Q2`: one helper for "minutes left" that rounds up and takes the plural, used by `slot_idle_automated`, `slot_producing_automated`, `boost_slot_active` and `boost_slot_active_effect`. `R2-A6` is the sound of the last minute and stays queued; this is the number. |
| R8-Q3 | The quantities | 8 | `duration_minutes` cannot say one | The queued list includes it, but `Durations.until` answers a single minute from `duration_minute` before it ever reaches `duration_minutes`, and nothing else reads that string. | rejected | Nothing to fix: the entry is a false alarm and the row stays as it is. Said here so the next round does not go looking for it again. |
| R8-Q4 | The quantities | 8 | The two quest-reward durations | They were on round seven's own list of counts of one. | rejected | Already built at `3f3b1a5`: `quest_reward_automation_duration` and `quest_reward_boost_duration` both take `Counts.minutes`, and `CountsTest` drives a count of one through each. |
| R8-Q5 | The quantities | 8 | "Boosts, 1 active of 5" | The map's boosts row carries two counts and a plural noun after neither. | rejected | Both numbers count slots, not the thing named: "1 active of 5" is right at one, and a plural would say "1 actives". |
| R8-Q6 | The quantities | 8 | "1 quests" on the statistics screen | `stats_quests` writes a plural after the first of its two counts. | rejected | The noun follows the second count, the whole ladder, which is 725 and cannot be one. The first count is the number done and carries no noun. |

### The refusals

Every action in the game can say no, and twenty of those sentences were written by five different rounds. This lens reads them as a listener: does the sentence say what is wrong, does it say what he has, does it say what to do, and does it agree with the row he just tapped.

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R8-J1 | The refusals | 8 | A refusal says how much short he is | Seven sentences say a price and a purse and stop: `location_costs`, `slot_costs`, `automation_costs`, `unlock_costs`, `storage_extension_costs`, `estate_gold_costs` and `undo_short`. On the Jeweler that is two numbers eight digits long and a subtraction in his head, in the one moment he has just been told no. The estate's gold row already does it the other way, because round two's `U4` gave it a shortfall; every other purchase was left behind. | built | Built in round eight, 0.9.29: 7416918 (cannotAfford, so every refusal carries the shortfall). round eight, brief `J1`: the shortfall in the sentence, through one helper, so all seven read the same way. My call: keep "you have" as well, because the purse is the number he plans with. |
| R8-J2 | The refusals | 8 | A stalled slot's refusal repeats the row above it | Tapping a slot that is short of ingredients says "Not enough ingredients for Barrel", while the row he tapped already said "needs 2 Oak Logs, you have 1". Round six's `B2` gave the row the good answer and left the refusal with the old one, so the tap is worse informed than the row. | built | Built in round nine, 0.9.30: d941364 (the refusal names the ingredient and both counts, as the row did). later round: it is `SlotStatus.missingIngredient` called from `Engine.startProduction`, and it belongs in a round that is touching the site screen. |
| R8-J3 | The refusals | 8 | All boost slots busy says when one frees | The refusal is four words and no time. The boosts screen knows every expiry, so "the first frees in 4 minutes" is already in the save. | built | Built in round nine, 0.9.30: d941364 (all boost slots busy says when the first frees, and falls back to the plain sentence when it is already past). later round. |
| R8-J4 | The refusals | 8 | The store-full refusal names every stack | "Your store is full: 12 Logs, 4 Timber, ..." is the same problem as the sale line below, and one row should answer both. | rejected | Duplicate grounds of `R8-J5`, which owns the long line. |
| R8-J5 | The refusals | 8 | The longest line in the game is a list | "Sell everything" and the store-full refusal both read out every stack he holds, and a mid-game store has thirty of them: `sold_all` and `storage_full` are uncapped `NOW` lines, so they are not shortened by `Announcement.cap`, which only touches routine lines. At TalkBack's rate that is half a minute of speech for a number he asked for in one tap. | built | Built in round nine, 0.9.30: 3568bf9 (the row keeps every stack, the ear gets the total and the biggest one or two). later round: the line should say the total and the two biggest stacks, with the full list left in the row, and that is a decision about what he hears rather than a fix. |
| R8-J6 | The refusals | 8 | A refusal moves his focus to the row that fixes it | | rejected | It would take his focus off the row he is on, which is the one thing the announcement route exists to avoid. The row that fixes it is named in the sentence instead. |

### The phone around the game

The game now has a foreground service, a boot receiver, a permanent notification and a sound engine, and none of them has ever been read as a thing that shares a phone with everything else on it. This lens is about the device rather than the game: the speakers, the clock, the notification shade and the other app he was using.

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R8-Z1 | The phone around the game | 8 | The permanent line stops rewriting itself every minute | `WatchStatus.line` ends with a countdown ("the next finishes in 9 minutes"), and `refreshPersistent` re-posts the notification whenever the words change, so while any automation runs the shade is rewritten once a minute for an hour. `R7-M5` was rejected on exactly this ground: "a timestamp that moves every minute would make the notification rewrite itself once a minute and TalkBack re-read a line that never settles". The line that shipped in 0.9.27 already does it. | built | Built in round eight, 0.9.29: cbed832 (the countdown settles at five minutes). round eight, brief `Z1`: the countdown rounded to the next five minutes, or dropped from the line and left in the shade's expanded text. My call: round it, because "in 5 minutes" is the number he acts on and "in 4 minutes" is not. |
| R8-Z2 | The phone around the game | 8 | Audio focus, and what happens when the headphones come out | Another app's music plays over this one, and pulling the jack moves a looping production sound to the speaker in public. | rejected | Duplicate: `R2-A10` owns it, and this round carries that row into its build list under its own id rather than writing a second one. |
| R8-Z3 | The phone around the game | 8 | Keep the loops off while the screen is off | A production loop or a chest chime that plays with the screen off is sound he did not ask for in a room he may not be alone in. | rejected | Already true: `onPause` stops speech and calls `Sound.pauseAll`, which stops both loops, and a screen going off is a pause. |
| R8-Z4 | The phone around the game | 8 | The background write is throttled to save battery | Round seven's fix ticks and saves while the app is in the background so the watcher sees a moving file, and a save every second would be a phone that does not last the day. | rejected | Already true: `SaveWriter` writes at most once every fifteen seconds, and only when something changed. The tick is a second, the write is not. |
| R8-Z5 | The phone around the game | 8 | Do not disturb is the same silence as a block | `Blocking.reasons` asks whether the app may post and whether the alerts channel is off, and stops there. A phone in do-not-disturb silences the full-store alert exactly as thoroughly, and the game says nothing about it. | built | Built in round ten, 0.9.31: 938ccd1 (the phone's own silence is a row, and the test alert refuses). later round: the check is `getCurrentInterruptionFilter`, and the answer has to be a row that says the alerts are silenced rather than one that offers to change his phone's mode. |
| R8-Z6 | The phone around the game | 8 | The alert from a locked phone | | rejected | The action on the notification is the answer, and it works from the lock screen the same way it works from the shade. |

### The tap that spends

Round five built one guard for every purchase over a tenth of his purse, and it covers four rows. This lens asks what a single tap can cost him, and what stands between the tap and the loss, for every tap that spends gold or goods.

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R8-S1 | The tap that spends | 8 | A recipe unlock takes two taps when it is big | `pickerRows` calls `Engine.unlockRecipe` straight from the row's action, and the guard built in round five keys on storage, the estate's gold route, a boost and a slot. Recipes were never added. The prices in `gamedata.json` run to 1,920,000,000 for the Reliquary and 4,026,296,500 for all forty-eight, so the largest single purchase in the game after the Jeweler is one tap with no "you will have left". | built | Built in round eight, 0.9.29: 7416918 (the recipe unlock goes through the purchase guard, keyed by site and good). round eight, brief `S1`: the existing `PurchaseGuard`, keyed per product, so the armed row says the price and what he keeps. The 1,000 gold floor keeps his early recipes at one tap. |
| R8-S2 | The tap that spends | 8 | The estate's goods route takes two taps like its gold route | On the estate screen the gold row is guarded and the goods row is not, and the goods row can spend more than the gold row: the gold price is the goods' worth times `ESTATE_GOLD_MULTIPLIER`, so building with goods is the cheaper route and the one he will take, on one tap, with the goods already in the store. | built | Built in round eight, 0.9.29: 7416918 (the goods route asks twice on the level's own gold price, under its own key). round eight, brief `S2`: the same guard with its own key, priced at the goods' gold value so the tenth-of-his-purse rule applies to it as it does to gold. |
| R8-S3 | The tap that spends | 8 | Sell everything says what the estate is waiting for | Round two's `U3` put a warning on the city's per-good rows and a safe row beside them, and the house rule and the alert action both keep the estate's goods. "Sell everything", three rows from the top and the tap he repeats every session, sells them too and says only the total. | built | Built in round eight, 0.9.29: 56ca571, shortened in 034ad75 (the row says the estate is in it, seventy characters). round eight, brief `S3`: the row's words name what the estate is waiting for, and the safe row moves above it while an estate level wants something. The sale itself is unchanged, because a tap that no longer sells everything is a tap he cannot predict. My call. |
| R8-S4 | The tap that spends | 8 | Every spending tap says what he will have left | | rejected | The armed row already says it, and saying it twice on one tap is the noise `R2-U2` took out of the sell screen. |
| R8-S5 | The tap that spends | 8 | A guard on the reroll | | rejected | A reroll is 50 gold times the sites he owns, which is the cheap end on purpose: he said on 18 Dec to keep the port's prices. |
| R8-S6 | The tap that spends | 8 | An armed row expires after a minute | | rejected | The arming already dies when he leaves the screen, and a timeout would make the second tap of a slow reader fail at the one moment it must not. |

### What it claims

The game is now a thing that describes itself in three places: the help screen, the codex, and the rows that say what a number means. This lens reads every claim and asks whether it is still true of the build he is holding.

| Id | Lens | Round | Idea | What it is | Status | Where it stands |
|---|---|---|---|---|---|---|
| R8-W1 | What it claims | 8 | The help screen catches up | It was written in round one and corrected in round two, and five rounds have added rows it does not mention: the blocked line and the restart row on the map, the safe sell and the undo in the city, the keep-the-store-clear rule, the watcher's status, the blocked-notification row, the test alert, the full-store cue and the codex's find field. It also describes the city as "every good in your store ... a row to sell everything, and a way to sell an amount you type", which is a third of that screen now. | built | Built in round eight, 0.9.29: cbed832, plus the restore line written at the merge (807a006, 7a758ad). round eight, brief `W1`: the screen rewritten against the tree, one row per thing he can actually do, and a test that every row a screen builds has a help sentence that names it or is deliberately left out. |
| R8-W2 | What it claims | 8 | The estate counts its levels two ways | The header says "Estate, level 0 of 40" from `estateLevelsBuilt`, and the row under it says "Level 1 needs 50 Ladder" from `estateLevel(s)`, which is one more. The codex counts the same levels from one. | built | Built in round nine, 0.9.30: 74a97da (the header and the map row say the level the goods rows already used). later round: one of the two numbers has to go, and the one that goes changes a row he has heard for six rounds, so it belongs in a round that is touching the castle and the estate together. |
| R8-W3 | What it claims | 8 | The codex's automation price is the first slot's | `codex_site_owned` says "automation starts at %6$s gold", read from `automationPrice(name, 0)`, which is the price of the slot he bought first and has probably already automated. The next slot's automation is `automationPrice(name, slots.size)`, which is dearer, so the row quotes a price for a slot he cannot use it on. | built | Built in round nine, 0.9.30: 74a97da (the next slot's automation price, read out of the clause rather than matched as a substring). later round. |
| R8-W4 | What it claims | 8 | The Options header says notifications are on while Android blocks them | | rejected | The row under it is the correction, and the header is a summary of what he set rather than of what the system allows. Two rows disagreeing in the same list is worse than one summary and one detail. |
| R8-W5 | What it claims | 8 | "Best gold" is his gold now | | rejected | It is a real maximum, kept as he plays and named as a best, and it is the only row on that screen that moves with the purse. |
| R8-W6 | What it claims | 8 | The README says the current build is 0.9.2 | | rejected | True of the repository and not of the game: it is housekeeping for whoever commits next, not a row he can hear. The version row in Options is the one he reads, and it is right. |

## What round eight is building

Ten rows, and two of them are carried: `K1`, deferred twice, and `R2-A10`, queued since round two. Every one of the eight new rows is a defect rather than an addition, which is what the last two rounds said the value was: a count of one, a minute that reads zero, a refusal that makes him subtract, a notification that rewrites itself, a recipe that costs a billion on one tap, an estate that takes his goods on one tap, a sale that eats what his estate is waiting for, and a help screen five rounds old.

Nothing here changes a number he set. The two guards change what a tap does, and both are guarded by the same 1,000 gold floor and tenth-of-purse rule the game already uses, so his early game cannot get worse: every early recipe and every early estate level stays one tap. `K1` adds a screen, which is the reason it was deferred twice; it goes first this time.

`Q1` and `Q2` share one helper and one test file, because they are the same question asked of two nouns. `S1` and `S2` share the guard that already exists and add no new rule. `S3` is words and row order only, with the sale itself untouched.

| Brief id | Ledger id | Idea | What he does differently | Where it lands | Work | What must be wired for it to be alive | How a tester proves it without sight |
|---|---|---|---|---|---|---|---|
| K1 | R6-K1 | A copy of each day, and a screen to go back to one | He can go back to this morning's round after a bad afternoon, from a list of dated copies he can hear. | `Game.kt` (`Engine.snapshot`, `Engine.snapshots`, `Engine.restore`), a new `RestoreScreen.kt`, `MainActivity.kt` (the Options row, the screen and the stack), both `strings.xml` | engine, screen and files | The copy has to be taken on the first open of a day and before any migration writes, or the copy is of the round the new build has already changed; the restore has to be the two-tap guard, and it has to write the restored round through `SaveWriter` rather than straight to the file, or the next tick saves over it. | Move the phone's date forward a day, open the game three times, and the restore screen lists three dated copies with the round, the gold and the estate level each held. Restore the oldest: two taps, the round comes back, and the line says so. A copy that cannot be read is skipped and says why. |
| A10 | R2-A10 | Audio focus, and what happens when the headphones come out | His own music stops when the game starts talking, and the production loop does not jump to the loudspeaker when the jack comes out. | `Sound.kt` (a focus request, `onAudioFocusChange`, and a listener for `ACTION_AUDIO_BECOMING_NOISY`), `MainActivity.kt` (register and unregister with the activity's own life), `AndroidManifest.xml` if a receiver is used | service and engine | The focus request has to be made when sound starts and abandoned in `release`, or the game holds the speakers after he leaves it; a noisy broadcast has to pause the loops and the music rather than the whole app, and the game must not take focus back until he does something. | Play music in another app, open the game: the music ducks or stops and the game is audible. Take a call: the game goes quiet and comes back afterwards. Pull the headphones out with a production loop running: nothing comes out of the speaker, and the Options row still shows the level he set. |
| Q1 | R8-Q1 | The counts of one that round seven left | He hears "1 slot" and "1 product" wherever a count is one, in both languages. | both `strings.xml` and `strings_screens.xml`, both languages, `Counts.kt`, and the builders that carry a count: `MapRow.kt`, `MainActivity.kt` (`locationRows`), `Codex.kt` (`siteLine`), `Game.kt` (`openLocation`, `automate`), `BoostLine.kt` | screen and engine | Each count has to go through `Counts` at the builder, not through a second string: the test renders a count of one through every one of those builders, so a row that writes its own noun fails. `duration_minutes` is left alone, because `Durations.until` already answers a single minute from `duration_minute`. | On a fresh game, buy the Lumberyard and read the message, the map row, the site header and the codex's line for it: each says one slot and six products. Buy a second slot and every one of them says two. Indonesian is read to prove it still says what it said. |
| Q2 | R8-Q2 | A minute that has not run out is not zero minutes | A boost or an automation in its last minute says "1 minute left" instead of "0 minutes", and never says "1 minutes". | a new `Minutes.kt` (or a `Durations.left`), `MainActivity.kt` (`locationRows`), `BoostLine.kt`, both `strings.xml` | screen and engine | The four rows that carry minutes left have to call the one helper: `slot_idle_automated`, `slot_producing_automated`, `boost_slot_active` and `boost_slot_active_effect`. A test sets a boost to 30 seconds left and asserts the line says one minute. | Start a boost, wait until the row says one minute, and hear "1 minute left". With nine minutes left it says nine. The automated slot's row does the same at the end of its ten minutes. |
| J1 | R8-J1 | A refusal says how much short he is | When he is told no, the sentence says how much he is short, not two numbers to subtract. | `Game.kt` (`openLocation`, `buySlot`, `automate`, `unlockRecipe`, `extendStorage`, `buildEstateWithGold`, `undoSale`), a helper beside `Engine.fmt`, both `strings.xml` | engine | One helper, called by all seven, so the seven sentences cannot drift; the shortfall is `price - gold` and has to be positive by construction, or a refusal that should not have happened says "0 short". | With 1,000 gold, tap the Farm at 2,500: the sentence says he is 1,500 short and what he has. The same on a recipe, an automation, a store extension and the estate's gold route. |
| Z1 | R8-Z1 | The permanent line stops rewriting itself every minute | The line in the shade stops changing every minute, so it settles while he listens to it. | `WatchStatus.kt` (the countdown), `WatchService.kt` (`refreshPersistent` unchanged) | service | The rounding has to be inside `WatchStatus.line`, so the service's "only re-post when the words change" rule does the work with no new state; a test drives the same snapshot at 9 minutes, 8 minutes 30 and 8 minutes 1 and asserts the words are equal for the first three and change at 5. | With an automation running, watch the shade for six minutes: the line changes once, at the five-minute mark, and not every minute. |
| S1 | R8-S1 | A recipe unlock takes two taps when it is big | A recipe that costs a tenth of his purse asks before it spends, and says what he will have left. | `MainActivity.kt` (`pickerRows`, a `recipeSpendKey`, the `buildItems` call), both `strings.xml` | screen | The guard has to be the existing `PurchaseGuard` with a key per product, or two armed recipes could stand at once; the armed row has to say the price and what he keeps, and leaving the picker has to disarm it, which `LaunchedEffect(screen)` already does for the others. | With a purse of 2,000,000, tap the Crown's recipe at 120,000,000: nothing is spent, the row says the price and that he cannot afford it. With 200,000,000, the first tap says the price and what he will have left, the second buys it. A 900 gold recipe still buys on one tap. |
| S2 | R8-S2 | The estate's goods route takes two taps | Building the estate with goods asks before it takes them, the way the gold route already does. | `MainActivity.kt` (`estateRows`, the build-with-goods row and `spendTap`), `EstateScreen.kt` if the row moves, both `strings.xml` | screen | The key has to be the estate's own and separate from the gold route's, or the gold row's arming would spend his goods; the price quoted has to be the goods' gold value, which is the number the row above already shows. | With a level that wants 50 Ladder, tap build with goods: nothing is taken, and the row says what it will cost him. Tap again: the level builds. With a level that wants two goods worth under 1,000 gold in all, one tap still builds it. |
| S3 | R8-S3 | Sell everything says what the estate is waiting for | The row that sells everything tells him what in the store his estate is waiting for, before he taps it. | `CityScreen.kt` (the sell-everything row's words and the order of the two selling rows), both `strings.xml` | screen | The words have to come from `estateNeeds`, the same map the per-good warning uses, or the two disagree; the safe row has to be above the sell-everything row only while a level is waiting, and back below it when none is. | With a level waiting for 50 Ladder and 20 Ladder in the store, the city's third row says the total and that the estate is waiting for 50 Ladder, and the row above it is the one that keeps them. Sell them anyway and the undo row puts them back. With no level waiting, the rows read exactly as they do today. |
| W1 | R8-W1 | The help screen catches up | He can find out what every screen does now, not what it did in round two. | `HelpScreen.kt`, both `strings.xml` (the `help_*` rows) | screen | The test has to be a real one: every screen builder in the tree is rendered and every actionable row's words are checked against the help rows, so a row added in a later round fails the test until it is described. That is what keeps this from being stale again in three rounds. | Open Help and read the city, the map, the site and the options: each names the rows that are on that screen today, including the undo, the safe sell, the blocked line, the restart row, the watcher's status and the test alert. |

The rest of round eight is queued for a round after this:

- The refusals: R8-J2, R8-J3, R8-J5
- The phone around the game: R8-Z5
- What it claims: R8-W2, R8-W3

## Ideas that need James before anyone builds them
- Round nine asks him two things and nothing else: which of the estate's two level numbers stays (`R8-W2`), and whether "sell everything" says the total and the two biggest stacks rather than every stack (`R8-J5`). Everything else in it is a defect fixed where it was measured.

- R1-E2, R1-E5, R1-E8 and R2-O6 change how long the game is or how it opens; he set the numbers those would move.
- R1-C1 and R2-E7 are new mechanics in the territory of the merchant he killed for good.
- R2-S7 rewrites words he approved.
- R2-A3's cheapest fix is the 40 and 80 volume defaults he said to keep.
- Nothing in round seven changes a number he set, and nothing in it needs an answer from him. Three things are worth telling him rather than asking: the Indonesian Mine is renamed because its name means a landmine and the Quarry was carrying the word the Mine should have; the store gets one name in each language, "the store" and "gudang"; and the game will tell him when Android is blocking its notifications, which is a row he may never see. The calls I made rather than his: the two new Indonesian site names, "the store" over "storage" and "gudang" over "penyimpanan", clearing the codex's find text on open rather than restoring it, and deferring `K1` a second time.
- Nothing in round eight changes a number he set. Two things are worth telling him rather than asking: a recipe that costs a tenth of his purse now takes two taps, which is the guard the game already puts on a site, a slot, a boost, a store extension and the estate's gold; and the help screen is being rewritten because it is five rounds out of date. The calls I made rather than his: rounding the notification's countdown to five minutes instead of dropping it, leaving the sale itself alone and changing only what the sell-everything row says, and putting the estate's goods route behind the same guard as its gold.
- Nothing in round six changes a number he set, and neither house rule does anything until he turns it on. Three choices are worth telling him rather than asking: `H1` sells what is in the store but never what the estate is waiting for, which is the rule `R2-U3` already applies to a tap; `N1`'s alert action sells on the same rule, so a notification cannot eat an estate level's goods; and `G1`, `H1` and `H2` share one save version 5, which is a migration and not a reset.
- Nothing in round five changes a number he set. Two implementation choices are worth telling him rather than asking: `V2`'s 1,000 gold floor, which is what keeps his first storage extension at one tap, and `G1`'s save version 5, which is a migration and not a reset. `N1` is the one he will notice, because it puts an action on a notification for the first time.

## Round nine - the plan, 24 Dec 2026

Ten rows already in the tables above, taken as a queue round rather than a lens round. Rounds six, seven and eight each spent five new lenses and produced 30 rows apiece; the queue they left is 91 rows, and the strongest of those are stronger than anything a sixth lens would find, because every one of them is a defect already measured against the tree. Reported against `bc56188` (0.9.29).

### The five branches

**1. The line he can go back to.** `R1-A2`, `R2-O9`, `R8-J5`.
These three are one surface: what he hears and whether he can hear it again. `A2` is the buffer and the repeat key, `O9` is the nudge that is spoken once and then lives in a row TalkBack cannot focus, and `J5` is the cap on the two lines that read out every stack he holds. They land together because a buffer built before the cap would fill with half-minute lines, and the repeat key would replay them.

**2. The two numbers that disagree.** `R8-W2`, `R8-W3`.
The estate header says level 0 of 40 while the row under it says level 1, and the codex quotes the first slot's automation price for the next slot. Both are one number read from the wrong place, both are in rows he has heard for six rounds, and neither needs a new idea.

**3. The refusal that knows less than the row.** `R8-J2`, `R8-J3`.
A stalled slot's refusal says "Not enough ingredients for Barrel" while the row he tapped said which good and how many. All boost slots busy says four words and no time, when the screen already holds every expiry. Both are the same mistake: the refusal was written before the row learned the answer.

**4. The row that answers instead of eight visits.** `R1-A6`, `R5-D4`.
The map says how many boosts are active and how many slots produce, but not what or when, so he opens every site. The city, when the store is nearly full, leaves the selling order as a multiplication in his head. Both replace arithmetic he does with a row that has already done it.

**5. His own clock.** `R6-L2`.
The princess gift resets at midnight UTC, which is eight in the morning where he lives. The row answers how long and never answers when, which is what he plans around. One clause, from the same next-gift time and the phone's own zone, in both languages.

### Why these ten and not the others

They are the rows that change what he hears rather than what the game is. Nine of the ten are defects, and the tenth (`R6-L2`) is a missing clause on a row that already exists. None needs a new number, a new screen, or a save-shape change, so the round can be five branches that each compile on their own.

### Left out, and why

- `R1-A4` and `R2-S5`, the screen rebuilding once a second: real, and the largest single win left for a listener whose focus is re-read under him, but it is a change to the clock and the revision counter and it touches every screen. It wants a round of its own with the performance lens, not a sixth branch here.
- `R5-V4`, the five-line record of what he did: it belongs with `R5-V3`, undo, and undo needs a save-shape change.
- `R2-S7`, the quest reward phrase: those are words he approved, so it waits for him to ask.
- `R2-S10` and `R1-T10`, the cold start: technical, and it needs a measurement on his phone rather than a guess here.
- `R1-T4`, `R1-T5`, `R1-T6`, `R2-S9`, `R1-T9`, `R1-T11`: architecture and harness, invisible to him. `R1-T11` is also partly answered by the render-every-screen coverage test round eight added.
- `R1-E*`, `R2-E2`, `R2-E5`, `R2-E8`, `R2-E9`: economy rebalances. They move numbers he set, and they would collide with the estate and boost prices built in rounds five to eight.
- `R1-C*`, `R1-R*`, `R2-O2` to `R2-O8`, `R2-O10`, `R5-G2`: content and onboarding. They need him to play the first session before anyone can judge them.
- `R6-K3`: a size in bytes is a number he cannot act on until there is a second one to compare it with.
- `R8-Z5`, do not disturb: it touches the notification permission path and belongs with the notification round.

### Two decisions this round needed, and who made them

Both were put to main on 24 Dec, because both change something James has already heard, and main made both calls taking the build agent's picks. They are main's decisions, not his, and James was told each in one line with the note that neither is permanent.

- `R8-W2`: keep `estateLevel(s)`, the number the goods rows and the codex already agree on, and drop the header's `estateLevelsBuilt`. Main's call.
- `R8-J5`: the spoken line says the total and the two biggest stacks, and the full list stays in the row. Main's call, and the one row in the round where the shorter line loses information.

### State of the queue

91 rows are queued and 10 of them are in this round. What is left after round nine is 81, and it is thinner than the number suggests: 31 of those are content, economy or onboarding rows that need his play or his numbers, 12 are technical and invisible to him, and 7 are waiting on a save-shape change. The rows that are small, player-facing and low risk are close to spent, which is why this round is a queue round: round ten will have to be a lens round again, or a round that takes one of the big structural ones (`R1-A4` and `R2-S5`) and does it properly.

No row in this round repeats a row above, and no row in it contradicts anything built in rounds one to eight. The two that touch round eight's work are `R8-J5`, which shortens lines that round eight's sell row now sits beside without changing that row, and `R8-W3`, which corrects a price the codex has quoted since round five.


## Round nine, as built - 24 Dec 2026

Ten rows, five branches, all of them in 0.9.30 at `2abfb91`. The plan above is unchanged; this is what actually landed and what it cost.

- Branch one, the line he can go back to: `3568bf9`. The buffer, the repeat row, the Messages screen, and the two store lines said short.
- Branch two, the two numbers: `74a97da`. One estate level, and the codex quoting the next slot's automation.
- Branch three, the refusals: `d941364`. The stalled slot names its ingredient, and a full set of boost slots says when one frees.
- Branch four, the rows that answer: `6f0ed8f`, with the map row moved to the end of the map in `a1b9d4d`.
- Branch five, his own clock: `fcbbf91`.
- Release: `2abfb91`, 0.9.30, versionCode 20, 1027 tests.

Two decisions were main's, recorded above. Three placements were main's call and are recorded here so a later round does not tidy them: the producing row is last on the map on purpose, the sell-first row is after every selling row on purpose, and both are there because a row that moves is worse than a row that warns.
