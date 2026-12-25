# Crafting Kingdom Access - build notes

Build with the toolchain at /tmp/sdk (JDK 17 at /tmp/sdk/jdk-17.0.21.1+2, Android SDK at
/tmp/sdk/android-sdk, Gradle 8.7 at /tmp/sdk/gradle-8.7). If /tmp has been wiped, reinstall:
JDK 17 (Adoptium tarball), commandline-tools 11076708, platforms;android-34, build-tools;34.0.0,
gradle-8.7-bin.zip.

    export JAVA_HOME=/tmp/sdk/jdk-17.0.21.1+2
    export ANDROID_HOME=/tmp/sdk/android-sdk
    export PATH=$JAVA_HOME/bin:/tmp/sdk/gradle-8.7/bin:$PATH
    cd ~/projects/crafting-kingdom
    gradle --no-daemon assembleDebug testDebugUnitTest

Output: app/build/outputs/apk/debug/app-debug.apk

## 0.9.31 - round ten

Three small rows, no new numbers and nothing moved.

- Ascending at the start of a round now says what goes: your sites, gold, slots and store reset,
  and there is nothing banked yet. It used to say "you keep 0 quest rewards", which is true and
  says the least at the moment the tap costs the most.
- If the phone itself is silencing notifications, Options says so, and the test alert refuses
  instead of pretending it was sent. A phone in do not disturb silenced the full-store alert as
  thoroughly as a block and the game said nothing about it. The row tells you; changing the phone's
  mode stays yours.
- The picker row says what a good's ingredients are worth, beside what the good pays. A recipe that
  eats more than it sells for is now visible on the row you choose from.

Not provable without a phone: that the do not disturb row appears when the phone is in a mode, and
disappears when it is not. The check reads the phone's interruption filter; what is tested is that
the row is wired and says the right words.

## 0.9.30 - round nine

- The last ten things the game said are kept, and Options has a Messages row that opens them: "Say
  that again" says the last line in full, the where-you-are hint sits under it, and every line is a
  row he can walk back through. Before this a message lived in one row at the top of the screen and
  nowhere else, so a sale total he half heard was gone.
- Selling four stacks or more, and a full store holding four or more, is said as the total, the
  number of goods and the biggest one or two. The row keeps every stack. Three stacks or fewer are
  said in full, because there is nothing to shorten.
- The estate counts its levels one way. The header said level 0 of 40 over a row that said level 1,
  and the map said the same wrong number; both now say the level he is on.
- The codex quotes the next slot's automation price rather than the first slot's, which is the price
  of a slot he has probably already automated.
- A stalled slot's refusal names the ingredient and both counts, the way the row he tapped already
  did, instead of "Not enough ingredients for Barrel".
- A full set of boost slots says when the first one frees rather than only that they are all busy.
- The map ends with one row that answers what eight site visits did: how many slots are producing
  and what lands next. It is the last row on the map on purpose, so not one of the eight site rows
  he taps by position moves.
- The city, when the store is nearly full, names the good to sell first and what that stack is
  worth. It sits after every selling row, so the taps he makes by position have not moved.
- The princess's gift says the hour it resets in his own clock, on the row that takes it, on the row
  that says it is taken, and in her refusal. "Come back after midnight UTC" was a timezone sum
  handed to him.

## 0.9.29 - round eight

- A big recipe now asks twice. The Reliquary at 1,920,000,000 gold, and every recipe worth a tenth
  of his gold, used to open on one tap from the picker, because the picker called the engine
  directly and the purchase guard never saw it. It goes through the same guard as the other big
  spends, keyed by site and good.
- The estate's goods route asks twice, like its gold route, and is measured by the level's own gold
  price, so a small level still takes one tap.
- A refusal says how much short he is. Every "costs" sentence ends with the subtraction done for
  him, through one helper, so a refusal can never stop at "You have" again.
- The top sell row says the estate is in it: "Sell everything for 360 gold, including what the
  estate is waiting for", seventy characters rather than the ninety-three it first tried, and the
  sale itself is untouched.
- A count of one is one thing. Nine rows that wrote their own plural after a number now take their
  noun from a plural resource, in both languages, so a fresh site says "1 slot" and not "1 slots".
- A minute that has not run out is a minute. The rows that say how long an automation or a boost
  has left rounded down, so a boost in its last minute said "0 minutes left" and one just inside its
  second said "1 minutes left". They round up now, in one helper, and no other row divides by 60000.
- The speakers are a negotiation. The game asks for the audio focus, gives it back, ducks rather
  than pauses when TalkBack speaks (it speaks constantly, and a pause there would stutter his music
  through every menu), pauses and hands the focus over on a permanent loss, and goes quiet when the
  headphones come out. The cost: on a speakerphone call the music plays underneath at a fifth.
- Saved copies, and going back to one. The first open of each day copies the save as the last build
  left it, before anything reads or writes it, and the last seven are kept. A Restore screen under
  Options says what each copy holds and what would go, and takes two taps.
- The help screen names every row the screens build, and a test fails the build when a row has no
  line here.
- The permanent notification's countdown is spoken in five minute steps rather than counting every
  minute down, so a ten minute automation posts twice instead of ten times. That is coarser than
  before and it is deliberate: the last stretch of an automation says "5 minutes" until it ends,
  which is the number he acts on.

Not proved without a phone: that a real day's first open makes a copy, that the seven-day trim
behaves when the phone's date jumps forward, and that TalkBack reads the restore ask as one
utterance.

## 0.9.28 - round seven

- One name for the store. It was "storage" in the older lines and "the store" in the newer ones, and
  in Indonesian "penyimpanan" against "gudang", so the city and the map disagreed with the away
  report, the house rules and the records about the place he sells from. It is "the store" and
  "gudang" everywhere now, and the castle's category row says Store rather than Storage.
- The Indonesian Mine is no longer called a landmine. It was "Ranjau", which means landmine, and
  "Tambang", the word a mine should have, was sitting on the Quarry. The Mine is "Tambang" and the
  Quarry is "Penggalian".
- Counts read properly: a count of one is written as one thing instead of a plural, so a fresh game
  says "1 slot" and not "1 slots". A few rows outside this change still say the plural and are
  queued for the next round: the location header, the screen header, the codex site rows, the
  duration and automation rows, the boost rows and the boosts header. The codex site row can reach
  a count of one today.
- The castle remembers the quest category he was last in, and the codex remembers the section and
  the site he was looking at. The codex's find field opens empty on purpose: a search is a question
  he asked once, not a place he was in.
- Coming back to the game says what happened while he was in another app, in one line, instead of
  whatever the tick happened to say next. It is the same report the game gives on opening, and the
  finishes it names are not said again by the tick that follows it.
- The records say "no record yet" until he sets one, instead of claiming a best of zero.
- The watcher comes back after a phone restart, and the Options screen tells him whether it is
  running, when it last looked at the store, and when Android is blocking the game's notifications.
  There is a row that sends a real alert so he can try the notification action himself.
- The full-store alert depends on the save file advancing while the app is in the background, because
  that is what the watcher reads. The app now keeps ticking and saving there, silently and with both
  house rules still off, so a store that fills behind the app is still seen. That was very nearly
  shipped broken this round, and a test now fails if the background stops writing.
- Not tried on a phone yet, plainly: the boot receiver that restarts the watcher, the notification
  action itself, and the Options row that opens Android's own notification settings page. Everything
  else in this build has been run on a phone.

## 0.9.27 - round six

- Two house rules, both off until he turns them on, and both only while the game is open. "Keep the
  store clear" sells what is in the store once it is nine tenths full, and "Restart automation by
  itself" starts each automation again the moment its minutes run out. Neither ever runs on time the
  app was shut: the catch-up tick cannot reach them, and they are given the app's real foreground
  state. Neither will sell or restart anything the estate is waiting for.
- The full-store alert now carries the sale itself. Swiping to its action sells the store it is
  about, keeping what the estate needs, and says so in the app. There is deliberately no undo: a
  sale he did not watch is not one to take back. The alert is taken out of the shade when it runs,
  and a press that arrives after he has already made room says so instead of selling.
- The alert action is new and has not been tried on a phone. Untested: TalkBack reading the action
  label, a cold press landing in the app with the sale said once, the app already being open when
  the action is pressed, the permanent line refreshing in the background, and the action icon
  rendering. Everything else in this build has been run on a phone; that one row has not.
- The permanent notification says where he stands: what the store holds, how many automations are
  running and how long the next one has left.
- A phone whose clock moved backwards is caught when the app opens. Every timer keeps the time it
  had left rather than restarting or extending, and today's princess gift is not lost.
- A stalled slot says what it is short of, by name, and the map says why nothing in the factory is
  producing when it is not.
- Three records on the statistics screen, best hour, biggest single sale and most goods held, each
  said once when it is beaten.
- The codex has a find row: type a good's name and it answers where that good is made, what it sells
  for and what it earns a minute.
- Save version 5. A 0.9.26 save opens with the records at zero and both house rules off, nothing of
  his rewritten, and the file is written back as version 5.

## 0.9.26 - round five

- Undo the last sale. A row in the city, directly under the rows that sold it, puts the goods back
  and takes back exactly the gold that was paid. Any other action puts it out of reach, so a sale
  that opened a reward cannot be taken back after the reward has paid, and one stack cannot pay a
  ladder step twice.
- A purchase over a tenth of his purse asks twice. Sites, the storage extension, estate levels,
  boosts and slots all say the price and what he will have left, and the second tap spends.
  Walking away from the screen disarms it. A purchase he cannot afford is never armed, so the
  existing refusal is still the answer on the first tap.
- The picker compares a candidate with what the slot makes now: "This pays less than your Cart,
  about 20 gold a minute".
- The map prices a site in hours of his own factory income.
- The boosts screen marks the boosts that would change nothing today.
- The store row says when it will be full, and the away report ends with the two times that matter:
  when the store fills and when the first automation runs out.
- Localisation, and this one has been wrong for many builds: the list separator was "," in
  Indonesian against ", " in English, so a clause ending on a number merged into the next one and
  read as a different number ("bernilai 100,1 masih otomatis"). The separator now keeps its space
  in both languages, and the codex's two chain separators, which had the same defect, keep theirs.
  Android's resource compiler trims a trailing space from a string, which is why the English side
  was already losing it in the shipped build: 0.9.25's APK carries "," for that resource in both
  languages. The escape survives compilation, and this build is the first where the space is real.

## 0.9.25 - round four

- The estate runs to forty levels, and every level from twenty-one hands him a free slot. A site's
  own screen now carries a "Place a free slot here" row while one is waiting, because until this
  build the reward could be announced and never spent.
- A site he cannot afford answers on the tap he made with what he is short, instead of arming a
  purchase that could only fail. A site he can afford takes two taps and says what the purchase
  leaves him.
- The store row says how much room is left and what is free.
- A routine line is held while he is still playing: the window is five seconds since his last tap
  rather than a flat three, his own answers never wait, and a long routine line is spoken capped at
  60 characters, cut at a sentence then a clause then a word and closed with "There is more." The
  row at the top keeps every word.
- The estate screen reads at six goods instead of a paragraph.
- SAVE_VERSION 4: an older save opens with no free slots waiting, and nothing else about it changes.
## 0.9.24 - round three

- Boosts: every row says what the boost does and what it costs, and the unlock rows are readable
  before the slot is bought.
- Princess: her favour is given in gold, not only as a percentage - what it is worth on the best
  good he holds and on the best he could make - plus the countdown to the next gift.
- Factory picker: the picker says what the chosen product needs, whether the slot can run it, and
  how many it can make.
- Storage: a full store is said once, on the tick it fills. The "was not full last tick" flag lives
  in SharedPreferences rather than the save.
- Estate: the shortfall in goods and in gold is named on the estate screen before he tries to build.
- City: the best sale row explains its own price, attributing quests, princess favour and boosts
  separately. Back now closes only a sub-tab that is actually on screen.

## Source map
- app/src/main/assets/gamedata.json  - the tables extracted from the original APK (32 products,
  8 sites with 36-step price curves, 501 quests, boosts, estate levels). Regenerate from
  /downloads/crafting-kingdom-data.json or from the teardown at /tmp/ck.
- Data.kt   - parsing of those tables
- Game.kt   - state, integer-only economy maths, production, automation, selling, quest chains,
              ascension, save/load. Tuning object at the top holds every PLACEHOLDER value.
- MainActivity.kt - Compose UI, TalkBack semantics, self-voiced mode, gestures, live region

## Teardown artefacts (may be gone if /tmp was wiped)
/tmp/ck/apk              unzipped original APK
/tmp/ck/src              decompiled Assembly-CSharp (C# with empty method bodies)
/tmp/ck/gamedata.json    raw extracted tables
/tmp/ck/cpp2il_out       dummy DLLs used for the typetree reads
Original APK: /downloads/Crafting_Kingdom_Original_Unity.apk (87,253,067 bytes, md5 1d79a02672faec8846f48168a3f42ac4)

## Not yet done
- Not run on a device or emulator.
- Placeholders in Tuning: start gold, start storage, storage extension size and price,
  automation minutes, units per cycle, quests offered.
- Not built: princess, estate, boosts (5 slots, independent timers, additive), treasure chests,
  merchant, notifications, cloud save, offline catch-up beyond the tick loop.
- Open with James: save compatibility, free-unlock quirk, boost/reroll cost, per-minute rounding.

## Settled decisions (Dec 18, 8:30 AM, from James)
- Start fresh: no import of his existing save.
- Free-unlock quirk: fix it. Metal Parts, Pot and Fabric must behave like their siblings.
- Add NEW content: more products, their recipes, and a 14-deep sell quest chain for each.
- Quest chain ladder he specified: sell 100 = +10% sale prices at that site; 1,000 = automations
  and extra slots 15% cheaper; 5,000 = +5 min automation; 10,000 = produce two per cycle
  permanently; rest per the original tables.
- Boost activation and quest rerolls cost GOLD now, cheap early and scaling with progression.
- Princess favour resets 00:00 UTC.
- Estate can be paid in the products it wants OR a very large amount of gold.
- Five boost slots, independent timers per slot, duplicates additive.
- Gems, ads and in-app purchases removed entirely.

## Still unanswered by him
- Bag of Gold rounding: exact per-minute total (remainder carried) vs flat truncated ticks.
- Whether claiming the returned rerolled quest pays its reward a second time.

## Blocked on tooling
Real starting constants (gold, storage cap, extension size and price, automation minutes,
units per cycle, quests offered) live in scene objects. UnityPy typetree generation fails for
Gameplay and Database because GoogleMobileAds.Editor.dll is missing from the Cpp2IL output.
Options: build a stub assembly with the .NET SDK at /tmp/rev/dotnet and retry, or ask James for
the six numbers.

## 0.2 (Dec 18, 09:32)
In: original audio wired (24 effects + music ogg), Options screen (music/effects volume, notifications
toggle, export/import save), background WatchService with persistent notification, his real constants,
uniform ladder, 16 new products + 224 quests (48 products / 725 quests), three unlock fixes, reroll
pays once, quest categories.
Uploaded: CraftingKingdomAccess-0.2.apk (13.6 MB); 0.1 trashed.
Curves still mine: storage extension x1.5 per purchase from 300; reroll 50 x (sites+1) x (ascension+1);
music default 40, effects 80.
Not done: Indonesian text, princess, estate, boosts (5 slots), chests, merchant.

## 0.3 (Dec 18, 12:12)
In: his map order (City, Castle, Boosts, Princess, Estate, then 8 sites), random-position chests,
Princess screen (UTC-midnight gift, favour adds to sale prices), Estate screen (goods or gold route,
+10 storage per level), Boosts screen (5 slots, all 20 boosts, gold activation, additive stacking,
Bag of Gold remainder-carried per second), production sound loops while producing, finished chime only
on the focused slot, focus click and bounds sounds.
18 engine tests pass. Uploaded 0.3; 0.2 trashed.
Curves still mine: boost cost 200 x progress, boost duration 10 min, princess gift 100 x stamp,
estate gold route 50x goods worth, storage extension x1.5, reroll 50 x progress.
Not done: Indonesian, merchant, notifications for chest/princess, cloud save.

## 0.4 (Dec 18, 12:27)
In: boost display names fixed (Bag of Gold was listed as PrivateInvestor), chest chimes every
20 s while present (Tuning.CHEST_CHIME_MS), automation bought once per slot then free restarts
(Slot.automationOwned). 20 engine tests pass. Uploaded 0.4; 0.3 trashed.

## 0.5 (Dec 18, 12:32)
In: removed every contentDescription so each control announces once (AccessibilityAuditTest guards it),
chest chime only on the map screen, production loop tied to any producing slot at the site (not to
focus, which never existed under TalkBack), finished chime restored for the slot he last selected.
22 tests pass. Uploaded 0.5; 0.4 trashed.

## 0.6 (Dec 18, 12:51)
In: Sound.visible gate so nothing plays while the app is backgrounded (all sources), finished chime
requires being on that site with that slot selected and clears on navigation, chest loops continuously
on its own stream while on the map, quest categories gated by owned sites and unlocked recipes.
25 tests pass. Uploaded 0.6; 0.5 trashed.

## 0.7 (Dec 18, 12:52)
In: quest progress wired for every category (chests opened, boosts used, per-site slot counts,
products produced, ascensions, recipes, sites), progress clamped at target, claim opens exactly when
met, plus a test that fails if the data contains a quest type with no tracking. 31 tests pass.
Uploaded 0.7; 0.6 trashed.

## 0.8 (Dec 18, 13:26)
In: quest ladders keep completed steps with the next step beneath them (Engine.questBoard),
all nine boost quests pay +5 min boost duration instead of a slot, accumulating quests record a
baseline when they open so they start from zero (state, not deltas, for gold/storage/slots).
34 tests pass. Uploaded 0.8; 0.7 trashed.

## 0.9 (Dec 18, 16:22)
In: every spoken word moved into res/values/strings.xml (196 entries) behind Texts.s/Msg, so a
language drops in as res/values-<lang>/strings.xml with no code change. Engine returns Msg (text +
its own sound) instead of a sentence the UI had to guess a sound from. Glued fragments restructured
into whole sentences; the quest task phrase, quest reward phrase, quest_line, count_then_name and
list_separator remain pieces by design. Products gained `display` (14 were speaking internal ids:
Iron Ore, Weapons, Metal Parts, Leather Strips, Silver Bar, Copper Ore, Gold Bar, Silver Ore,
Fishing Rod, Diamond Ring, Gold Ore, Silver Necklace, Pots, Raw Diamonds) with `name` kept as the
save/data key. Tests read strings.xml through TestStrings; 40 tests pass, 6 new in LocalisationTest.
Uploaded 0.9; 0.8 trashed. Indonesian not wired: values-in/strings.xml is created only when the
words arrive, because an empty one blanks the UI.

## after 0.9 (Dec 18, 16:26)
Numbers written out in full per James: million / billion / trillion, never M, B or T. The three words
are strings (number_million/billion/trillion) so Indonesian gets juta / miliar from the same table.
This is in the tree, NOT in the 0.9 APK he holds; 0.9 still prints 1.2M. 40 tests pass.
Indonesian source material handed to main: original's Indonesian for 8 sites, 20 boosts, 32 of 48
products (16 have no original), the quest task/reward phrases, and a 63 direct / 88 related / 48
mine-alone mapping of the 199 strings. values-in/strings.xml deliberately still absent.

## 0.9.1 (Dec 18, 16:41)
Indonesian in, from James's approved text: res/values-in/strings.xml (254 entries) against English in
res/values/strings.xml (255). Names go through tables rather than being resource names: site_<Name>
and product_<Name>, resolved by Data.siteName / Data.displayOf, so the data file and the save keep
their internal names. app_name is English only. Numbers written out in both languages
(number_million/billion/trillion = juta/miliar/triliun). 42 tests pass; two new ones guard locale
parity (same keys, same placeholders) and format every Indonesian sentence to catch a bad slot.
Uploaded 0.9.1; 0.9 trashed. Verified in the APK with aapt2, not just the source.

## 0.9.2 (Dec 18, 17:46)
In: language row in Options (follow the phone -> English -> Indonesian), applied through
attachBaseContext in MainActivity and WatchService so the override covers notifications too, and
recreate() on change. Music and effects are adjustable slider nodes (progressBarRangeInfo +
setProgress, 10% steps) instead of up/down buttons; self-voiced mode drags the row to adjust and
speaks the value; the effects slider plays a click at the new level. Separate mute switches for
music and effects: mute never touches the stored level, so unmute restores it, and the Options
header shows the effective level. Muting effects stops running loops. 14 new strings written in
Indonesian by me (pending James's review). 47 tests pass; five new in OptionsTest.
Uploaded 0.9.2; 0.9.1 trashed (first trash call used a mangled id and 404'd, retried with the real one).

## Known gaps, for the next round

- The 1.5x price rule for slots past 36 lives in the Kotlin engine only; the Windows port (nvgt-port) does not carry it.
- nvgt-port/gamedata.json is a stale second copy of the tables (it differs from app/src/main/assets/gamedata.json); nothing reads it at build time, but regenerate ck_data.nvgt only from the Android file.
