package com.instinct.craftingkingdom

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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

class MainActivity : ComponentActivity() {

    private lateinit var speech: Speech
    private lateinit var sound: Sound

    private val askNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(localised(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Texts.install(this)
        Data.load(this)
        // the first time a build opens the save, keep the save as the old build left it
        val version = runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull()
        Engine.backupForVersion(File(filesDir, "game.json"), version.orEmpty())
        // a crash writes the round and keeps one line saying what went wrong
        CrashGuard.install(
            save = { Engine.save(this, it) },
            version = version.orEmpty(),
            write = { CrashGuard.record(this, it) }
        )
        speech = Speech(this)
        sound = Sound(this)
        sound.start()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    App(speech, sound)
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        AppLifecycle.inForeground = false
        // whatever is still unwritten goes to disk now, before anything else happens
        SaveOnPause.run()
        speech.stop()
        sound.pauseAll()
        if (Settings.notifications(this)) WatchService.start(this)
    }

    override fun onResume() {
        super.onResume()
        AppLifecycle.inForeground = true
        sound.resumeAll()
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
    /** a save from a newer build is on the phone: he chooses what happens next, nothing is written */
    object NewerSave : Screen()
    object Codex : Screen()
    object Statistics : Screen()
    object Help : Screen()
}

@Composable
fun App(speech: Speech, sound: Sound) {
    val ctx = LocalContext.current
    val loaded = remember { Engine.load(ctx) }
    var state by remember { mutableStateOf(loaded.state) }
    // a save from a newer build puts the choice in front of everything else
    var stack by remember {
        mutableStateOf(listOf<Screen>(if (loaded.newerVersion != null) Screen.NewerSave else Screen.Map))
    }
    var focusIndex by remember { mutableIntStateOf(0) }
    var announcement by remember { mutableStateOf(loaded.note?.text() ?: "") }
    var revision by remember { mutableIntStateOf(0) }
    var questCategory by remember { mutableStateOf("Selling") }
    // where the codex is browsing, kept beside the quest category so a swipe away and back stays put
    var codexSection by remember { mutableStateOf(Codex.PRODUCTS) }
    var codexSite by remember { mutableStateOf("") }
    val ascendGuard = remember { AscendGuard() }
    var ascendRevision by remember { mutableIntStateOf(0) }
    val importGuard = remember { AscendGuard() }
    var importRevision by remember { mutableIntStateOf(0) }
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

    /**
     * A message that has just happened: it goes to the screen reader as an announcement, straight
     * away and without moving its focus, and it stays in the line at the top of the screen so he
     * can read it again. With no screen reader running the app says it itself.
     */
    fun speakNow(text: String) {
        if (text.isBlank()) return
        announcement = text
        // the announcement goes out whenever any accessibility service is listening
        announcer.announce(text)
        // and the app speaks for itself when there is no screen reader to do it, which is also what
        // covers a service that is enabled but is not a screen reader
        if (Announcement.route(text, screenReaderOn = !selfVoiced) == AnnounceRoute.SELF_VOICE) {
            speech.speak(text)
        }
    }

    // A line about something that happened on its own is held for a moment, so it never cuts him
    // off in the middle of a sentence he asked for. Anything he did himself is said at once and
    // drops a line that is still waiting, because by then it is out of date.
    var routine by remember { mutableStateOf<String?>(null) }

    fun say(text: String, urgency: Urgency = Urgency.NOW) {
        if (text.isBlank()) return
        if (urgency == Urgency.LATER) {
            // it lands in the row now, even if something he does drops it before it is spoken
            announcement = text
            routine = text
            return
        }
        routine = null
        speakNow(text)
    }

    LaunchedEffect(routine) {
        val held = routine ?: return@LaunchedEffect
        delay(Announcement.ROUTINE_HOLD_MS)
        if (routine == held) {
            routine = null
            speakNow(held)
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
        say(text, result.urgency)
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
            Engine.ensureBaselines(state)
            val caughtUp = Engine.tick(state, now)
            Engine.tickBoosts(state, now)
            Engine.tickChest(state, now)
            val away = AwayReport.build(state, now, lastOpen, caughtUp?.finished ?: 0)?.text()
            // the away report has said what happened while the app was shut, so the notices start here
            notices.reset()
            state.lastOpenMs = now
            revision++
            persist()
            // the report and a save that had to be rolled back are one utterance, so the second
            // cannot cut the first off and both are left in the row
            val both = listOfNotNull(away, loaded.note?.text())
            if (both.isNotEmpty()) say(AwayReport.together(both))
        } else {
            loaded.note?.let { say(it.text()) }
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

    // clock: production, boosts, chests, offline catch-up
    LaunchedEffect(Unit) {
        while (true) {
            val now = System.currentTimeMillis()
            Engine.ensureBaselines(state)
            val r = Engine.tick(state, now)
            val boostGold = Engine.tickBoosts(state, now)
            Engine.tickChest(state, now)
            if (stack.last() is Screen.Map && Engine.chestAvailable(state, now)) sound.startChestLoop()
            else sound.stopChestLoop()
            if (r != null || boostGold > 0L) {
                revision++
                persist()
                if (r != null) {
                    // a quiet tick has nothing to say: automation finishing a cycle is not news
                    val spoken = r.message?.text()
                    if (spoken != null) say(spoken, r.message.urgency)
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
            kotlinx.coroutines.delay(1000)
        }
    }

    val screen = stack.last()

    // a real event in the round moves the ladder on, and the step is kept for the next launch
    LaunchedEffect(revision) {
        val reached = Onboarding.reached(state)
        if (reached > onboardStep) {
            onboardStep = reached
            Onboarding.remember(ctx, reached)
        }
    }

    val items: List<Item> = remember(
        revision, screen, questCategory, codexSection, codexSite, ascendRevision, importRevision, onboardStep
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
            selectCategory = { c -> questCategory = c; revision++ },
            exportSave = ::exportSave,
            importSave = ::importSave,
            exportProblem = ::exportProblem,
            applyVolumes = { sound.applyVolumes() },
            previewSound = { sound.play("click") },
            navigate = { s -> sound.play("popup_open"); stack = stack + s },
            amount = { TypedAmount.value },
            setAmount = { TypedAmount.value = it },
            codex = CodexNav(
                section = codexSection,
                site = codexSite,
                selectSection = { section ->
                    codexSection = section
                    revision++
                    // choosing used to be silent: no sound, nothing said, and the row he pressed gone
                    sound.play("button_tap")
                    say(Texts.s(R.string.codex_chosen, Codex.sectionName(section)))
                },
                selectSite = { site ->
                    codexSite = site
                    revision++
                    sound.play("button_tap")
                    // going back out of a site names the section, not an empty site
                    val name = if (site.isBlank()) Codex.sectionName(codexSection) else Data.siteName(site)
                    say(Texts.s(R.string.codex_chosen, name))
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
        ascendRevision++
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
                detectTapGestures(onDoubleTap = { items.getOrNull(focusIndex)?.action?.invoke() })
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
                        .semantics(mergeDescendants = true) { }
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

/** The map screen: one list of spoken rows, built without a Context so it can be tested. */
fun mapRows(
    s: GameState,
    now: Long,
    act: (Msg) -> Unit,
    navigate: (Screen) -> Unit,
    onboard: Int = Onboarding.DONE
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
    items.add(Item(Texts.s(R.string.nav_estate, s.estateLevelsBuilt)) { navigate(Screen.Estate) })

    // what the game knows and how far he has come, below the estate and above the sites: the eight
    // sites keep the order he set, and the chest still never lands above Options
    items.add(Item(Texts.s(R.string.nav_codex)) { navigate(Screen.Codex) })
    items.add(Item(Texts.s(R.string.nav_statistics)) { navigate(Screen.Statistics) })
    items.add(Item(Texts.s(R.string.nav_help)) { navigate(Screen.Help) })

    if (Engine.chestAvailable(s, now)) {
        // never above the heading or the Options row, so Options stays first
        val at = s.chestIndex.coerceIn(2, items.size)
        items.add(at, Item(Texts.s(R.string.nav_chest, Engine.fmt(Engine.chestValue(s)))) { act(Engine.openChest(s, now)) })
    }

    // every automation he has already paid for, restarted from the map in one tap, three rows down
    val restartable = restartableSlots(s, null).size
    if (restartable > 0) {
        items.add(
            2.coerceAtMost(items.size),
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
                Item(Texts.s(R.string.loc_yours, Data.siteName(name), st.slots.size, producing)) {
                    navigate(Screen.Location(name))
                }
            )
        } else {
            items.add(Item(Texts.s(R.string.loc_price, Data.siteName(name), Engine.fmt(loc.unlock))) {
                act(Engine.openLocation(s, name))
            })
        }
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
    navigate: (Screen) -> Unit
): List<Item> {
    val items = mutableListOf<Item>()
    val st = s.loc(name)
    items.add(Item(Texts.s(R.string.screen_header, Data.siteName(name), st.slots.size), isHeading = true))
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
            val minutesLeft = ((slot.autoUntil - now) / 60000L).coerceAtLeast(0L)
            val automated = slot.autoUntil > now
            val line = if (slot.producing) {
                val left = ((slot.start + slot.durSec * 1000L - now) / 1000L).coerceAtLeast(0L)
                SlotLine.producing(
                    index + 1,
                    product,
                    left,
                    s.unitsPerCycle(product),
                    if (automated) minutesLeft else null
                )
            } else {
                // a stopped slot says which product it is for, and why it stopped, so he does not
                // have to press it and be told
                val why = SlotStatus.idleReason(s, product)
                when {
                    automated -> Texts.s(R.string.slot_idle_automated, index + 1, product.display, minutesLeft)
                    why != null -> Texts.s(why, index + 1, product.display)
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
    items.add(Item(Texts.s(R.string.buy_slot, Engine.fmt(s.slotPrice(name, st.slots.size)))) {
        act(Engine.buySlot(s, name))
    })
    items.add(Item(Texts.s(R.string.back_to_map)) { navigate(Screen.Map) })
    MenuOrder.backFirst(items)
    return items
}

/** The boosts screen, built without a Context so what each row is can be tested. */
fun boostRows(s: GameState, now: Long, act: (Msg) -> Unit, navigate: (Screen) -> Unit): List<Item> {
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
    for (b in Data.boosts) {
        val unlocked = Engine.boostUnlocked(s, b)
        val text = if (unlocked) {
            Texts.s(R.string.boost_line, boostName(b.id), boostEffectText(s, b))
        } else {
            Texts.s(R.string.boost_line_locked, boostName(b.id), boostEffectText(s, b))
        }
        items.add(Item(text) {
            if (!unlocked) {
                act(Msg(R.string.boost_is_locked, listOf(boostName(b.id)), "error"))
            } else {
                val free = s.boostSlots.indexOfFirst { !it.active }
                if (free < 0) act(Msg(R.string.all_boost_slots_busy, sound = "error"))
                else act(Engine.activateBoost(s, free, b.id, System.currentTimeMillis()))
            }
        })
    }
    items.add(Item(Texts.s(R.string.back_to_map)) { navigate(Screen.Map) })

    return items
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
    onboard: Int = Onboarding.DONE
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

        is Screen.Map -> items.addAll(mapRows(s, now, act, navigate, onboard))

        is Screen.Location -> items.addAll(locationRows(s, screen.name, now, act, navigate))

        is Screen.Picker -> {
            items.add(Item(Texts.s(R.string.picker_header, screen.slot + 1), isHeading = true))
            for (p in Data.productsFor(screen.location)) {
                val unlocked = !p.needsRecipe || s.recipes.contains(p.id)
                if (unlocked) {
                    items.add(Item(ProductLine.of(p)) {
                        act(Engine.selectProduct(s, screen.location, screen.slot, p.id))
                        navigate(Screen.Location(screen.location))
                    })
                } else {
                    items.add(Item(ProductLine.locked(p)) {
                        act(Engine.unlockRecipe(s, screen.location, p.id))
                    })
                }
            }
            items.add(Item(Texts.s(R.string.back)) { navigate(Screen.Location(screen.location)) })
        }

        is Screen.City -> items.addAll(cityRows(s, act, navigate, setAmount))

        is Screen.SellPick -> {
            items.add(Item(Texts.s(R.string.sell_pick_header), isHeading = true))
            val stocked = stockedGoods(s)
            if (stocked.isEmpty()) {
                items.add(Item(Texts.s(R.string.storage_empty)))
            } else {
                for ((id, have) in stocked) {
                    val p = Data.product(id) ?: continue
                    items.add(Item(Texts.s(R.string.sell_pick_line, p.display, have)) {
                        setAmount("")
                        navigate(Screen.SellAmount(id))
                    })
                }
            }
            items.add(Item(Texts.s(R.string.back)) { navigate(Screen.City) })
        }

        is Screen.SellAmount -> {
            val p = Data.product(screen.productId)
            if (p == null) {
                items.add(Item(Texts.s(R.string.unknown_product), isHeading = true))
            } else {
                val have = s.storage[screen.productId] ?: 0
                items.add(
                    Item(
                        Texts.s(
                            R.string.sell_amount_header,
                            p.display,
                            have,
                            Engine.fmt(s.salePrice(p))
                        ),
                        isHeading = true
                    )
                )
                items.add(
                    Item(
                        Texts.s(R.string.sell_amount_ask, p.display),
                        textInput = TextInput(value = amount, onChange = setAmount)
                    )
                )
                items.add(Item(Texts.s(R.string.sell_amount_do)) {
                    val before = s.storage[screen.productId] ?: 0
                    val result = Selling.byAmount(s, screen.productId, amount())
                    if ((s.storage[screen.productId] ?: 0) < before) setAmount("")
                    act(result)
                })
            }
            items.add(Item(Texts.s(R.string.back)) { navigate(Screen.SellPick) })
        }

        is Screen.Princess -> {
            items.add(
                Item(
                    Texts.s(R.string.princess_header, s.princessFavour, s.princessStamp),
                    isHeading = true
                )
            )
            if (Engine.princessCanClaim(s, now)) {
                items.add(Item(Texts.s(R.string.princess_take, Engine.fmt(Engine.princessGift(s)))) {
                    act(Engine.princessVisit(s, System.currentTimeMillis()))
                })
            } else {
                val wait = Engine.princessNextGiftAt(now) - now
                items.add(Item(Texts.s(R.string.princess_taken, Durations.until(wait))))
            }
            items.add(Item(Texts.s(R.string.princess_favour_note)))
            items.add(Item(Texts.s(R.string.back_to_map)) { navigate(Screen.Map) })
        }

        is Screen.Codex -> items.addAll(codexRows(s, codex, navigate))
        is Screen.Statistics -> items.addAll(statisticsRows(s, s.bestGold, s.playMillis, navigate))
        is Screen.Help -> items.addAll(helpRows(navigate))

        is Screen.Estate -> items.addAll(estateRows(s, act, navigate))
        is Screen.Boosts -> items.addAll(boostRows(s, now, act, navigate))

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
