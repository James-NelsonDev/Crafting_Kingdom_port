package com.instinct.craftingkingdom

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

/** A value he can change from the screen reader: swiping up and down on it moves it. */
class Adjustable(
    val value: Int,
    val min: Int = 0,
    val max: Int = 100,
    val step: Int = 10,
    val onChange: (Int) -> Unit,
    /** what the built-in voice says after a change; TalkBack speaks the value itself */
    val announce: (Int) -> String = { "" }
)

/**
 * A number he types himself, for amounts that no fixed step could cover. The value is read when
 * the screen is drawn, so a keystroke does not rebuild the whole screen.
 */
class TextInput(
    val value: () -> String,
    val onChange: (String) -> Unit
)

/**
 * What he has typed on the sell-an-amount screen. It lives outside the item list so that a
 * keystroke redraws only the field, and it is cleared whenever he picks a good to sell.
 */
object TypedAmount {
    var value by mutableStateOf("")
}

/**
 * When the last spoken line went out. The full-store cue reads it so it never talks over a line
 * that has just been said, which may be the storage-full line itself.
 */
class LastSaid {
    var at: Long = 0L
}

/**
 * Buying a site is the largest purchase in the game: the Jeweler is 30,000,000 gold against 1,000
 * for the Lumberyard, and it used to happen on one double tap with no confirmation and no "you
 * have". It takes two taps the way ascending and loading a save already do: the first arms that
 * site's row and the second buys it. Arming a second site moves the arming there rather than
 * buying the first, and leaving the map cancels it.
 */
class SiteGuard {
    var armed: String? = null
        private set

    /** true on the tap that buys: the second tap on the site that is already armed */
    fun tap(name: String): Boolean {
        if (armed == name) {
            armed = null
            return true
        }
        armed = name
        return false
    }

    fun cancel() {
        armed = null
    }
}

/**
 * The rule for a purchase big enough to be worth a second tap: at least a tenth of his gold, and at
 * least 1,000 gold.
 *
 * Two numbers, because either one alone is wrong at one end. A tenth of the purse is what makes a
 * purchase big whatever stage he is at, but on a small purse a tenth is a few coins, and the first
 * storage extension he ever buys would take two taps for 300 gold. The 1,000 floor is what keeps
 * his early game at one tap. A purchase he cannot afford is not armed either: there is nothing to
 * confirm, and the engine's own refusal is the answer he needs.
 */
object BigSpend {
    const val FLOOR = 1_000L

    fun needsTwoTaps(price: Long, gold: Long): Boolean {
        if (price <= 0L || price < FLOOR || price > gold) return false
        // the tenth rounded up, worked out without multiplying the price, so a big number cannot
        // overflow its way out of the guard
        val tenth = gold / 10L + if (gold % 10L > 0L) 1L else 0L
        return price >= tenth
    }
}

/** The line an armed purchase says: what it costs, and what he will have left. */
fun bigSpendAskLine(what: String, price: Long, gold: Long): String = Texts.s(
    R.string.big_spend_ask,
    what,
    Engine.fmt(price),
    Engine.fmt((gold - price).coerceAtLeast(0L))
)

/** the three rows the one purchase guard covers, each known by a key of its own */
const val SPEND_STORAGE = "storage"
const val SPEND_ESTATE_GOLD = "estate_gold"

/** the goods route spends goods rather than gold, so it arms on a key of its own */
const val SPEND_ESTATE_GOODS = "estate_goods"

fun boostSpendKey(boostId: String): String = "boost:" + boostId

/** a slot is bought at one site, so the site is part of the key */
fun slotSpendKey(site: String): String = "slot:" + site

/** a recipe is unlocked at one site for one good, so the site and the good are both in the key */
fun recipeSpendKey(location: String, productId: Int): String = "recipe:" + location + ":" + productId

/**
 * The guard on every purchase that clears [BigSpend], beside the one on a site.
 *
 * One guard for the whole game rather than one per screen, keyed by the row it was armed from: the
 * storage extension, a boost and the estate's gold route all spend on one tap today, and three
 * copies of this would let two of them stand armed at once. Arming a second row moves the arming
 * there instead of buying the first, leaving the screen cancels it, and the tap that spends always
 * clears it, so the next purchase of the same thing takes two taps and never three.
 */
class PurchaseGuard {
    var armed: String? = null
        private set

    /** true on the tap that spends: the second tap on the row that is already armed */
    fun tap(key: String, price: Long, gold: Long): Boolean {
        if (!BigSpend.needsTwoTaps(price, gold)) {
            armed = null
            return true
        }
        if (armed == key) {
            armed = null
            return true
        }
        armed = key
        return false
    }

    fun cancel() {
        armed = null
    }
}

/** One spoken line on a screen. The same list drives TalkBack and the built-in voice. */
class Item(
    val text: String,
    val isHeading: Boolean = false,
    val slotIndex: Int = -1,
    val locationName: String = "",
    val adjustable: Adjustable? = null,
    val textInput: TextInput? = null,
    val action: (() -> Unit)? = null
)

class Speech(ctx: Context) {
    private var tts: TextToSpeech? = null
    private var ready = false

    init {
        tts = TextToSpeech(ctx) { status -> ready = status == TextToSpeech.SUCCESS }
    }

    fun speak(text: String, interrupt: Boolean = true) {
        if (!ready) return
        val mode = if (interrupt) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        tts?.speak(text, mode, null, "ck")
    }

    fun stop() { tts?.stop() }

    fun shutdown() { tts?.stop(); tts?.shutdown(); tts = null }
}

fun talkBackRunning(ctx: Context): Boolean {
    val am = ctx.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
    return am.isEnabled && am.isTouchExplorationEnabled
}

/**
 * The sound of a full store.
 *
 * A store at its cap stops every slot in the game at once, and the only sign of it was one spoken
 * line in a bundled notice that can arrive twenty seconds late, at a moment when he may be reading
 * a quest chain. This is the cue that says it, the second tap that makes it unmistakable, and the
 * repeats while it stays full.
 *
 * It fires on the change, never on every tick: a slot that fills the store from ninety per cent to
 * the cap is still a change, and a store that is full for ten minutes is one warning and four
 * reminders, not six hundred. Nothing plays in the background, nothing plays in the first seconds
 * after opening, and nothing plays over a line that has just been spoken.
 */
object FullStore {

    /** the edge-of-the-list sound, reused because a full store is a boundary he has run into */
    const val CUE = "bounds_reached"

    /** the second tap, far enough behind the first to be heard as two */
    const val SECOND_CUE_MS = 220L

    /** opening the app: the away report is still being read, so nothing plays yet */
    const val OPEN_QUIET_MS = 3_000L

    /** a line that has just gone out may be the storage-full line itself */
    const val ANNOUNCE_QUIET_MS = 1_500L

    /** while it stays full, again this long after it first filled, and then silence */
    val REPEATS_SEC = longArrayOf(150L, 300L, 450L, 600L)

    /**
     * The state of one look at the store: whether it is full, since when, and how many reminders
     * have gone out. It is restored from the phone on opening, so a store that was already full
     * when the app was closed does not announce itself again the moment it is opened.
     */
    class Alarm {
        private var full = false
        private var fullSince = 0L
        private var repeats = 0

        /** whether the store was already full at the last look, which is what survives a reopen */
        fun wasFull(): Boolean = full

        /** the store was full when the app last ran: it is known, not news */
        fun restore(wasFull: Boolean, now: Long) {
            full = wasFull
            fullSince = now
            repeats = 0
        }

        /**
         * One look. The result is the delays, from now, at which the cue should play; an empty list
         * is silence. The state only moves when the cue actually goes out, so a transition that is
         * held back for one tick still fires on the next quiet one instead of being lost.
         */
        fun tick(
            used: Int,
            cap: Int,
            now: Long,
            openedAt: Long,
            lastSaidAt: Long,
            foreground: Boolean
        ): List<Long> {
            if (cap <= 0 || used < cap) {
                // empty room again: the next time it fills is a new warning
                full = false
                fullSince = 0L
                repeats = 0
                return emptyList()
            }
            // his standing rule: nothing plays when the app is not in front
            if (!foreground) return emptyList()
            if (now - openedAt < OPEN_QUIET_MS) return emptyList()
            // a line has just been said and the storage-full line may be inside it
            if (now - lastSaidAt < ANNOUNCE_QUIET_MS) return emptyList()
            if (!full) {
                full = true
                fullSince = now
                repeats = 0
                return listOf(0L, SECOND_CUE_MS)
            }
            if (repeats >= REPEATS_SEC.size) return emptyList()
            if (now - fullSince >= REPEATS_SEC[repeats] * 1000L) {
                repeats++
                return listOf(0L, SECOND_CUE_MS)
            }
            return emptyList()
        }
    }
}

/**
 * Whether the store was already full at the last look, kept on the phone rather than in the save.
 *
 * The save belongs to the engine this round, and what has to survive is a reopen, which is the
 * phone's own settings and not the round: without it, opening the app with a full store replays
 * the first warning, which is worse than the silence it replaces.
 */
object FullStoreMemory {
    private const val FILE = "ck_full_store"
    private const val KEY = "wasFull"

    fun wasFull(ctx: Context): Boolean =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY, false)

    fun remember(ctx: Context, full: Boolean) =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY, full).apply()
}

class MainActivity : ComponentActivity() {

    private lateinit var speech: Speech
    private lateinit var sound: Sound
    /**
     * Where he went and when he came back. It lives with the activity rather than the round,
     * because a return is about this app's life and not about the game he is playing.
     */
    private val resumeWatch = ResumePath.Watch()
    /** the cycles that finished while the app was in the background, named once on his return */
    private val background = BackgroundTally()
    /** the alert's action, when this launch or this moment came from pressing it */
    private val alertPress = mutableStateOf<AlertPress?>(null)
    /**
     * True on the first resume after Android rebuilt this screen, which is not the same thing as
     * him coming back to the game: a language change rebuilds it, and that must not turn the
     * sound back on in a phone whose headphones are still in his pocket.
     */
    private var rebuilt = false

    private val askNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(localised(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Texts.install(this)
        Data.load(this)
        // the first open of a day copies the save exactly as the last build left it, before anything
        // reads it, migrates it or writes it: a copy taken after that would be of this build's own work
        Engine.snapshot(File(filesDir, "game.json"), Engine.copiesDir(filesDir), System.currentTimeMillis())
        // the first time a build opens the save, keep the save as the old build left it
        val version = runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull()
        Engine.backupForVersion(File(filesDir, "game.json"), version.orEmpty())
        // a crash writes the round and keeps one line saying what went wrong
        CrashGuard.install(
            save = { Engine.save(this, it) },
            version = version.orEmpty(),
            write = { CrashGuard.record(this, it) }
        )
        // only a real creation takes a press off the launch intent: a screen rebuilt after the
        // process died is not a second press, and its token was spent the first time anyway
        if (savedInstanceState == null) alertPress.value = AlertAction.take(intent)
        rebuilt = savedInstanceState != null
        speech = Speech(this)
        // only an open of the game clears the headphones having come out
        sound = Sound(this, freshStart = savedInstanceState == null)
        sound.start()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    App(speech, sound, alertPress, resumeWatch, background)
                }
            }
        }
    }

    /**
     * A press while the game is already open: the alert's action brings this activity to the front
     * and the sale happens in it, said out loud, never behind its back in the watcher.
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        AlertAction.take(intent)?.let { alertPress.value = it }
    }

    override fun onPause() {
        super.onPause()
        AppLifecycle.inForeground = false
        // whatever is still unwritten goes to disk now, before anything else happens
        SaveOnPause.run()
        // the moment he left is the moment the report on his return is measured from
        resumeWatch.left(System.currentTimeMillis())
        speech.stop()
        sound.pauseAll()
        if (Settings.notifications(this)) WatchService.start(this)
    }

    override fun onResume() {
        super.onResume()
        AppLifecycle.inForeground = true
        sound.resumeAll(fresh = !rebuilt)
        rebuilt = false
        WatchService.stop(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        speech.shutdown()
        sound.release()
    }
}

sealed class Screen {
    object Map : Screen()
    data class Location(val name: String) : Screen()
    data class Picker(val location: String, val slot: Int) : Screen()
    object City : Screen()
    object SellPick : Screen()
    data class SellAmount(val productId: Int) : Screen()
    object Castle : Screen()
    object Princess : Screen()
    object Estate : Screen()
    object Boosts : Screen()
    object Options : Screen()
    /** the copies of the save, and going back to one of them */
    object Restore : Screen()
    /** the last ten things the game said, and the row that says the last one again */
    object Messages : Screen()
    /** a save from a newer build is on the phone: he chooses what happens next, nothing is written */
    object NewerSave : Screen()
    object Codex : Screen()
    object Statistics : Screen()
    object Help : Screen()
}

@Composable
fun App(
    speech: Speech,
    sound: Sound,
    alertPress: MutableState<AlertPress?>,
    resume: ResumePath.Watch = ResumePath.Watch(),
    background: BackgroundTally = BackgroundTally()
) {
    val ctx = LocalContext.current
    val loaded = remember { Engine.load(ctx) }
    var state by remember { mutableStateOf(loaded.state) }
    // a save from a newer build puts the choice in front of everything else
    var stack by remember {
        mutableStateOf(listOf<Screen>(if (loaded.newerVersion != null) Screen.NewerSave else Screen.Map))
    }
    var focusIndex by remember { mutableIntStateOf(0) }
    var announcement by remember { mutableStateOf(loaded.note?.text() ?: "") }
    // false until the opening sequence has caught up and taken any press, so a press that arrives
    // mid-way is not handled twice
    var entryDone by remember { mutableStateOf(false) }
    var revision by remember { mutableIntStateOf(0) }
    var questCategory by remember { mutableStateOf(Settings.questCategory(ctx)) }
    // where the codex is browsing, kept beside the quest category so a swipe away and back stays
    // put, and kept on the phone so closing the game does not lose it either
    var codexSection by remember { mutableStateOf(Settings.codexSection(ctx)) }
    var codexSite by remember { mutableStateOf(Settings.codexSite(ctx, Settings.codexSection(ctx))) }
    // what he has typed into the codex find row. A search is a question he asked once and not a
    // place he was in, so this one is deliberately not remembered: it opens empty
    var codexQuery by remember { mutableStateOf("") }
    val ascendGuard = remember { AscendGuard() }
    var ascendRevision by remember { mutableIntStateOf(0) }
    val importGuard = remember { AscendGuard() }
    var importRevision by remember { mutableIntStateOf(0) }
    // the copy the first tap has armed, by the day it was taken: only that copy can be restored
    var restoreArmed by remember { mutableStateOf<String?>(null) }
    var restoreRevision by remember { mutableIntStateOf(0) }
    val restoreLocale = remember { copyLocale(shownLanguage(ctx)) }
    val buyGuard = remember { SiteGuard() }
    var buyRevision by remember { mutableIntStateOf(0) }
    // one guard for every purchase that clears BigSpend, whichever screen it is on
    val spendGuard = remember { PurchaseGuard() }
    var spendRevision by remember { mutableIntStateOf(0) }
    var focusedSlot by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var selectedSlot by remember { mutableStateOf<Pair<String, Int>?>(null) }
    // the one sentence a new player gets on the map heading, kept on the phone so it survives a
    // restart of the app until the ladder is finished
    var onboardStep by remember { mutableIntStateOf(Onboarding.step(ctx, loaded.state)) }
    // TalkBack can be switched on or off while he is playing, so this is not read once and kept
    val selfVoicedState = remember { mutableStateOf(!talkBackRunning(ctx)) }
    val selfVoiced = selfVoicedState.value
    DisposableEffect(Unit) {
        val am = ctx.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
        val listener = AccessibilityManager.AccessibilityStateChangeListener {
            selfVoicedState.value = !talkBackRunning(ctx)
        }
        am?.addAccessibilityStateChangeListener(listener)
        onDispose { am?.removeAccessibilityStateChangeListener(listener) }
    }
    val announcer = remember { Announcer(ctx) }
    val notices = remember { Notices() }
    // a store at its cap stops every slot, and the one line about it can arrive twenty seconds late
    val openedAt = remember { System.currentTimeMillis() }
    val fullAlarm = remember {
        // the store was already full when he last looked: opening the app is not a new warning
        FullStore.Alarm().also { it.restore(FullStoreMemory.wasFull(ctx), System.currentTimeMillis()) }
    }
    // when the last line went out, so the cue never lands on top of one
    val lastSaid = remember { LastSaid() }
    // when he last touched the screen. A routine line is held while he is still playing, because a
    // line being spoken is his own tap's answer queued behind it
    var lastTapAt by remember { mutableLongStateOf(0L) }
    fun tapped() {
        lastTapAt = System.currentTimeMillis()
    }

    /**
     * A message that has just happened: it goes to the screen reader as an announcement, straight
     * away and without moving its focus, and it stays in the line at the top of the screen so he
     * can read it again. With no screen reader running the app says it itself.
     */
    fun speakNow(text: String, spoken: String = text) {
        if (text.isBlank()) return
        // the row keeps the whole line; only what is said out loud may be shorter than it
        announcement = text
        // and every line that is said can be heard again: the buffer is the only place the words
        // survive once the next message overwrites the row
        Messages.note(text, spoken, System.currentTimeMillis())
        lastSaid.at = System.currentTimeMillis()
        // the announcement goes out whenever any accessibility service is listening
        announcer.announce(spoken)
        // and the app speaks for itself when there is no screen reader to do it, which is also what
        // covers a service that is enabled but is not a screen reader
        if (Announcement.route(spoken, screenReaderOn = !selfVoiced) == AnnounceRoute.SELF_VOICE) {
            speech.speak(spoken)
        }
    }

    // A line about something that happened on its own is held for a moment, so it never cuts him
    // off in the middle of a sentence he asked for. Anything he did himself is said at once and
    // drops a line that is still waiting, because by then it is out of date.
    var routine by remember { mutableStateOf<String?>(null) }

    /** the words a held line is said in, when they are not the row's own */
    var routineSpoken by remember { mutableStateOf<String?>(null) }

    fun say(text: String, urgency: Urgency = Urgency.NOW, spoken: String? = null) {
        if (text.isBlank()) return
        if (urgency == Urgency.LATER) {
            // it lands in the row now, even if something he does drops it before it is spoken
            announcement = text
            routine = text
            routineSpoken = spoken
            return
        }
        routine = null
        routineSpoken = null
        speakNow(text, spoken ?: text)
    }

    // The moment the headphones come out the game goes quiet, and this is the only word it says
    // about it: one line through the same announcement as everything else, so there is no new row
    // to dismiss and nothing new to learn. The music comes back where it stopped when they are in
    // again, or when he moves a volume slider in Options, or when he opens the game afresh.
    DisposableEffect(sound) {
        sound.onHeadphonesPulled = { say(Texts.s(R.string.headphones_pulled)) }
        onDispose { sound.onHeadphonesPulled = null }
    }

    LaunchedEffect(routine, lastTapAt) {
        val held = routine ?: return@LaunchedEffect
        // every tap restarts this wait, so a routine line is said when he stops and never between
        // his tap and its answer
        val wait = Announcement.holdMs(Urgency.LATER, System.currentTimeMillis() - lastTapAt)
        if (wait > 0L) delay(wait)
        if (routine == held) {
            val spoken = routineSpoken
            routine = null
            routineSpoken = null
            speakNow(held, spoken ?: Announcement.cap(held))
        }
    }

    // One writer, off the drawing thread: an action marks the round as changed and moves on, and a
    // burst of changes becomes one write. A save that fails is said out loud instead of vanishing.
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val saveWriter = remember {
        SaveWriter(
            // the round is read here, on the drawing thread, and handed to the writer as text
            snapshot = { state.toJson().toString() },
            write = { json -> if (loaded.readOnly) true else Engine.saveText(ctx, json) },
            post = { block -> mainHandler.post(block) },
            onFailure = { say(Msg(R.string.save_failed, sound = "error").text()) }
        )
    }

    fun persist() { saveWriter.markDirty() }

    // the crash handler writes this round, not one from an older screen, and never over a newer save
    CrashGuard.live = state
    CrashGuard.maySave = !loaded.readOnly

    DisposableEffect(Unit) {
        // the moment he leaves is the moment the next visit is measured from
        SaveOnPause.register {
            state.lastOpenMs = System.currentTimeMillis()
            saveWriter.saveNow()
        }
        onDispose {
            SaveOnPause.clear()
            saveWriter.stop()
        }
    }

    /** the engine says what happened and which sound belongs to it; nothing is guessed from words */
    fun act(result: Msg) {
        val text = result.text()
        say(text, result.urgency, result.spoken)
        // a sale stays takeable-back until he does something else; the sale itself and the undo
        // are the only two answers that leave the record standing
        Engine.clearLastSaleUnless(state, result.keepsLastSale)
        revision++
        persist()
        sound.play(result.sound)
    }

    // Opening the game: a save that had to fall back is said, then everything that happened while
    // the app was shut is caught up and said in one line, and only then does the clock take over.
    // The catch-up tick says nothing on its own, so he hears the report once instead of a report
    // followed by a burst of finished lines.
    LaunchedEffect(Unit) {
        // a newer save is a question for him first, so nothing is caught up behind the question
        if (loaded.newerVersion == null) {
            val now = System.currentTimeMillis()
            val lastOpen = state.lastOpenMs
            // A phone whose clock moved back is caught here, before anything is caught up from it:
            // every timer is moved by the same amount so it keeps the time it had left, and the
            // line that comes back is a finished sentence, so it joins the report instead of
            // replacing it. A clock that is right returns null and nothing is said.
            val clockMoved = Engine.reanchor(state, now, lastOpen)
            Engine.ensureBaselines(state)
            val caughtUp = Engine.tick(state, now)
            Engine.tickBoosts(state, now)
            Engine.tickChest(state, now)
            // the alert's own action, before the report and against the save as it is now: the
            // press sells the store it was about, or says why it sold nothing
            val pressed = alertPress.value?.let { press ->
                alertPress.value = null
                AlertAction.perform(AlertToken.store(ctx), state, press.token)?.let { result ->
                    AlertAction.dismiss(ctx)
                    result.text()
                }
            }
            val away = AwayReport.build(state, now, lastOpen, caughtUp?.finished ?: 0)?.text()
            // the away report has said what happened while the app was shut, so the notices start here
            notices.reset()
            state.lastOpenMs = now
            revision++
            persist()
            // the clock notice, the report and a save that had to be rolled back are one
            // utterance, so the second cannot cut the first off and all of them are left in the
            // row. A press answers what he just did, so it is said before any of them.
            val report = listOfNotNull(clockMoved, away, loaded.note?.text())
            val both = listOfNotNull(pressed) + report
            if (both.isNotEmpty()) say(AwayReport.together(both))
        } else {
            loaded.note?.let { say(it.text()) }
        }
        entryDone = true
    }

    /**
     * A press that arrives while the game is already open. It is handled on its own, without an
     * away report, because nothing was missed; the token makes it impossible for this and the entry
     * path to both act on one press.
     */
    val waitingPress = alertPress.value
    LaunchedEffect(waitingPress?.token, entryDone) {
        val press = waitingPress ?: return@LaunchedEffect
        if (!entryDone) return@LaunchedEffect
        alertPress.value = null
        AlertAction.perform(AlertToken.store(ctx), state, press.token)?.let { result ->
            AlertAction.dismiss(ctx)
            say(result.text())
            revision++
            persist()
        }
    }

    fun exportSave(): Msg {
        val json = state.toJson().toString()
        val dir = ctx.getExternalFilesDir(null) ?: ctx.filesDir
        val f = File(dir, "CraftingKingdomSave.json")
        return runCatching {
            f.writeText(json)
            val cb = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cb.setPrimaryClip(ClipData.newPlainText(Texts.s(R.string.clipboard_label), json))
            Msg(R.string.save_written, listOf(f.absolutePath))
        }.getOrElse { Msg(R.string.save_write_failed, listOf(it.message ?: ""), "error") }
    }

    fun exportProblem(problem: String): Msg {
        val dir = ctx.getExternalFilesDir(null) ?: ctx.filesDir
        val f = File(dir, "CraftingKingdomProblem.txt")
        return runCatching {
            f.writeText(problem)
            val cb = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cb.setPrimaryClip(ClipData.newPlainText(Texts.s(R.string.clipboard_label), problem))
            Msg(R.string.last_problem_exported, listOf(f.absolutePath))
        }.getOrElse { Msg(R.string.save_write_failed, listOf(it.message ?: ""), "error") }
    }

    fun importSave(): Msg {
        val cb = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text = cb.primaryClip?.getItemAt(0)?.coerceToText(ctx)?.toString()
            ?: return Msg(R.string.clipboard_empty, sound = "error")
        return runCatching {
            val pasted = org.json.JSONObject(text)
            val version = GameState.versionOf(pasted)
            if (version > GameState.SAVE_VERSION) {
                return Msg(R.string.import_newer, listOf(version), "error")
            }
            state = GameState.fromJson(GameState.migrate(pasted, version))
            // a loaded round is not news: the next look is its baseline
            notices.reset()
            revision++
            persist()
            Msg(R.string.save_loaded)
        }.getOrElse { Msg(R.string.clipboard_not_save, sound = "error") }
    }

    /**
     * Puts a copy back.
     *
     * The round is put in place here and marked, so it goes through the same writer every other
     * save goes through. Writing the copy straight to the file instead would leave the game in
     * memory on the round he restored away from, and the next tick would save that one back over
     * the top of it.
     */
    fun restoreCopy(copy: Engine.DailyCopy): Msg {
        val r = Engine.restore(copy.file)
        val back = r.state ?: return Msg(
            if (r.problem == Engine.CopyProblem.Newer) R.string.restore_failed_newer
            else R.string.restore_failed_unreadable,
            sound = "error"
        )
        state = back
        // a restored round is not news: the next look is its baseline, and its own clock starts now
        notices.reset()
        state.lastOpenMs = System.currentTimeMillis()
        revision++
        persist()
        return Msg(
            R.string.restore_done,
            listOf(
                copyDate(copy.day, restoreLocale),
                state.ascensions + 1,
                Engine.fmt(state.gold),
                state.estateLevel
            )
        )
    }

    /** The first tap arms one copy and says what it would throw away; the second one puts it back. */
    fun restoreTap(copy: Engine.DailyCopy) {
        if (restoreArmed == copy.day) {
            restoreArmed = null
            restoreRevision++
            act(restoreCopy(copy))
        } else {
            restoreArmed = copy.day
            restoreRevision++
            say(restoreAskText(copy, state, restoreLocale))
        }
    }

    fun restoreCancel() {
        restoreArmed = null
        restoreRevision++
    }

    // clock: production, boosts, chests, offline catch-up
    LaunchedEffect(Unit) {
        while (true) {
            val now = System.currentTimeMillis()
            // While he is in another app the game keeps ticking and keeps writing the save, because
            // that file is what the watcher reads to decide the store is full: a paused loop would
            // make a store that fills behind the app invisible to it. Nothing is said, no house rule
            // fires, and what finished is tallied for the report on his return.
            if (!AppLifecycle.inForeground) {
                val step = BackgroundTick.step(state, now)
                background.add(step.finished)
                if (step.changed) {
                    revision++
                    persist()
                }
                kotlinx.coroutines.delay(1000)
                continue
            }
            // A return is not an open. The cold open already says its own report, so only a game
            // that actually left the front gets here, and it is caught up and said in one line.
            // The live tick below is skipped for this second, which is what keeps the finishes in
            // the report from being said a second time by the tick that lands on them.
            val back = resume.arrived(now)
            if (back !is ResumePath.Return.First) {
                // the tally is spent here whether or not there is anything to say, so a second
                // return cannot name the same cycles again
                val away = ResumePath.report(state, now, state.lastOpenMs, background.take())?.text()
                // the report has said what happened while he was away, so the notices start here
                notices.reset()
                state.lastOpenMs = now
                revision++
                persist()
                if (away != null) say(away)
                kotlinx.coroutines.delay(1000)
                continue
            }
            Engine.ensureBaselines(state)
            // the live tick, never the catch-up one: the two house rules act only while the app is
            // open and in front, and the catch-up path above stays Engine.tick so neither rule can
            // act on time the app was shut
            val r = Engine.tickLive(state, now, AppLifecycle.inForeground)
            val boostGold = Engine.tickBoosts(state, now)
            Engine.tickChest(state, now)
            if (stack.last() is Screen.Map && Engine.chestAvailable(state, now)) sound.startChestLoop()
            else sound.stopChestLoop()
            if (r != null || boostGold > 0L) {
                revision++
                persist()
                if (r != null) {
                    // a quiet tick has nothing to say: automation finishing a cycle is not news
                    if (r.message != null) say(r.message.text(), r.message.urgency, r.message.spoken)
                    // a rule sale and a finished cycle can land in the same second, so both are
                    // said: the rule's line is a routine one, so it waits instead of cutting off
                    // the line just said
                    r.houseRule?.let { say(it.text(), it.urgency, it.spoken) }
                    // a slot finishing on the site he is looking at says so
                    val finishedHere = (stack.last() as? Screen.Location)?.let { site ->
                        r.slots.any { it.first == site.name }
                    } == true
                    if (finishedHere) sound.play("production_finished")
                }
            } else if (stack.last() is Screen.Location) {
                revision++
            }
            // the time he has played, and a new best, kept as he goes. Sitting in the background
            // is not playing, so the clock stops counting for him the moment the app leaves the front
            if (AppLifecycle.inForeground && Engine.noteSecond(state)) persist()
            // everything that changed while he was looking elsewhere, as one line
            notices.diff(state, now, onMap = stack.last() is Screen.Map)?.let { say(it.text(), it.urgency) }
            // a record he has just beaten is said here, once, with the other things that happened
            // on their own, and as a routine line so it waits for a quiet moment
            Records.takeBeat(state)?.let { say(it.text(), Urgency.LATER) }
            // a full store silently stops every slot, so it gets a sound that comes back. It fires on
            // the change, is silent in the background and in the first seconds after opening, and
            // never lands on top of a line that has just been said.
            val cue = fullAlarm.tick(
                used = state.storageUsed(),
                cap = state.storageCap,
                now = now,
                openedAt = openedAt,
                lastSaidAt = lastSaid.at,
                foreground = AppLifecycle.inForeground
            )
            for (delayMs in cue) mainHandler.postDelayed({ sound.play(FullStore.CUE) }, delayMs)
            // the flag survives a save and a reopen, so opening the app while full says nothing
            if (fullAlarm.wasFull() != FullStoreMemory.wasFull(ctx)) {
                FullStoreMemory.remember(ctx, fullAlarm.wasFull())
            }
            kotlinx.coroutines.delay(1000)
        }
    }

    val screen = stack.last()

    // the copies are read from their folder when the screen that lists them is in front, and again
    // after a restore, so the list is the folder and never a memory of it
    val restoreCopies = remember(screen, restoreRevision) {
        Engine.snapshots(Engine.copiesDir(ctx.filesDir))
    }

    // a real event in the round moves the ladder on, and the step is kept for the next launch
    LaunchedEffect(revision) {
        val reached = Onboarding.reached(state)
        if (reached > onboardStep) {
            onboardStep = reached
            Onboarding.remember(ctx, reached)
        }
    }

    val items: List<Item> = remember(
        revision, screen, questCategory, codexSection, codexSite, ascendRevision, importRevision, buyRevision,
        spendRevision, onboardStep, restoreRevision, restoreArmed,
        codexQuery,
        // the Sell row quotes the typed amount, so the rows are rebuilt as he types
        TypedAmount.value
    ) {
        buildItems(
            state, screen, questCategory, ctx, ::act,
            ascendArmed = ascendGuard.armed,
            ascendTap = {
                if (ascendGuard.tap()) act(Engine.ascend(state))
                ascendRevision++
            },
            ascendCancel = {
                ascendGuard.cancel()
                ascendRevision++
            },
            importArmed = importGuard.armed,
            importTap = {
                if (importGuard.tap()) act(importSave())
                importRevision++
            },
            importCancel = {
                importGuard.cancel()
                importRevision++
            },
            buyArmed = buyGuard.armed,
            buyTap = { name ->
                if (buyGuard.tap(name)) act(Engine.openLocation(state, name))
                buyRevision++
            },
            spendArmed = spendGuard.armed,
            spendTap = { key, price, what, spend ->
                if (spendGuard.tap(key, price, state.gold)) {
                    spend()
                } else {
                    // the first tap never spends: it says the price and what he will have left, and
                    // the row he is on says the same words until he taps it again
                    act(Msg(R.string.big_spend_ask, listOf(what, Engine.fmt(price), Engine.fmt((state.gold - price).coerceAtLeast(0L)))))
                }
                spendRevision++
            },
            // the goods route is a purchase of its own: same guard, its own key, and its own words,
            // because it spends the goods he made rather than the gold he has
            goodsArmed = spendGuard.armed == SPEND_ESTATE_GOODS,
            goodsTap = { price, spend ->
                if (spendGuard.tap(SPEND_ESTATE_GOODS, price, state.gold)) {
                    spend()
                } else {
                    act(Msg(R.string.big_spend_estate_goods_ask))
                }
                spendRevision++
            },
            selectCategory = { c ->
                questCategory = c
                // written here, on the change, and not on the way out: a process killed in the
                // background never reaches a close, and this is the row he just picked
                Settings.setQuestCategory(ctx, c)
                revision++
            },
            exportSave = ::exportSave,
            importSave = ::importSave,
            restore = RestoreNav(restoreCopies, restoreArmed, restoreLocale, ::restoreTap, ::restoreCancel),
            repeatLine = { say(it) },
            exportProblem = ::exportProblem,
            applyVolumes = { sound.applyVolumes() },
            previewSound = { sound.play("click") },
            navigate = { s -> sound.play("popup_open"); stack = stack + s },
            amount = { TypedAmount.value },
            setAmount = {
                tapped()
                TypedAmount.value = it
            },
            codex = CodexNav(
                section = codexSection,
                site = codexSite,
                selectSection = { section ->
                    codexSection = section
                    // the site only means anything in the goods, so a section change drops it
                    codexSite = Remembered.NO_SITE
                    Settings.setCodexSection(ctx, section)
                    Settings.setCodexSite(ctx, Remembered.NO_SITE)
                    revision++
                    // choosing used to be silent: no sound, nothing said, and the row he pressed gone
                    sound.play("button_tap")
                    say(Texts.s(R.string.codex_chosen, Codex.sectionName(section)))
                },
                selectSite = { site ->
                    codexSite = site
                    Settings.setCodexSite(ctx, site)
                    revision++
                    sound.play("button_tap")
                    // going back out of a site names the section, not an empty site
                    val name = if (site.isBlank()) Codex.sectionName(codexSection) else Data.siteName(site)
                    say(Texts.s(R.string.codex_chosen, name))
                },
                query = { codexQuery },
                setQuery = {
                    tapped()
                    codexQuery = it
                }
            ),
            newerVersion = loaded.newerVersion,
            playAnyway = { stack = listOf(Screen.Map) },
            exitApp = { (ctx as? android.app.Activity)?.finish() },
            onboard = onboardStep
        )
    }

    var firstScreen by remember { mutableStateOf(true) }

    LaunchedEffect(screen) {
        focusIndex = 0
        // name the screen he has landed on and put him on its heading: with a screen reader there
        // was otherwise only the sound of the list being swapped. The built-in voice already reads
        // the heading as the first row, so it is not said a second time there.
        if (firstScreen) {
            firstScreen = false
        } else if (!selfVoiced) {
            // name the screen he has landed on. Nothing in this Compose version can move TalkBack's
            // own focus to the heading, so the announcement is the only thing that names it.
            items.firstOrNull { it.isHeading }?.let { announcer.announce(it.text) }
        }
        if (screen !is Screen.Location) selectedSlot = null
        // walking away from the castle cancels a half pressed ascend, and from options a half
        // pressed load
        ascendGuard.cancel()
        importGuard.cancel()
        restoreArmed = null
        // a site armed for purchase is disarmed by walking away, like the two above
        buyGuard.cancel()
        ascendRevision++
        buyRevision++
        // and so is a purchase waiting for its second tap
        spendGuard.cancel()
        spendRevision++
    }

    LaunchedEffect(focusIndex, items.size, screen) {
        val it = items.getOrNull(focusIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0)))
        focusedSlot = if (it != null && it.slotIndex >= 0) it.locationName to it.slotIndex else null
    }

    LaunchedEffect(focusIndex, items.size) {
        if (selfVoiced && items.isNotEmpty()) {
            val i = focusIndex.coerceIn(0, items.size - 1)
            speech.speak(items[i].text)
        }
    }

    // The production loop plays while anything at the site he is on is producing, and the finish
    // sound plays when a slot there finishes. That is his decision, made after hearing both: the
    // original follows the cursor, but TalkBack's focus cannot be observed from this app, so a sound
    // that followed it would be a guess. The site-wide sound is the one that ships, and the slot he
    // sets by hand was offered and turned down. Do not change this without asking him again.
    val siteNow = (screen as? Screen.Location)?.name
    val siteIsProducing = siteNow
        ?.let { state.locations[it]?.slots?.any { slot -> slot.producing } } == true
    LaunchedEffect(screen, revision, siteIsProducing, siteNow) {
        if (siteIsProducing && siteNow != null) sound.startProductionLoop(productionSoundFor(siteNow))
        else sound.stopProductionLoop()
    }

    BackHandler(enabled = stack.size > 1) {
        sound.play("popup_close")
        stack = stack.dropLast(1)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .pointerInput(selfVoiced, items, focusIndex) {
                if (!selfVoiced) return@pointerInput
                detectDragGestures(
                    onDragEnd = { },
                    onDrag = { change, drag ->
                        change.consume()
                        if (abs(drag.x) > abs(drag.y) && abs(drag.x) > 12f) {
                            val next = if (drag.x > 0) focusIndex - 1 else focusIndex + 1
                            if (next < 0 || next > items.size - 1) sound.play("bounds_reached")
                            focusIndex = next.coerceIn(0, items.size - 1)
                            sound.play("focus_enter")
                        } else if (abs(drag.y) > 40f) {
                            focusIndex = if (drag.y > 0) 0 else (items.size - 1).coerceAtLeast(0)
                            sound.play("focus_enter")
                        }
                    }
                )
            }
            .pointerInput(selfVoiced, items, focusIndex) {
                if (!selfVoiced) return@pointerInput
                detectTapGestures(onDoubleTap = { tapped(); items.getOrNull(focusIndex)?.action?.invoke() })
            }
    ) {
        // The last thing that happened, kept on screen so it can be read again. It is said by the
        // announcement, not by a live region: a live region here would speak every message twice.
        if (announcement.isNotEmpty()) {
            Text(
                text = announcement,
                fontSize = 1.sp,
                modifier = Modifier.fillMaxWidth()
            )
        }
        items.forEachIndexed { index, item ->
            val isFocused = selfVoiced && index == focusIndex
            val label = if (isFocused) Texts.s(R.string.item_selected, item.text) else item.text
            if (item.adjustable != null) {
                val a = item.adjustable
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .semantics(mergeDescendants = true) {
                            // one node: the label, the value and the adjustable role, spoken once
                            progressBarRangeInfo = ProgressBarRangeInfo(
                                a.value.toFloat(),
                                a.min.toFloat()..a.max.toFloat(),
                                steps = ((a.max - a.min) / a.step) - 1
                            )
                            setProgress { target ->
                                tapped()
                                val stepped = (((target.roundToInt() - a.min).toFloat() / a.step).roundToInt() * a.step) + a.min
                                val v = stepped.coerceIn(a.min, a.max)
                                a.onChange(v)
                                val said = a.announce(v)
                                if (selfVoiced && said.isNotEmpty()) speech.speak(said)
                                true
                            }
                        }
                        .pointerInput(a.value) {
                            if (selfVoiced) {
                                detectDragGestures { change, drag ->
                                    change.consume()
                                    if (abs(drag.y) > 24f) {
                                        tapped()
                                        val down = drag.y > 0
                                        val next = (if (down) a.value - a.step else a.value + a.step)
                                            .coerceIn(a.min, a.max)
                                        if (next != a.value) {
                                            a.onChange(next)
                                            val said = a.announce(next)
                                            if (said.isNotEmpty()) speech.speak(said)
                                        } else sound.play("bounds_reached")
                                    }
                                }
                            }
                        }
                ) {
                    Text(text = label, fontSize = 20.sp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .height(6.dp)
                            .background(MaterialTheme.colorScheme.outline)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((a.value.toFloat() / a.max).coerceIn(0f, 1f))
                                .height(6.dp)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            } else if (item.textInput != null) {
                val t = item.textInput
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(text = label, fontSize = 20.sp)
                    BasicTextField(
                        value = t.value(),
                        onValueChange = t.onChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            fontSize = 24.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    )
                }
            } else if (item.action != null) {
                TextButton(
                    onClick = {
                        tapped()
                        if (selfVoiced) focusIndex = index
                        if (item.slotIndex >= 0) selectedSlot = item.locationName to item.slotIndex
                        item.action.invoke()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // the visible text is the only label, so the screen reader says it once
                    Text(text = label, fontSize = 20.sp)
                }
            } else {
                Text(
                    text = label,
                    fontSize = if (item.isHeading) 24.sp else 20.sp,
                    fontWeight = if (item.isHeading) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .then(if (item.isHeading) Modifier.semantics { heading() } else Modifier)
                )
            }
        }
    }
}

private fun productionSoundFor(location: String): String = when (location) {
    "Farm" -> "production_farm"
    "Quarry" -> "production_quarry"
    "Lumberyard" -> "production_lumberyard"
    else -> "production"
}

fun languageName(tag: String): String = when (tag) {
    LANG_INDONESIAN -> Texts.s(R.string.lang_indonesian)
    else -> Texts.s(R.string.lang_english)
}

fun categoryName(category: String): String = when (category) {
    "All" -> Texts.s(R.string.cat_all)
    "Selling" -> Texts.s(R.string.cat_selling)
    "Boosts" -> Texts.s(R.string.cat_boosts)
    "Gold" -> Texts.s(R.string.cat_gold)
    "Chests" -> Texts.s(R.string.cat_chests)
    "Storage" -> Texts.s(R.string.cat_storage)
    "Automations" -> Texts.s(R.string.cat_automations)
    "Slots" -> Texts.s(R.string.cat_slots)
    else -> category
}

/**
 * The one sentence a brand new player gets on the map heading. It names the next thing to do and
 * nothing else, so the first screen is not a wall of numbers with no way in.
 *
 * It is a ladder of six steps, and each one is left behind by a real event in the save rather than
 * by a clock: the site bought, the product chosen, the first production started, the first sale,
 * the first automation, the first storage extension. At the last step there is nothing left to say
 * and the heading is the heading again. A save that has already been played starts at the end, so
 * a returning player never hears a word of it.
 *
 * The step is kept in the phone's own settings rather than in the save, because the save belongs to
 * another section this round; it is seeded once from the save, which is what the migration would
 * do: a save that owns a site or holds a claim starts at the end.
 */
object Onboarding {

    /** the step at which there is nothing left to say */
    const val DONE = 6

    private const val PREFS = "onboarding"
    private const val KEY = "step"

    /** where a save he has already played starts: the end, so it says nothing */
    fun startFor(s: GameState): Int =
        if (s.locations.values.any { it.owned } || s.claims.isNotEmpty()) DONE else 0

    /** the furthest step the save itself proves he has reached, from the events that leave a mark */
    fun reached(s: GameState): Int {
        val owned = s.locations.values.filter { it.owned }
        val slots = owned.flatMap { it.slots }
        return when {
            s.storageExtensions > 0 -> 6
            slots.any { it.automationOwned } -> 5
            s.sold.values.any { it > 0L } -> 4
            slots.any { it.start > 0L } || s.produced.values.any { it > 0L } -> 3
            slots.any { it.product >= 0 } -> 2
            owned.isNotEmpty() -> 1
            else -> 0
        }
    }

    /** where he is: the step on the phone, seeded the first time from the save itself */
    fun step(ctx: Context, s: GameState): Int {
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY)) return startFor(s)
        return prefs.getInt(KEY, DONE)
    }

    fun remember(ctx: Context, step: Int) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY, step).apply()
    }

    /** the sentence for a step, with every number read from the game itself so it cannot drift */
    fun sentence(step: Int, s: GameState): String? {
        val yard = "Lumberyard"
        val logs = Data.productNamed("Logs")
        return when (step) {
            0 -> Texts.s(
                R.string.onboard_buy_site,
                Data.siteName(yard),
                Engine.fmt(Data.location(yard)?.unlock ?: 0L)
            )
            1 -> Texts.s(
                R.string.onboard_choose_product,
                Data.siteName(yard),
                logs?.display ?: "",
                logs?.timeSec ?: 0
            )
            2 -> Texts.s(R.string.onboard_start_production, logs?.display ?: "")
            3 -> Texts.s(
                R.string.onboard_automation,
                Engine.fmt(s.automationPrice(yard, 0)),
                s.automationMinutesAt(yard)
            )
            4 -> Texts.s(
                R.string.onboard_storage,
                Engine.fmt(s.storageCap.toLong()),
                Engine.fmt(s.storageExtensionPrice())
            )
            5 -> Texts.s(R.string.onboard_quests)
            else -> null
        }
    }

    /** the heading with the ladder's sentence after it, or the heading alone at the end */
    fun heading(base: String, step: Int, s: GameState): String {
        val hint = sentence(step, s) ?: return base
        return Texts.s(R.string.onboard_join, base, hint)
    }
}

/**
 * The slots a restart would start again: the ones that already own automation. A slot he has not
 * bought automation for is never in this list, so a restart can never buy one, and a site he does
 * not own is never touched.
 */
fun restartableSlots(s: GameState, site: String?): List<Pair<String, Int>> {
    val names = if (site != null) listOf(site) else mapOrder()
    val out = mutableListOf<Pair<String, Int>>()
    for (name in names) {
        val st = s.locations[name] ?: continue
        if (!st.owned) continue
        st.slots.forEachIndexed { index, slot ->
            if (slot.automationOwned && slot.product >= 0) out.add(name to index)
        }
    }
    return out
}

/**
 * Restarts every automation he already owns, through the same Engine.automate its own row calls, so
 * a restart leaves the round exactly as pressing each row would and no gold is spent. It never
 * reaches a slot that has no automation, so it cannot buy one.
 */
fun restartAll(s: GameState, site: String?, now: Long): Msg {
    val slots = restartableSlots(s, site)
    if (slots.isEmpty()) return Msg(R.string.restart_all_nothing, sound = "error")
    for ((name, index) in slots) Engine.automate(s, name, index, now)
    return if (slots.size == 1) Msg(R.string.restart_all_one, sound = "automate_building")
    else Msg(R.string.restart_all_done, listOf(slots.size), "automate_building")
}

/**
 * What an unowned site's row says: the price, what he has, and what that price is in hours of what
 * his own factory earns. The Jeweler is thirty million gold and the row used to attach no scale to
 * it, so a big purchase and an impossible one read the same.
 *
 * The hours are left off when the factory earns nothing, because a price divided by no income is
 * not a number of hours; the row then says only the price, exactly as it did before.
 */
fun priceRow(s: GameState, name: String, price: Long, short: Boolean): String {
    val hours = RateWords.siteHours(s, price)
    val site = Data.siteName(name)
    return when {
        short && hours != null -> Texts.s(
            R.string.loc_price_short_hours,
            site,
            Engine.fmt(price),
            Engine.fmt(s.gold),
            Engine.fmt(price - s.gold),
            hours
        )
        short -> Texts.s(
            R.string.loc_price_short,
            site,
            Engine.fmt(price),
            Engine.fmt(s.gold),
            Engine.fmt(price - s.gold)
        )
        hours != null -> Texts.s(
            R.string.loc_price_have_hours,
            site,
            Engine.fmt(price),
            Engine.fmt(s.gold),
            Engine.fmt(s.gold - price),
            hours
        )
        else -> Texts.s(
            R.string.loc_price_have,
            site,
            Engine.fmt(price),
            Engine.fmt(s.gold),
            Engine.fmt(s.gold - price)
        )
    }
}

/** The map screen: one list of spoken rows, built without a Context so it can be tested. */
fun mapRows(
    s: GameState,
    now: Long,
    act: (Msg) -> Unit,
    navigate: (Screen) -> Unit,
    onboard: Int = Onboarding.DONE,
    buyArmed: String? = null,
    buyTap: (String) -> Unit = {}
): List<Item> {
    val items = mutableListOf<Item>()
    items.add(
        Item(
            Onboarding.heading(
                Texts.s(
                    R.string.map_header,
                    Engine.fmt(s.gold),
                    Engine.fmt(s.storageUsed().toLong()),
                    Engine.fmt(s.storageCap.toLong()),
                    s.ascensions + 1
                ),
                onboard,
                s
            ),
            isHeading = true
        )
    )

    // Options is the first thing at the top of the screen, ahead of City
    items.add(Item(Texts.s(R.string.nav_options)) { navigate(Screen.Options) })
    // every row below this one is below Options, so the chest and the restart row can never land
    // above it
    val belowOptions = items.size

    // one row under the heading, and only when the whole factory has stopped: from the map a
    // factory that stopped an hour ago used to look exactly like one that is working
    Blocked.line(s, now)?.let { items.add(1, Item(it)) }

    // his map order, exactly as he gave it at 12:10 PM
    items.add(Item(Texts.s(R.string.nav_city)) { navigate(Screen.City) })
    items.add(Item(Texts.s(R.string.nav_castle)) { navigate(Screen.Castle) })
    items.add(
        Item(
            Texts.s(
                R.string.nav_boosts,
                s.boostSlots.count { it.active },
                s.boostSlots.size
            )
        ) { navigate(Screen.Boosts) }
    )
    items.add(Item(Texts.s(R.string.nav_princess, s.princessFavour)) { navigate(Screen.Princess) })
    items.add(Item(Texts.s(R.string.nav_estate, Engine.estateLevel(s))) { navigate(Screen.Estate) })

    // what the game knows and how far he has come, below the estate and above the sites: the eight
    // sites keep the order he set, and the chest still never lands above Options
    items.add(Item(Texts.s(R.string.nav_codex)) { navigate(Screen.Codex) })
    items.add(Item(Texts.s(R.string.nav_statistics)) { navigate(Screen.Statistics) })
    items.add(Item(Texts.s(R.string.nav_help)) { navigate(Screen.Help) })

    if (Engine.chestAvailable(s, now)) {
        // never above the heading or the Options row, so Options stays first
        val at = s.chestIndex.coerceIn(belowOptions, items.size)
        items.add(at, Item(Texts.s(R.string.nav_chest, Engine.fmt(Engine.chestValue(s)))) { act(Engine.openChest(s, now)) })
    }

    // every automation he has already paid for, restarted from the map in one tap, three rows down
    val restartable = restartableSlots(s, null).size
    if (restartable > 0) {
        items.add(
            belowOptions.coerceAtMost(items.size),
            Item(
                if (restartable == 1) Texts.s(R.string.restart_all_map_row_one)
                else Texts.s(R.string.restart_all_map_row, restartable)
            ) { act(restartAll(s, null, System.currentTimeMillis())) }
        )
    }

    for (name in mapOrder()) {
        val loc = Data.location(name) ?: continue
        val st = s.loc(name)
        if (st.owned) {
            val producing = st.slots.count { it.producing }
            items.add(
                Item(siteRowText(name, st.slots.size, producing)) {
                    navigate(Screen.Location(name))
                }
            )
        } else if (buyArmed == name) {
            // the second tap: the row asks the price once more before it spends it
            items.add(
                Item(Texts.s(R.string.loc_buy_ask, Data.siteName(name), Engine.fmt(loc.unlock))) {
                    buyTap(name)
                }
            )
        } else if (s.gold < loc.unlock) {
            // he cannot afford it, so the row answers him on the tap he made instead of arming a
            // purchase that could only fail
            items.add(
                Item(priceRow(s, name, loc.unlock, short = true)) {
                    act(Engine.openLocation(s, name))
                }
            )
        } else {
            // what it costs and what he will have left, and the first tap only arms it
            items.add(
                Item(priceRow(s, name, loc.unlock, short = false)) {
                    buyTap(name)
                }
            )
        }
    }

    // one row that answers what eight site visits would: what is producing, and when the next
    // thing lands. It goes LAST, after the eighth site, on purpose: he walks this map by position,
    // and a row anywhere above the sites moves all eight of them down by one while something is
    // producing. A row further down the screen is worth less than eight taps that stay put.
    Engine.productionSummary(s, now)?.let { (producing, product, secondsLeft) ->
        items.add(
            Item(
                Texts.s(
                    R.string.map_producing_row,
                    Counts.slots(producing),
                    product,
                    Durations.spoken(secondsLeft)
                )
            )
        )
    }

    return items
}

/**
 * The rows of one site, built without a Context so the slots and the restart row can be tested. The
 * way back is put first here, so the restart row sits third, directly under it.
 */
fun locationRows(
    s: GameState,
    name: String,
    now: Long,
    act: (Msg) -> Unit,
    navigate: (Screen) -> Unit,
    spendArmed: String? = null,
    spendTap: (String, Long, String, () -> Unit) -> Unit = { _, _, _, spend -> spend() }
): List<Item> {
    val items = mutableListOf<Item>()
    val st = s.loc(name)
    items.add(Item(Texts.s(R.string.screen_header, Data.siteName(name), Counts.slots(st.slots.size)), isHeading = true))
    // a slot the estate has given him has to be placeable where he is already looking at his
    // slots, or the reward is one he can be told about and never spend
    if (s.freeSlots > 0) {
        items.add(
            Item(
                if (s.freeSlots == 1) Texts.s(R.string.place_free_slot_row_one)
                else Texts.s(R.string.place_free_slot_row, s.freeSlots)
            ) { act(Engine.placeFreeSlot(s, name)) }
        )
    }
    // one tap restarts every automation he has already paid for at this site, instead of a swipe to
    // each automation row in turn
    val restartable = restartableSlots(s, name).size
    if (restartable > 0) {
        items.add(
            Item(
                if (restartable == 1) Texts.s(R.string.restart_all_row_one)
                else Texts.s(R.string.restart_all_row, restartable)
            ) { act(restartAll(s, name, System.currentTimeMillis())) }
        )
    }
    // the rule that restarts automation by itself, under the restart row it makes unnecessary: the
    // row says whether it is on, so he can hear the state rather than remember it
    items.add(
        Item(
            if (s.autoRestart) Texts.s(R.string.auto_restart_on)
            else Texts.s(R.string.auto_restart_off)
        ) {
            s.autoRestart = !s.autoRestart
            act(
                Msg(
                    if (s.autoRestart) R.string.auto_restart_now_on
                    else R.string.auto_restart_now_off
                )
            )
        }
    )
    st.slots.forEachIndexed { index, slot ->
        val product = Data.product(slot.product)
        if (product == null) {
            items.add(
                Item(
                    Texts.s(R.string.slot_empty, index + 1),
                    slotIndex = index,
                    locationName = name
                ) { navigate(Screen.Picker(name, index)) }
            )
        } else {
            val automated = slot.autoUntil > now
            // the milliseconds are passed on, not a minute count: the row that says it works the
            // minutes out through Minutes, so a minute with anything left in it is one minute
            val autoMsLeft = slot.autoUntil - now
            val line = if (slot.producing) {
                val left = ((slot.start + slot.durSec * 1000L - now) / 1000L).coerceAtLeast(0L)
                SlotLine.producing(
                    index + 1,
                    product,
                    left,
                    s.unitsPerCycle(product),
                    if (automated) autoMsLeft else null
                )
            } else {
                // a stopped slot says which product it is for and the whole reason it stopped: the
                // store is full, or the first ingredient it cannot cover and what he holds
                val idle = SlotStatus.idleLine(s, product, index + 1)
                when {
                    automated -> Texts.s(R.string.slot_idle_automated, index + 1, product.display, Minutes.leftMore(autoMsLeft))
                    idle != null -> idle
                    else -> Texts.s(R.string.slot_idle, index + 1, product.display)
                }
            }
            items.add(Item(line, slotIndex = index, locationName = name) {
                act(Engine.startProduction(s, name, index, System.currentTimeMillis()))
            })
            items.add(
                Item(
                    Texts.s(R.string.slot_change_product, index + 1),
                    slotIndex = index,
                    locationName = name
                ) { navigate(Screen.Picker(name, index)) }
            )
            val autoLabel = AutomationLabel.of(s, index + 1, name, index)
            items.add(Item(autoLabel, slotIndex = index, locationName = name) {
                act(Engine.automate(s, name, index, System.currentTimeMillis()))
            })
        }
    }
    val slotKey = slotSpendKey(name)
    val slotPrice = s.slotPrice(name, st.slots.size)
    items.add(
        Item(
            if (spendArmed == slotKey) {
                bigSpendAskLine(Texts.s(R.string.big_spend_slot), slotPrice, s.gold)
            } else {
                Texts.s(R.string.buy_slot, Engine.fmt(slotPrice))
            }
        ) {
            spendTap(slotKey, slotPrice, Texts.s(R.string.big_spend_slot)) {
                act(Engine.buySlot(s, name))
            }
        }
    )
    items.add(Item(Texts.s(R.string.back_to_map)) { navigate(Screen.Map) })
    MenuOrder.backFirst(items)
    return items
}

/** The boosts screen, built without a Context so what each row is can be tested. */
fun boostRows(
    s: GameState,
    now: Long,
    act: (Msg) -> Unit,
    navigate: (Screen) -> Unit,
    spendArmed: String? = null,
    spendTap: (String, Long, String, () -> Unit) -> Unit = { _, _, _, spend -> spend() }
): List<Item> {
    val items = mutableListOf<Item>()
    items.add(
        Item(
            Texts.s(
                R.string.boosts_header,
                s.boostSlots.count { it.active },
                s.boostSlots.size,
                Engine.fmt(Engine.boostCost(s)),
                Engine.boostDurationMinutes(s)
            ),
            isHeading = true
        )
    )
    s.boostSlots.forEachIndexed { index, slot ->
        if (slot.active) {
            items.add(Item(BoostLine.active(s, index + 1, slot, now)))
        } else {
            // no action: it is information, not a button that does nothing
            items.add(Item(Texts.s(R.string.boost_slot_empty, index + 1)))
        }
    }
    // Sixteen of the twenty are shut at the start, so the four he can use were somewhere inside
    // sixteen rows that did nothing. The list is split, and a shut row says what would open it.
    val available = Data.boosts.filter { Engine.boostUnlocked(s, it) }
    val locked = Data.boosts.filterNot { Engine.boostUnlocked(s, it) }
    items.add(Item(Texts.s(R.string.boost_group_available, available.size)))
    val boostPrice = Engine.boostCost(s)
    for (b in available) {
        val key = boostSpendKey(b.id)
        // the codex's own line: what it does, what it costs, how long it runs, and whether it would
        // change anything he owns today. Once it is armed the row asks the price again, in the same
        // words the site row uses before it spends.
        items.add(
            Item(
                if (spendArmed == key) {
                    bigSpendAskLine(Texts.s(R.string.big_spend_boost, boostName(b.id)), boostPrice, s.gold)
                } else {
                    Codex.boostLine(s, b)
                }
            ) {
                val free = s.boostSlots.indexOfFirst { !it.active }
                if (free < 0) {
                    // nothing to buy, so nothing to arm: the refusal is the answer, and it says
                    // when the first slot frees rather than only that they are all busy
                    val at = System.currentTimeMillis()
                    val soonest = s.boostSlots.filter { it.active }.minOfOrNull { it.expiresAt }
                    act(
                        // a slot whose time is already up frees on the next tick, so there is no
                        // number to say and "0 minutes" would be the round eight defect again
                        if (soonest == null || soonest <= at) {
                            Msg(R.string.all_boost_slots_busy, sound = "error")
                        } else {
                            Msg(
                                R.string.all_boost_slots_busy_until,
                                listOf(Minutes.left(soonest - at)),
                                "error"
                            )
                        }
                    )
                } else {
                    spendTap(key, boostPrice, Texts.s(R.string.big_spend_boost, boostName(b.id))) {
                        act(Engine.activateBoost(s, free, b.id, System.currentTimeMillis()))
                    }
                }
            }
        )
    }
    if (locked.isNotEmpty()) {
        items.add(Item(Texts.s(R.string.boost_group_locked, locked.size)))
        for (b in locked) {
            // no action: the row already ends with what would open it, so a tap had nothing to add
            // and only cost him a round trip to be told it was locked
            items.add(Item(Codex.boostLine(s, b)))
        }
    }
    items.add(Item(Texts.s(R.string.back_to_map)) { navigate(Screen.Map) })

    return items
}

/**
 * The picker: every good the site can make, in the order the data gives them, because that is the
 * order he learned. Each row says what the good is worth, how long it takes, what it needs, and now
 * whether the slot is already set to it and whether choosing it would run or stall on ingredients.
 *
 * Without that last part he chose, went back, and the slot told him why it was idle: a round trip
 * to find out something the screen already knew.
 */
fun pickerRows(
    s: GameState,
    location: String,
    slot: Int,
    act: (Msg) -> Unit,
    navigate: (Screen) -> Unit,
    spendArmed: String? = null,
    spendTap: (String, Long, String, () -> Unit) -> Unit = { _, _, _, spend -> spend() }
): List<Item> {
    val items = mutableListOf<Item>()
    items.add(Item(Texts.s(R.string.picker_header, slot + 1), isHeading = true))
    val current = s.locations[location]?.slots?.getOrNull(slot)?.product ?: -1
    for (p in Data.productsFor(location)) {
        val unlocked = !p.needsRecipe || s.recipes.contains(p.id)
        if (!unlocked) {
            // an unlock is a purchase like any other and goes through the one guard: the Reliquary
            // costs 1,920,000,000 gold and used to open on a single tap from this row
            val key = recipeSpendKey(location, p.id)
            val what = Texts.s(R.string.big_spend_recipe, p.display)
            items.add(
                Item(
                    if (spendArmed == key) bigSpendAskLine(what, p.recipePrice, s.gold)
                    else ProductLine.locked(p)
                ) {
                    spendTap(key, p.recipePrice, what) { act(Engine.unlockRecipe(s, location, p.id)) }
                }
            )
            continue
        }
        var line = ProductLine.of(p)
        // the one the slot is already on, so the list is not a wall of choices with no marker
        if (p.id == current) line = joined(line, Texts.s(R.string.picker_chosen))
        line = joined(line, runState(s, p))
        // what this would earn against what the slot makes now, which is the question he is being
        // asked. The good the slot already holds is the measure, so its own row carries no
        // comparison of itself, and a slot with nothing in it says only what the good pays.
        if (p.id != current) RateWords.comparison(s, location, slot, p)?.let { line = joined(line, it) }
        items.add(Item(line) {
            act(Engine.selectProduct(s, location, slot, p.id))
            navigate(Screen.Location(location))
        })
    }
    items.add(Item(Texts.s(R.string.back)) { navigate(Screen.Location(location)) })
    return items
}

/**
 * Whether a choice would run now, or what it is short of. The yes is Engine.hasIngredients, the
 * same call the slot makes when he presses it, so the row and the slot can never disagree; the
 * shortfall is worked out from the same storage so the row says how many he still needs.
 */
private fun runState(s: GameState, p: Prod): String {
    if (Engine.hasIngredients(s, p)) return Texts.s(R.string.picker_can_run)
    val short = p.ingredients.mapNotNull { (name, need) ->
        val ingredient = Data.productNamed(name) ?: return@mapNotNull null
        val have = s.storage[ingredient.id] ?: 0
        if (have >= need) null
        else Texts.s(R.string.picker_need_count, need - have, ingredient.display)
    }
    // a good whose ingredient is not in the tables still says what it wants
    if (short.isEmpty()) return Texts.s(R.string.picker_needs, ProductLine.needs(p))
    return Texts.s(R.string.picker_needs, short.joinToString(Texts.s(R.string.list_separator)))
}

private fun joined(first: String, second: String): String = Texts.s(R.string.picker_join, first, second)

/** The princess screen, built without a Context so the rows can be tested. */
fun princessRows(
    s: GameState,
    now: Long,
    act: (Msg) -> Unit,
    navigate: (Screen) -> Unit,
    locale: java.util.Locale = java.util.Locale.getDefault()
): List<Item> {
    val items = mutableListOf<Item>()
    items.add(
        Item(
            Texts.s(R.string.princess_header, s.princessFavour, s.princessStamp),
            isHeading = true
        )
    )
    // what the percentage is worth on a good he has and on one he could make, so a favour he cannot
    // turn into money is not left as a number with nothing behind it
    items.add(Item(princessWorthLine(s)))
    if (Engine.princessCanClaim(s, now)) {
        // the gift row also says how long he has to take it, because the answer to "take it now or
        // later" is the time left, not the percentage
        items.add(
            Item(
                Texts.s(
                    R.string.princess_take,
                    Engine.fmt(Engine.princessGift(s)),
                    Durations.until(Engine.princessNextGiftAt(now) - now),
                    // the reset in his own clock, not "midnight UTC": the countdown says how long,
                    // this says when, which is what he plans around
                    Durations.clockAt(Engine.princessNextGiftAt(now), locale)
                )
            ) { act(Engine.princessVisit(s, System.currentTimeMillis())) }
        )
    } else {
        items.add(
            Item(
                Texts.s(
                    R.string.princess_taken,
                    Durations.until(Engine.princessNextGiftAt(now) - now),
                    Durations.clockAt(Engine.princessNextGiftAt(now), locale)
                )
            )
        )
    }
    items.add(Item(Texts.s(R.string.princess_favour_note)))
    items.add(Item(Texts.s(R.string.back_to_map)) { navigate(Screen.Map) })
    return items
}

/**
 * What the princess's favour is worth, in gold, on the most valuable good he is holding and on the
 * most valuable one he could make. It was spoken only as a percentage, and a percentage of a price
 * he cannot hear is not a number he can act on.
 *
 * The two prices are the good's own price and that price with the favour on it, so the sentence
 * attributes exactly the part her favour is responsible for. The quest and boost percentages are
 * on the same price and are the city screen's to explain, not this row's.
 */
fun princessWorthLine(s: GameState): String {
    val favour = s.princessFavour
    if (favour <= 0) return Texts.s(R.string.princess_favour_none)
    val held = s.storage.entries
        .filter { it.value > 0 }
        .mapNotNull { Data.product(it.key) }
        .maxWithOrNull(bestSaleOrder(s))
        ?: Data.productNamed("Cheese")
    val made = Data.products
        .filter { s.locations[it.location]?.owned == true && (!it.needsRecipe || s.recipes.contains(it.id)) }
        .maxWithOrNull(bestSaleOrder(s))
        ?: Data.productNamed("Logs")
    fun withFavour(p: Prod): Long = s.applyPctUpPublic(p.sale, favour.toLong())
    // what her favour adds, never the price the good sells for: the city row explains that one
    fun worth(p: Prod): Long = withFavour(p) - p.sale
    if (held == null || made == null || held.id == made.id) {
        val p = held ?: made ?: return Texts.s(R.string.princess_favour_none)
        return Texts.s(
            R.string.princess_favour_worth_one,
            favour,
            p.display,
            Engine.fmt(worth(p)),
            Engine.fmt(p.sale)
        )
    }
    return Texts.s(
        R.string.princess_favour_worth,
        favour,
        held.display,
        Engine.fmt(worth(held)),
        Engine.fmt(held.sale),
        made.display,
        Engine.fmt(worth(made)),
        Engine.fmt(made.sale)
    )
}

fun buildItems(
    s: GameState,
    screen: Screen,
    questCategory: String,
    ctx: Context,
    act: (Msg) -> Unit,
    ascendArmed: Boolean,
    ascendTap: () -> Unit,
    ascendCancel: () -> Unit,
    importArmed: Boolean,
    importTap: () -> Unit,
    importCancel: () -> Unit,
    selectCategory: (String) -> Unit,
    exportSave: () -> Msg,
    importSave: () -> Msg,
    exportProblem: (String) -> Msg,
    applyVolumes: () -> Unit,
    previewSound: () -> Unit,
    navigate: (Screen) -> Unit,
    amount: () -> String,
    setAmount: (String) -> Unit,
    codex: CodexNav = CodexNav(),
    newerVersion: Int? = null,
    playAnyway: () -> Unit = {},
    exitApp: () -> Unit = {},
    onboard: Int = Onboarding.DONE,
    buyArmed: String? = null,
    buyTap: (String) -> Unit = {},
    spendArmed: String? = null,
    spendTap: (String, Long, String, () -> Unit) -> Unit = { _, _, _, spend -> spend() },
    goodsArmed: Boolean = false,
    goodsTap: (Long, () -> Unit) -> Unit = { _, spend -> spend() },
    restore: RestoreNav = RestoreNav(),
    repeatLine: (String) -> Unit = {}
): List<Item> {
    val items = mutableListOf<Item>()
    val now = System.currentTimeMillis()

    when (screen) {
        is Screen.NewerSave -> {
            // the two choices come first, and each one says plainly what happens if he picks it
            val v = newerVersion ?: 0
            items.add(Item(Texts.s(R.string.save_newer_header, v), isHeading = true))
            items.add(Item(Texts.s(R.string.save_newer_play, v)) { playAnyway() })
            items.add(Item(Texts.s(R.string.save_newer_back, v)) { exitApp() })
        }

        is Screen.Map -> items.addAll(mapRows(s, now, act, navigate, onboard, buyArmed, buyTap))

        is Screen.Location -> items.addAll(
            locationRows(
                s = s,
                name = screen.name,
                now = now,
                act = act,
                navigate = navigate,
                spendArmed = spendArmed,
                spendTap = spendTap
            )
        )

        is Screen.Picker -> items.addAll(
            pickerRows(s, screen.location, screen.slot, act, navigate, spendArmed, spendTap)
        )

        is Screen.City -> items.addAll(
            cityRows(
                s = s,
                act = act,
                navigate = navigate,
                setAmount = setAmount,
                extendArmed = spendArmed == SPEND_STORAGE,
                extendTap = { price ->
                    spendTap(SPEND_STORAGE, price, Texts.s(R.string.big_spend_storage)) {
                        act(Engine.extendStorage(s))
                    }
                }
            )
        )

        is Screen.SellPick -> items.addAll(sellPickRows(s, navigate, setAmount))

        is Screen.SellAmount -> items.addAll(
            sellAmountRows(s, screen.productId, amount, setAmount, act, navigate)
        )

        is Screen.Princess -> items.addAll(princessRows(s, now, act, navigate, copyLocale(shownLanguage(ctx))))

        is Screen.Messages -> items.addAll(
            messageRows(
                nudge = Onboarding.sentence(onboard, s),
                repeat = repeatLine,
                navigate = navigate
            )
        )
        is Screen.Restore -> items.addAll(
            restoreRows(
                s = s,
                copies = restore.copies,
                armed = restore.armed,
                locale = restore.locale,
                tap = restore.tap,
                cancel = restore.cancel,
                navigate = navigate
            )
        )
        is Screen.Codex -> items.addAll(codexRows(s, codex, navigate))
        is Screen.Statistics -> items.addAll(statisticsRows(s, s.bestGold, s.playMillis, navigate))
        is Screen.Help -> items.addAll(helpRows(navigate))

        is Screen.Estate -> items.addAll(
            estateRows(
                s = s,
                act = act,
                navigate = navigate,
                spendArmed = spendArmed == SPEND_ESTATE_GOLD,
                spendTap = { price, spend ->
                    spendTap(SPEND_ESTATE_GOLD, price, Texts.s(R.string.big_spend_estate), spend)
                },
                goodsArmed = goodsArmed,
                goodsTap = goodsTap
            )
        )
        is Screen.Boosts -> items.addAll(boostRows(s, now, act, navigate, spendArmed, spendTap))

        is Screen.Castle -> items.addAll(
            castleRows(
                s = s,
                questCategory = questCategory,
                ascendArmed = ascendArmed,
                act = act,
                navigate = navigate,
                selectCategory = { selectCategory(it) },
                ascendTap = { ascendTap() },
                ascendCancel = { ascendCancel() }
            )
        )

        is Screen.Options -> {
            val music = Settings.musicVolume(ctx)
            val sfx = Settings.sfxVolume(ctx)
            val musicMuted = Settings.musicMuted(ctx)
            val sfxMuted = Settings.sfxMuted(ctx)
            val notif = Settings.notifications(ctx)
            val langTag = Settings.language(ctx)
            val lang = shownLanguage(ctx)

            items.add(
                Item(
                    if (notif) Texts.s(R.string.options_header_on, Settings.musicLevel(ctx), Settings.sfxLevel(ctx))
                    else Texts.s(R.string.options_header_off, Settings.musicLevel(ctx), Settings.sfxLevel(ctx)),
                    isHeading = true
                )
            )

            // language: follows the phone until he picks one, and cycles through both
            items.add(
                Item(
                    if (langTag == LANG_FOLLOW) Texts.s(R.string.language_row_system, languageName(lang))
                    else Texts.s(R.string.language_row_set, languageName(lang))
                ) {
                    Settings.setLanguage(ctx, nextLanguage(langTag))
                    (ctx as? android.app.Activity)?.recreate()
                }
            )

            items.add(
                Item(
                    Texts.s(R.string.music_slider),
                    adjustable = Adjustable(
                        value = music,
                        onChange = { v ->
                            Settings.setMusicVolume(ctx, v)
                            applyVolumes()
                        },
                        announce = { v -> Texts.s(R.string.music_now, v) }
                    )
                )
            )
            items.add(
                Item(
                    if (musicMuted) Texts.s(R.string.music_row_muted)
                    else Texts.s(R.string.music_row_on, music)
                ) {
                    Settings.setMusicMuted(ctx, !musicMuted)
                    applyVolumes()
                    act(
                        if (!musicMuted) Msg(R.string.music_muted_now, sound = "button_tap")
                        else Msg(R.string.music_on_now, listOf(Settings.musicLevel(ctx)), "button_tap")
                    )
                }
            )

            items.add(
                Item(
                    Texts.s(R.string.sfx_slider),
                    adjustable = Adjustable(
                        value = sfx,
                        onChange = { v ->
                            Settings.setSfxVolume(ctx, v)
                            applyVolumes()
                            // he hears the new level straight away
                            previewSound()
                        },
                        announce = { v -> Texts.s(R.string.effects_now, v) }
                    )
                )
            )
            items.add(
                Item(
                    if (sfxMuted) Texts.s(R.string.sfx_row_muted)
                    else Texts.s(R.string.sfx_row_on, sfx)
                ) {
                    Settings.setSfxMuted(ctx, !sfxMuted)
                    applyVolumes()
                    act(
                        if (!sfxMuted) Msg(R.string.sfx_muted_now)
                        else Msg(R.string.sfx_on_now, listOf(Settings.sfxLevel(ctx)))
                    )
                }
            )

            items.add(
                Item(
                    if (notif) Texts.s(R.string.notifications_toggle_off)
                    else Texts.s(R.string.notifications_toggle_on)
                ) {
                    Settings.setNotifications(ctx, !notif)
                    if (notif) WatchService.stop(ctx) else WatchService.start(ctx)
                    act(
                        if (!notif) Msg(R.string.notifications_now_on)
                        else Msg(R.string.notifications_now_off)
                    )
                }
            )
            // the watcher's own pulse, not the toggle: a beat exists only while the service's loop
            // is running, so a watcher that died says so instead of being assumed alive
            items.add(Item(WatchHeartbeat.line(WatchHeartbeat.read(ctx), notif, now)))

            // Android's own block, asked fresh every time this screen is drawn, so changing it in
            // the phone's settings changes this row the moment he comes back here
            if (Blocking.reasons(ctx)) {
                items.add(
                    Item(Texts.s(R.string.options_blocked_row)) {
                        Blocking.openSettings(ctx)
                        act(Msg(R.string.options_blocked_opening))
                    }
                )
            } else if (Blocking.silencedByMode(ctx)) {
                // the app may post and the channel is on, but the phone is in a mode that silences
                // it anyway. The row says so and offers nothing: the mode is his to choose
                items.add(Item(Texts.s(R.string.options_silenced_row)))
            }

            // the alert he can fire himself: the same builder the watcher posts through, armed with
            // a real token, so pressing its action travels the same path a real alert's press does
            items.add(
                Item(Texts.s(R.string.options_test_alert_row)) {
                    if (Blocking.reasons(ctx)) {
                        act(Msg(R.string.options_test_alert_blocked, sound = "error"))
                    } else if (Blocking.silencedByMode(ctx)) {
                        act(Msg(R.string.options_silenced_test_alert, sound = "error"))
                    } else {
                        WatchService.postFullAlert(ctx, Engine.storageContents(s), now)
                        act(Msg(R.string.options_test_alert_sent))
                    }
                }
            )
            items.add(Item(Texts.s(R.string.export_save)) { act(exportSave()) })
            // what went wrong the last time the app stopped, in one line he can say back or export
            val problem = CrashGuard.lastProblem(ctx)
            if (problem == null) {
                items.add(Item(Texts.s(R.string.last_problem_none)))
            } else {
                items.add(Item(Texts.s(R.string.last_problem_row, problem)))
                items.add(Item(Texts.s(R.string.last_problem_export)) { act(exportProblem(problem)) })
            }
            // loading a save replaces the whole round, so it takes two taps like ascending does
            if (importArmed) {
                items.add(Item(Texts.s(R.string.import_save_ask)) { importTap() })
                items.add(Item(Texts.s(R.string.import_save_cancel)) { importCancel() })
            } else {
                items.add(Item(Texts.s(R.string.import_save)) { importTap() })
            }
            // the copies of the save, one for each day he opened the game, and going back to one
            items.add(Item(Texts.s(R.string.options_restore_row)) { navigate(Screen.Restore) })
            // what the game has said, reachable: the row at the top of the screen cannot be focused
            items.add(Item(Texts.s(R.string.options_messages_row)) { navigate(Screen.Messages) })
            // which build he is running, so he never has to guess when reporting something
            val version = runCatching {
                ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName
            }.getOrNull().orEmpty()
            if (version.isNotEmpty()) items.add(Item(Texts.s(R.string.version_row, version)))
            items.add(Item(Texts.s(R.string.back_to_map)) { navigate(Screen.Map) })
        }
    }
    MenuOrder.backFirst(items)
    return items
}

fun mapOrder(): List<String> = listOf(
    "Lumberyard", "Farm", "Quarry", "Blacksmith", "Furnace", "Workshop", "Mine", "Jeweler"
)

fun boostEffectText(s: GameState, b: BoostDef): String = when (b.rewardType) {
    "SalesPrice" -> Texts.s(R.string.boost_effect_sales, b.value)
    "ProductionOutput" -> Texts.s(R.string.boost_effect_output, b.value, Data.displayOf(b.affectedProduct))
    "ProductionSpeed" -> Texts.s(R.string.boost_effect_speed, -b.value, Engine.siteOrEvery(b.affectedLocation))
    "BuildingCosts" -> Texts.s(R.string.boost_effect_slots, -b.value)
    "RecipeCost" -> Texts.s(R.string.boost_effect_unlocks, b.value)
    "InstantMoney" -> Texts.s(R.string.boost_effect_gold, Engine.fmt(Engine.boostGoldRate(s, b)))
    else -> b.rewardType
}
