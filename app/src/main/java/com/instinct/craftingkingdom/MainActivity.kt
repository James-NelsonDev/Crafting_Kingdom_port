package com.instinct.craftingkingdom

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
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
        speech.stop()
        sound.pauseAll()
        if (Settings.notifications(this)) WatchService.start(this)
    }

    override fun onResume() {
        super.onResume()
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
}

@Composable
fun App(speech: Speech, sound: Sound) {
    val ctx = LocalContext.current
    var state by remember { mutableStateOf(Engine.load(ctx)) }
    var stack by remember { mutableStateOf(listOf<Screen>(Screen.Map)) }
    var focusIndex by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }
    var announcement by remember { mutableStateOf("") }
    var revision by remember { mutableIntStateOf(0) }
    var questCategory by remember { mutableStateOf("Selling") }
    val ascendGuard = remember { AscendGuard() }
    var ascendRevision by remember { mutableIntStateOf(0) }
    var focusedSlot by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var selectedSlot by remember { mutableStateOf<Pair<String, Int>?>(null) }
    val selfVoiced = remember { !talkBackRunning(ctx) }

    fun persist() { Engine.save(ctx, state) }

    /** the engine says what happened and which sound belongs to it; nothing is guessed from words */
    fun act(result: Msg) {
        val text = result.text()
        message = text
        announcement = text
        revision++
        persist()
        sound.play(result.sound)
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

    fun importSave(): Msg {
        val cb = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text = cb.primaryClip?.getItemAt(0)?.coerceToText(ctx)?.toString()
            ?: return Msg(R.string.clipboard_empty, sound = "error")
        return runCatching {
            state = GameState.fromJson(org.json.JSONObject(text))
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
                    val spoken = r.message.text()
                    announcement = spoken
                    val onSite = (stack.last() as? Screen.Location)?.name
                    val focused = selectedSlot ?: focusedSlot
                    if (focused != null && onSite == focused.first && r.slots.contains(focused)) {
                        sound.play("production_finished")
                    }
                    if (selfVoiced) speech.speak(spoken)
                }
            } else if (stack.last() is Screen.Location) {
                revision++
            }
            kotlinx.coroutines.delay(1000)
        }
    }

    val screen = stack.last()

    val items: List<Item> = remember(revision, screen, questCategory, ascendRevision) {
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
            selectCategory = { c -> questCategory = c; revision++ },
            exportSave = ::exportSave,
            importSave = ::importSave,
            applyVolumes = { sound.applyVolumes() },
            previewSound = { sound.play("click") },
            navigate = { s -> sound.play("popup_open"); stack = stack + s },
            amount = { TypedAmount.value },
            setAmount = { TypedAmount.value = it }
        )
    }

    LaunchedEffect(screen) {
        focusIndex = 0
        if (screen !is Screen.Location) selectedSlot = null
        // walking away from the castle cancels a half pressed ascend
        ascendGuard.cancel()
        ascendRevision++
    }

    LaunchedEffect(focusIndex, items.size, screen) {
        val it = items.getOrNull(focusIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0)))
        focusedSlot = if (it != null && it.slotIndex >= 0) it.locationName to it.slotIndex else null
    }

    LaunchedEffect(focusIndex, items.size) {
        if (selfVoiced && items.isNotEmpty()) {
            val i = focusIndex.coerceIn(0, items.size - 1)
            val extra = message
            speech.speak(
                if (extra != null && i == 0) Texts.s(R.string.message_then_item, extra, items[i].text)
                else items[i].text
            )
            message = null
        }
    }

    // production loops for as long as anything at this site is producing, manual or automated
    LaunchedEffect(screen, revision) {
        if (screen is Screen.Location) {
            val st = state.locations[screen.name]
            if (st != null && st.slots.any { it.producing }) sound.startProductionLoop(productionSoundFor(screen.name))
            else sound.stopProductionLoop()
        } else {
            sound.stopProductionLoop()
        }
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
        if (!selfVoiced) {
            Text(
                text = announcement,
                fontSize = 1.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite }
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

/** The map screen: one list of spoken rows, built without a Context so it can be tested. */
fun mapRows(s: GameState, now: Long, act: (Msg) -> Unit, navigate: (Screen) -> Unit): List<Item> {
    val items = mutableListOf<Item>()
    items.add(
        Item(
            Texts.s(
                R.string.map_header,
                Engine.fmt(s.gold),
                Engine.fmt(s.storageUsed().toLong()),
                Engine.fmt(s.storageCap.toLong()),
                s.ascensions + 1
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

    if (Engine.chestAvailable(s, now)) {
        // never above the heading or the Options row, so Options stays first
        val at = s.chestIndex.coerceIn(2, items.size)
        items.add(at, Item(Texts.s(R.string.nav_chest, Engine.fmt(Engine.chestValue(s)))) { act(Engine.openChest(s, now)) })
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
    selectCategory: (String) -> Unit,
    exportSave: () -> Msg,
    importSave: () -> Msg,
    applyVolumes: () -> Unit,
    previewSound: () -> Unit,
    navigate: (Screen) -> Unit,
    amount: () -> String,
    setAmount: (String) -> Unit
): List<Item> {
    val items = mutableListOf<Item>()
    val now = System.currentTimeMillis()

    when (screen) {
        is Screen.Map -> items.addAll(mapRows(s, now, act, navigate))

        is Screen.Location -> {
            val st = s.loc(screen.name)
            items.add(Item(Texts.s(R.string.screen_header, Data.siteName(screen.name), st.slots.size), isHeading = true))
            st.slots.forEachIndexed { index, slot ->
                val product = Data.product(slot.product)
                if (product == null) {
                    items.add(
                        Item(
                            Texts.s(R.string.slot_empty, index + 1),
                            slotIndex = index,
                            locationName = screen.name
                        ) { navigate(Screen.Picker(screen.name, index)) }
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
                        // a stopped slot says which product it is for, and why it stopped, so he
                        // does not have to press it and be told
                        val why = SlotStatus.idleReason(s, product)
                        when {
                            automated -> Texts.s(R.string.slot_idle_automated, index + 1, product.display, minutesLeft)
                            why != null -> Texts.s(why, index + 1, product.display)
                            else -> Texts.s(R.string.slot_idle, index + 1, product.display)
                        }
                    }
                    items.add(Item(line, slotIndex = index, locationName = screen.name) {
                        act(Engine.startProduction(s, screen.name, index, System.currentTimeMillis()))
                    })
                    items.add(
                        Item(
                            Texts.s(R.string.slot_change_product, index + 1),
                            slotIndex = index,
                            locationName = screen.name
                        ) { navigate(Screen.Picker(screen.name, index)) }
                    )
                    val autoLabel = AutomationLabel.of(s, index + 1, screen.name, index)
                    items.add(Item(autoLabel, slotIndex = index, locationName = screen.name) {
                        act(Engine.automate(s, screen.name, index, System.currentTimeMillis()))
                    })
                }
            }
            items.add(Item(Texts.s(R.string.buy_slot, Engine.fmt(s.slotPrice(screen.name, st.slots.size)))) {
                act(Engine.buySlot(s, screen.name))
            })
            items.add(Item(Texts.s(R.string.back_to_map)) { navigate(Screen.Map) })
        }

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
            val stocked = s.storage.filter { it.value > 0 }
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
            items.add(Item(Texts.s(R.string.princess_favour_note, s.princessFavour)))
            items.add(Item(Texts.s(R.string.back_to_map)) { navigate(Screen.Map) })
        }

        is Screen.Estate -> {
            val req = Engine.estateRequirements(s)
            items.add(
                Item(
                    Texts.s(
                        R.string.estate_header,
                        s.estateLevelsBuilt,
                        Data.homesteadLevels.size,
                        s.storageExtensionSize()
                    ),
                    isHeading = true
                )
            )
            if (req == null) {
                items.add(Item(Texts.s(R.string.estate_done)))
            } else {
                val needs = req.first
                val goldCost = req.second
                val needText = needs.joinToString(Texts.s(R.string.list_separator)) {
                    Texts.s(R.string.count_then_name, it.second, it.first)
                }
                items.add(Item(Texts.s(R.string.estate_needs, Engine.estateLevel(s), needText)))
                // what he already has, so he is not left guessing until a build fails
                val held = Engine.estateHeld(s)
                val heldText = needs.mapIndexed { i, need ->
                    Texts.s(R.string.count_then_name, held.getOrElse(i) { 0 }, Data.displayOf(need.first))
                }.joinToString(Texts.s(R.string.list_separator))
                items.add(Item(Texts.s(R.string.estate_have, heldText)))
                items.add(Item(Texts.s(R.string.estate_build_goods)) { act(Engine.buildEstateWithProducts(s)) })
                items.add(Item(Texts.s(R.string.estate_build_gold, Engine.fmt(goldCost))) {
                    act(Engine.buildEstateWithGold(s))
                })
            }
            items.add(Item(Texts.s(R.string.back_to_map)) { navigate(Screen.Map) })
        }

        is Screen.Boosts -> items.addAll(boostRows(s, now, act, navigate))

        is Screen.Castle -> {
            val board = Engine.questBoard(s, questCategory)
            // how many on this board he could claim right now, so he does not have to scan for them
            val readyToClaim = board.count { (q, claimed) -> !claimed && Engine.isComplete(s, q) }
            items.add(
                Item(
                    Texts.s(R.string.castle_header, categoryName(questCategory), readyToClaim),
                    isHeading = true
                )
            )
            for (cat in listOf("All", "Selling", "Boosts", "Gold", "Chests", "Storage", "Automations", "Slots")) {
                items.add(
                    Item(
                        if (cat == questCategory) Texts.s(R.string.quest_category_selected, categoryName(cat))
                        else Texts.s(R.string.quest_category_show, categoryName(cat))
                    ) { selectCategory(cat) }
                )
            }
            items.add(Item(Texts.s(R.string.quests_in_category, board.size)))
            for ((q, claimed) in board) {
                if (claimed) {
                    // a finished step stays on the ladder so he can see where he is
                    items.add(Item(Texts.s(R.string.quest_completed, Engine.describeQuest(s, q))))
                } else {
                    val progress = Engine.questProgress(s, q)
                    val done = progress >= q.taskValue
                    val desc = Engine.describeQuest(s, q)
                    if (done) {
                        items.add(
                            Item(
                                Texts.s(
                                    R.string.quest_progress_claim,
                                    desc,
                                    Engine.fmt(progress),
                                    Engine.fmt(q.taskValue)
                                )
                            ) { act(Engine.claim(s, q.id)) }
                        )
                    } else {
                        items.add(Item(Texts.s(R.string.quest_progress, desc, Engine.fmt(progress), Engine.fmt(q.taskValue))))
                    }
                    items.add(Item(Texts.s(R.string.quest_reroll, Engine.fmt(s.rerollCost()))) {
                        act(Engine.reroll(s, q.id))
                    })
                }
            }
            if (ascendArmed) {
                items.add(Item(Texts.s(R.string.ascend_ask, s.claims.size)) { ascendTap() })
                items.add(Item(Texts.s(R.string.ascend_cancel)) { ascendCancel() })
            } else {
                items.add(Item(Texts.s(R.string.ascend)) { ascendTap() })
            }
            items.add(Item(Texts.s(R.string.back_to_map)) { navigate(Screen.Map) })
        }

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
            items.add(Item(Texts.s(R.string.import_save)) { act(importSave()) })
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
    "ProductionSpeed" -> Texts.s(R.string.boost_effect_speed, -b.value, Data.siteName(b.affectedLocation))
    "BuildingCosts" -> Texts.s(R.string.boost_effect_slots, -b.value)
    "RecipeCost" -> Texts.s(R.string.boost_effect_unlocks, b.value)
    "InstantMoney" -> Texts.s(R.string.boost_effect_gold, Engine.fmt(Engine.boostGoldRate(s, b)))
    else -> b.rewardType
}
