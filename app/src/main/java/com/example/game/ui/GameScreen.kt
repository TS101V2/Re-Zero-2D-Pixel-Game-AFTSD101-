package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.game.data.SaveBackupEntity
import com.example.game.data.SaveSlotEntity
import com.example.game.engine.GameBalance
import com.example.game.engine.GameEngine
import com.example.game.model.GameSettings
import com.example.game.model.HudUiState
import com.example.game.model.ItemCategory
import com.example.game.model.PlayableCharacterId
import com.example.game.model.PlayerCombatInput
import com.example.game.model.ScreenRoute
import com.example.ui.theme.CrimsonBlood
import com.example.ui.theme.EmiliaIce
import com.example.ui.theme.EmeraldCrest
import com.example.ui.theme.SatellaViolet
import com.example.ui.theme.SubaruOrange
import kotlin.math.hypot

@Composable
fun ReZeroAppRoot(engine: GameEngine) {
    val hud by engine.hudState.collectAsStateWithLifecycle()
    val saveSlots by engine.saveSlots.collectAsStateWithLifecycle()
    val saveBackups by engine.saveBackups.collectAsStateWithLifecycle()
    val settings by engine.settings.collectAsStateWithLifecycle()

    when (hud.screen) {
        ScreenRoute.BOOTUP -> BootupCinematicOverlay(
            onSfx = { engine.triggerBootupSfx(it) },
            onAudioFade = { engine.updateBootupAudioFade(it) },
            onFinished = { engine.completeBootupCinematic() }
        ) {
            MainMenuScreen(
                hasSavedGame = engine.hasSavedGame(),
                saveSlots = saveSlots,
                settings = settings,
                onContinue = { engine.continueMostRecent() },
                onLoadSlot = { engine.loadFromSlot(it) },
                onStartNew = { engine.startNewGame() },
                onUpdateSettings = { engine.updateSettings(it) }
            )
        }

        ScreenRoute.MAIN_MENU -> MainMenuScreen(
            hasSavedGame = engine.hasSavedGame(),
            saveSlots = saveSlots,
            settings = settings,
            onContinue = { engine.continueMostRecent() },
            onLoadSlot = { engine.loadFromSlot(it) },
            onStartNew = { engine.startNewGame() },
            onUpdateSettings = { engine.updateSettings(it) }
        )

        ScreenRoute.RETURN_BY_DEATH -> ReturnByDeathOverlay(
            hud = hud,
            onAwaken = { engine.completeReturnByDeathRewind() }
        )

        ScreenRoute.PLAYING -> GamePlayScreen(
            engine = engine,
            hud = hud,
            saveSlots = saveSlots,
            saveBackups = saveBackups,
            settings = settings
        )
    }
}

@Composable
private fun GamePlayScreen(
    engine: GameEngine,
    hud: HudUiState,
    saveSlots: List<SaveSlotEntity>,
    saveBackups: List<SaveBackupEntity>,
    settings: GameSettings
) {
    val focusRequester = remember { FocusRequester() }
    val pressedKeys = remember { mutableSetOf<Key>() }
    var sprintToggled by remember { mutableStateOf(false) }
    var guardKeyDownMs by remember { mutableLongStateOf(0L) }
    var showExpandedMiniMap by remember { mutableStateOf(false) }

    fun recomputeKeyAxes() {
        var kx = 0f
        var ky = 0f
        if (Key.A in pressedKeys || Key.DirectionLeft in pressedKeys) kx -= 1f
        if (Key.D in pressedKeys || Key.DirectionRight in pressedKeys) kx += 1f
        if (Key.W in pressedKeys || Key.DirectionUp in pressedKeys) ky -= 1f
        if (Key.S in pressedKeys || Key.DirectionDown in pressedKeys) ky += 1f
        engine.keyMoveX = kx
        engine.keyMoveY = ky
        engine.isSprinting = sprintToggled || (Key.ShiftLeft in pressedKeys) || (Key.ShiftRight in pressedKeys)
    }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    BackHandler(enabled = true) {
        when {
            showExpandedMiniMap -> showExpandedMiniMap = false
            hud.activeCinematic != null -> engine.advanceCutscene()
            hud.openMenuTab != null -> engine.openMenu(null)
            hud.dialogue != null -> engine.advanceDialogue()
            else -> engine.openMenu("PAUSE")
        }
    }

    val activeSp = hud.persistentMemory.skillPoints[hud.activeCharacter.name] ?: 0
    val leftHanded = settings.leftHandedMode

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { ev ->
                val isDown = ev.type == KeyEventType.KeyDown
                val isUp = ev.type == KeyEventType.KeyUp
                if (!isDown && !isUp) return@onPreviewKeyEvent false

                if (hud.activeCinematic != null) {
                    return@onPreviewKeyEvent when (ev.key) {
                        Key.Spacebar, Key.Enter, Key.E -> { if (isDown) engine.advanceCutscene(); true }
                        Key.Escape -> { if (isDown) engine.skipCutscene(); true }
                        Key.F -> { if (isDown) engine.toggleCinematicSpeed(); true }
                        else -> true
                    }
                }

                when (ev.key) {
                    Key.W, Key.A, Key.S, Key.D,
                    Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight,
                    Key.ShiftLeft, Key.ShiftRight -> {
                        if (isDown) pressedKeys.add(ev.key) else pressedKeys.remove(ev.key)
                        recomputeKeyAxes()
                        true
                    }
                    Key.E -> { if (isDown) engine.interactNearest(); true }
                    Key.Spacebar, Key.Enter -> {
                        if (isDown) {
                            if (hud.dialogue != null) engine.advanceDialogue()
                            else if (hud.combatUnlocked) engine.handleCombatInput(PlayerCombatInput.PUNCH_TAP)
                        }
                        true
                    }
                    Key.K -> {
                        if (isDown && hud.combatUnlocked) engine.handleCombatInput(PlayerCombatInput.KICK)
                        true
                    }
                    Key.V -> {
                        if (isDown && hud.combatUnlocked) engine.handleCombatInput(PlayerCombatInput.PUSH)
                        true
                    }
                    Key.G -> {
                        if (isDown && hud.combatUnlocked) {
                            if (guardKeyDownMs == 0L) {
                                guardKeyDownMs = System.currentTimeMillis()
                                engine.setBlocking(true)
                            }
                        } else if (isUp && guardKeyDownMs > 0L) {
                            val held = System.currentTimeMillis() - guardKeyDownMs
                            guardKeyDownMs = 0L
                            engine.setBlocking(false)
                            if (held < GameBalance.GUARD_PARRY_TAP_MS) {
                                engine.handleCombatInput(PlayerCombatInput.GUARD_TAP)
                            } else {
                                engine.handleCombatInput(PlayerCombatInput.GUARD_HOLD_RELEASE)
                            }
                        }
                        true
                    }
                    Key.Q, Key.F -> {
                        if (isDown && hud.combatUnlocked) engine.triggerPlayerSpecial()
                        true
                    }
                    Key.C -> { if (isDown && hud.dodgeUnlocked) engine.triggerDodge(); true }
                    Key.I -> { if (isDown && hud.menuUnlocked) engine.openMenu(if (hud.openMenuTab == "INVENTORY") null else "INVENTORY"); true }
                    Key.J -> { if (isDown && hud.menuUnlocked) engine.openMenu(if (hud.openMenuTab == "QUESTS") null else "QUESTS"); true }
                    Key.M -> { if (isDown && hud.menuUnlocked) engine.openMenu(if (hud.openMenuTab == "MAP") null else "MAP"); true }
                    Key.T -> { if (isDown && hud.menuUnlocked) engine.openMenu(if (hud.openMenuTab == "SKILLS") null else "SKILLS"); true }
                    Key.Escape -> { if (isDown) engine.openMenu(if (hud.openMenuTab == null) "PAUSE" else null); true }
                    Key.One -> { if (isDown && hud.partySwitchUnlocked) engine.switchPlayableCharacter(PlayableCharacterId.SUBARU); true }
                    Key.Two -> { if (isDown && hud.partySwitchUnlocked) engine.switchPlayableCharacter(PlayableCharacterId.EMILIA); true }
                    Key.Three -> { if (isDown && hud.partySwitchUnlocked) engine.switchPlayableCharacter(PlayableCharacterId.REM); true }
                    Key.Four -> { if (isDown && hud.partySwitchUnlocked) engine.switchPlayableCharacter(PlayableCharacterId.RAM); true }
                    Key.Five -> { if (isDown && hud.partySwitchUnlocked) engine.switchPlayableCharacter(PlayableCharacterId.BEATRICE); true }
                    else -> false
                }
            }
    ) {
        // 1. Live 2D HD Pixel-Art World Canvas
        WorldCanvasView(engine = engine, modifier = Modifier.fillMaxSize())

        // 2. Retro Dark-Blue Pixel Top HUD (hidden during live cinematics for unobstructed letterbox framing)
        if (hud.activeCinematic == null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .safeDrawingPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                // Top-Left: Retro Dark-Blue Fighter Card with Pixel-Bordered Portrait Box
                RetroPixelBox(
                    modifier = Modifier.width(236.dp),
                    contentPadding = PaddingValues(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val charRes = when (hud.activeCharacter) {
                            PlayableCharacterId.SUBARU -> R.drawable.img_portrait_subaru
                            PlayableCharacterId.EMILIA -> R.drawable.img_portrait_emilia
                            PlayableCharacterId.REM -> R.drawable.img_portrait_rem
                            PlayableCharacterId.RAM -> R.drawable.img_portrait_ram
                            PlayableCharacterId.BEATRICE -> R.drawable.img_portrait_beatrice
                        }
                        val activeName = hud.activeCharacter.effectiveDisplayName(hud.emiliaNameKnown)
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .background(Color(0xFF060B1E))
                                .border(1.5.dp, RetroPixelGold, RoundedCornerShape(2.dp))
                                .padding(2.dp)
                                .clickable(enabled = hud.partySwitchUnlocked && hud.unlockedCharacters.size > 1) {
                                    val list = hud.unlockedCharacters
                                    if (list.size > 1) {
                                        val nextIdx = (list.indexOf(hud.activeCharacter) + 1) % list.size
                                        engine.switchPlayableCharacter(list[nextIdx])
                                    }
                                }
                                .testTag("switch_character_badge")
                        ) {
                            Image(
                                painter = painterResource(id = charRes),
                                contentDescription = activeName,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.TopCenter
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    text = activeName.substringBefore(" ").uppercase(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = RetroPixelGold,
                                    maxLines = 1
                                )
                                Text(
                                    text = "L${hud.loopCount} ${hud.copperCoins}C",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                            AnimatedVisibility(visible = hud.combatUnlocked) {
                                Column {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    RetroPixelBar(
                                        progress = hud.hp.toFloat() / hud.maxHp.coerceAtLeast(1),
                                        fillColor = CrimsonBlood,
                                        height = 7.dp
                                    )
                                    AnimatedVisibility(visible = !hud.magicLocked || hud.magicUnlocked) {
                                        Column {
                                            Spacer(modifier = Modifier.height(3.dp))
                                            RetroPixelBar(
                                                progress = hud.mp.toFloat() / hud.maxMp.coerceAtLeast(1),
                                                fillColor = EmiliaIce,
                                                height = 5.dp
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (!hud.magicLocked || hud.magicUnlocked) {
                                            "HP ${hud.hp}/${hud.maxHp} MP ${hud.mp}"
                                        } else {
                                            "HP ${hud.hp}/${hud.maxHp} ST ${hud.stamina.toInt()}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(top = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Top-Center: Boss Bar & Messages take priority at the very top; hide location & quest bars when active to keep view clean
                val hasActiveBoss = hud.bossName != null && hud.bossMaxHp > 0
                val hasTopMessage = !hud.toastMessage.isNullOrBlank()
                val showLocationAndQuest = !hasActiveBoss && !hasTopMessage

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (showLocationAndQuest) {
                        RetroPixelBox(contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                            Text(
                                text = "${hud.mapDisplayName.uppercase()} • ${hud.timePhase.label.uppercase()} • ${hud.weather.label.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val stepPrefix = if (hud.storyStepTotal > 0) {
                            "[${hud.storyChapterLabel} • ${hud.storyStep}/${hud.storyStepTotal}] "
                        } else ""
                        RetroPixelBox(
                            modifier = Modifier
                                .widthIn(max = 460.dp)
                                .clickable { engine.openMenu("QUESTS") }
                                .testTag("quest_objective_banner"),
                            borderColor = RetroPixelGold,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${stepPrefix}▶ ${hud.activeQuestObjective}",
                                style = MaterialTheme.typography.labelSmall,
                                color = RetroPixelGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val crossHint = hud.waypointCrossMapHint
                        if (!crossHint.isNullOrBlank()) {
                            RetroPixelBox(
                                modifier = Modifier
                                    .widthIn(max = 360.dp)
                                    .testTag("quest_cross_map_hint"),
                                borderColor = EmiliaIce,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "▶ $crossHint",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmiliaIce,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (hasActiveBoss) {
                        val bossLabel = hud.bossName.orEmpty()
                        RetroPixelBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 440.dp)
                                .testTag("boss_health_bar"),
                            borderColor = if (hud.bossWinded) RetroPixelGold else CrimsonBlood,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${bossLabel.uppercase()}  [P${hud.bossPhase}]",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = CrimsonBlood,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "${hud.bossHp}/${hud.bossMaxHp}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White
                                        )
                                        if (hud.bossWinded) {
                                            Text(
                                                text = "WINDED!",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = RetroPixelGold
                                            )
                                        }
                                        if (hud.bossCoatActive) {
                                            Text("WARD", style = MaterialTheme.typography.labelSmall, color = SatellaViolet)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                RetroPixelBar(
                                    progress = hud.bossHp.toFloat() / hud.bossMaxHp,
                                    fillColor = when (hud.bossPhase) {
                                        3 -> CrimsonBlood
                                        2 -> Color(0xFFD946EF)
                                        else -> SatellaViolet
                                    },
                                    height = 8.dp
                                )
                            }
                        }
                    }

                    if (hasTopMessage) {
                        RetroPixelBox(
                            modifier = Modifier
                                .widthIn(max = 460.dp)
                                .testTag("top_toast_banner"),
                            borderColor = RetroPixelGold,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = hud.toastMessage.orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    AnimatedVisibility(visible = hud.encounterHint != null && !hasTopMessage && settings.showMiniHints) {
                        RetroPixelBox(
                            modifier = Modifier
                                .widthIn(max = 420.dp)
                                .testTag("encounter_hint_chip"),
                            borderColor = EmiliaIce,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "✦ ${hud.encounterHint.orEmpty()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmiliaIce,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Top-Right: Menu Action Squares + Floating Combo Counter HUD
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AnimatedVisibility(visible = hud.menuUnlocked) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                HudIconButton(Icons.Default.Backpack, "Inventory", "hud_bag_button") { engine.openMenu("INVENTORY") }
                                HudIconButton(
                                    icon = Icons.Default.AutoAwesome,
                                    description = "Skills",
                                    tag = "hud_skills_button",
                                    badgeText = if (activeSp > 0) "$activeSp" else null
                                ) { engine.openMenu("SKILLS") }
                                HudIconButton(Icons.Default.Book, "Quests", "hud_quests_button") { engine.openMenu("QUESTS") }
                                HudIconButton(Icons.Default.Map, "World Map", "hud_map_button") { engine.openMenu("MAP") }
                            }
                        }
                        HudIconButton(Icons.Default.Pause, "Pause Menu", "hud_pause_button") { engine.openMenu("PAUSE") }
                    }

                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ComboCounterHud(hud = hud)
                        if (hud.dialogue == null && hud.activeCinematic == null && hud.openMenuTab == null) {
                            MiniMapWidget(
                                engine = engine,
                                hud = hud,
                                onExpandClick = { showExpandedMiniMap = true }
                            )
                        }
                    }
                }
            }
            }
        }

        // Floating Trade Feedback Popup (e.g., "+54c", "HAGGLE -15%!")
        AnimatedVisibility(
            visible = hud.tradePopup != null,
            modifier = Modifier
                .align(Alignment.TopStart)
                .safeDrawingPadding()
                .padding(start = 18.dp, top = 84.dp)
        ) {
            RetroPixelBox(
                borderColor = EmeraldCrest,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = hud.tradePopup.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = EmeraldCrest
                )
            }
        }

        // Toast notifications are rendered directly inside the Top-Center HUD column above (replacing location & quest bars while visible).

        // Grab-Escape Prompt Bar (centered above touch controls when grabbed by a brute/thug)
        AnimatedVisibility(
            visible = hud.isGrabbed && hud.dialogue == null && hud.openMenuTab == null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(bottom = 26.dp)
        ) {
            RetroPixelBox(
                modifier = Modifier
                    .width(260.dp)
                    .testTag("grab_escape_bar"),
                borderColor = CrimsonBlood,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "GRABBED! TAP PUSH OR MASH PUNCH",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFFFB4B4)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    RetroPixelBar(
                        progress = hud.grabEscapeRatio.coerceIn(0f, 1f),
                        fillColor = RetroPixelGold,
                        height = 8.dp
                    )
                }
            }
        }

        // 3. Ergonomic Landscape Touch Controls (Multi-pointer Circular Action Ring + Left-Handed Mirror)
        if (hud.activeCinematic == null && hud.dialogue == null && hud.openMenuTab == null) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                val availW = maxWidth
                val joyAlignment = if (leftHanded) Alignment.BottomEnd else Alignment.BottomStart
                val ringAlignment = if (leftHanded) Alignment.BottomStart else Alignment.BottomEnd

                // Movement Joystick + Sprint Toggle
                Row(
                    modifier = Modifier.align(joyAlignment),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (leftHanded) {
                        SprintToggleButton(
                            visible = hud.combatUnlocked,
                            sprintToggled = sprintToggled,
                            onToggle = {
                                sprintToggled = !sprintToggled
                                engine.isSprinting = sprintToggled
                            }
                        )
                    }
                    VirtualJoystick(
                        onMove = { dx, dy ->
                            engine.joyX = dx
                            engine.joyY = dy
                        },
                        modifier = Modifier.testTag("virtual_joystick")
                    )
                    if (!leftHanded) {
                        SprintToggleButton(
                            visible = hud.combatUnlocked,
                            sprintToggled = sprintToggled,
                            onToggle = {
                                sprintToggled = !sprintToggled
                                engine.isSprinting = sprintToggled
                            }
                        )
                    }
                }

                // Combat Circular Action Ring + Dodge + Interact Prompt
                Column(
                    modifier = Modifier.align(ringAlignment),
                    horizontalAlignment = if (leftHanded) Alignment.Start else Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (hud.interactionPrompt != null) {
                        RetroPixelBox(
                            modifier = Modifier
                                .clickable { engine.interactNearest() }
                                .testTag("interact_button"),
                            borderColor = RetroPixelGold,
                            topColor = Color(0xFF244599),
                            bottomColor = Color(0xFF142863),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Default.TouchApp,
                                    contentDescription = "Interact",
                                    tint = RetroPixelGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    hud.interactionPrompt.uppercase(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = hud.combatUnlocked) {
                        val magicProvider = MagicButtonProvider(
                            isLocked = hud.magicLocked,
                            label = hud.magicSpellLabel,
                            cooldownRatio = hud.specialCooldownRatio,
                            lowFlash = hud.magicLowFlash
                        )
                        val healCount = remember(hud.inventory) {
                            hud.inventory
                                .filter { it.category == ItemCategory.CONSUMABLE && it.healHp > 0 }
                                .sumOf { it.quantity }
                        }
                        ActionRingOverlay(
                            hud = hud,
                            magicProvider = magicProvider,
                            leftHanded = leftHanded,
                            availableWidthDp = availW,
                            onInput = { input -> engine.handleCombatInput(input) },
                            onSetBlocking = { blocking -> engine.setBlocking(blocking) },
                            onDodge = { engine.triggerDodge() },
                            onQuickHeal = { engine.quickUseHealingItem() },
                            healItemCount = healCount,
                            dodgeUnlocked = hud.dodgeUnlocked
                        )
                    }
                }
            }
        }

        if (showExpandedMiniMap && hud.dialogue == null && hud.activeCinematic == null && hud.openMenuTab == null) {
            ExpandedMiniMapModal(
                engine = engine,
                hud = hud,
                onDismiss = { showExpandedMiniMap = false }
            )
        }

        if (hud.dialogue != null) {
            DialogueOverlay(
                dialogue = hud.dialogue,
                emiliaNameKnown = hud.emiliaNameKnown,
                onAdvance = { engine.advanceDialogue() },
                onSelectChoice = { engine.selectDialogueChoice(it) },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        if (hud.openMenuTab != null) {
            RpgMenuModal(
                hud = hud,
                saveSlots = saveSlots,
                saveBackups = saveBackups,
                settings = settings,
                computeSellPrice = { shopId, item -> engine.computeSellPrice(shopId, item) },
                isItemEquipped = { itemId -> engine.isItemEquipped(itemId) },
                onSelectTab = { engine.openMenu(it) },
                onUseItem = { engine.useInventoryItem(it) },
                onEquipItem = { engine.equipItem(it) },
                onUnequipSlot = { engine.unequipSlot(it) },
                onUnlockSkill = { engine.unlockSkillNode(it) },
                onBindSpell = { charId, spellId -> engine.bindSpell(charId, spellId) },
                onBuyItem = { engine.buyShopItem(it) },
                onSellItem = { engine.sellInventoryItem(it) },
                onAttemptHaggle = { engine.attemptHaggle(it) },
                onSwitchCharacter = { engine.switchPlayableCharacter(it) },
                onFastTravel = { m, tx, ty -> engine.warpToMap(m, tx, ty) },
                onSaveSlot = { id, lbl -> engine.saveToSlot(id, lbl) },
                onLoadSlot = { id -> engine.loadFromSlot(id) },
                onRestoreBackup = { backupId -> engine.restoreBackup(backupId) },
                onDeleteBackup = { backupId -> engine.deleteBackup(backupId) },
                onExportJson = { engine.exportCurrentSaveJson() },
                onImportJson = { raw -> engine.importSaveJson(raw) },
                onUpdateSettings = { engine.updateSettings(it) },
                onExitToTitle = { engine.returnToMainMenu() }
            )
        }

        if (hud.activeCinematic != null) {
            CinematicOverlay(
                cinematic = hud.activeCinematic,
                onAdvance = { engine.advanceCutscene() },
                onSkip = { engine.skipCutscene() },
                onToggleSpeed = { engine.toggleCinematicSpeed() }
            )
        }
    }
}

@Composable
private fun SprintToggleButton(
    visible: Boolean,
    sprintToggled: Boolean,
    onToggle: () -> Unit
) {
    AnimatedVisibility(visible = visible) {
        RetroPixelBox(
            modifier = Modifier
                .size(48.dp)
                .clickable { onToggle() }
                .testTag("sprint_button"),
            borderColor = if (sprintToggled) SubaruOrange else RetroPixelRim,
            topColor = if (sprintToggled) Color(0xFF284699) else RetroNavyTop,
            contentPadding = PaddingValues(0.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                    contentDescription = "Toggle Sprint",
                    tint = if (sprintToggled) SubaruOrange else Color.White
                )
            }
        }
    }
}

@Composable
private fun HudIconButton(
    icon: ImageVector,
    description: String,
    tag: String,
    badgeText: String? = null,
    onClick: () -> Unit
) {
    Box(modifier = Modifier.size(48.dp)) {
        RetroPixelBox(
            modifier = Modifier
                .fillMaxSize()
                .testTag(tag),
            contentPadding = PaddingValues(0.dp)
        ) {
            IconButton(onClick = onClick, modifier = Modifier.fillMaxSize()) {
                Icon(icon, contentDescription = description, tint = Color.White)
            }
        }
        if (badgeText != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .background(RetroPixelGold, RoundedCornerShape(3.dp))
                    .border(1.dp, Color(0xFF0A1026), RoundedCornerShape(3.dp))
                    .padding(horizontal = 4.dp, vertical = 0.5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badgeText,
                    color = Color(0xFF0A1026),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun ActionSquareButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    sizeDp: Int,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    RetroPixelBox(
        modifier = modifier
            .size(sizeDp.dp)
            .clickable { onClick() }
            .testTag(testTag),
        borderColor = tint,
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size((sizeDp * 0.46f).dp))
        }
    }
}

@Composable
private fun VirtualJoystick(
    onMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .size(126.dp)
            .pointerInput(Unit) {
                val maxR = size.width / 2f - 28f
                detectDragGestures(
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val next = knobOffset + dragAmount
                        val dist = hypot(next.x, next.y)
                        val clamped = if (dist > maxR && dist > 0f) {
                            Offset(next.x / dist * maxR, next.y / dist * maxR)
                        } else {
                            next
                        }
                        knobOffset = clamped
                        onMove((clamped.x / maxR).coerceIn(-1f, 1f), (clamped.y / maxR).coerceIn(-1f, 1f))
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.width / 2f - 4f
            val inkDark = Color(0xFF0C0E14)
            val bezelGray = Color(0xC97D8492)
            val padFill = Color(0xBA24272F)
            val knobWhite = Color(0xFFF6F7FA)

            // Soft drop shadow
            drawCircle(Color(0x66000000), radius = outerR + 3f, center = Offset(center.x, center.y + 3f))
            // Thick silver-gray outer bezel ring
            drawCircle(padFill, radius = outerR, center = center)
            drawCircle(bezelGray, radius = outerR - 3.5f, center = center, style = Stroke(width = 7.0f))
            // Crisp dark ink outer & inner hairline borders around bezel
            drawCircle(inkDark, radius = outerR, center = center, style = Stroke(width = 2.0f))
            drawCircle(inkDark.copy(alpha = 0.8f), radius = outerR - 7.5f, center = center, style = Stroke(width = 2.0f))

            // Four subtle inward/outward cardinal notch triangles (N, S, E, W) on outer ring
            val notchCol = Color(0xFF474C57)
            val tipDist = outerR - 11.5f
            val baseDist = outerR - 2.2f
            val halfSpan = 8.5f
            val notches = Path().apply {
                // North
                moveTo(center.x - halfSpan, center.y - baseDist)
                lineTo(center.x, center.y - tipDist)
                lineTo(center.x + halfSpan, center.y - baseDist)
                close()
                // South
                moveTo(center.x - halfSpan, center.y + baseDist)
                lineTo(center.x, center.y + tipDist)
                lineTo(center.x + halfSpan, center.y + baseDist)
                close()
                // West
                moveTo(center.x - baseDist, center.y - halfSpan)
                lineTo(center.x - tipDist, center.y)
                lineTo(center.x - baseDist, center.y + halfSpan)
                close()
                // East
                moveTo(center.x + baseDist, center.y - halfSpan)
                lineTo(center.x + tipDist, center.y)
                lineTo(center.x + baseDist, center.y + halfSpan)
                close()
            }
            drawPath(notches, color = notchCol)

            // Four crisp bright cardinal indicator chevrons just inside bezel
            val triCol = Color(0xFFB5BCC9)
            val tTip = outerR - 1.8f
            val tBase = outerR - 7.8f
            val tSpan = 4.2f
            val ptrs = Path().apply {
                moveTo(center.x - tSpan, center.y - tBase)
                lineTo(center.x, center.y - tTip)
                lineTo(center.x + tSpan, center.y - tBase)
                close()
                moveTo(center.x - tSpan, center.y + tBase)
                lineTo(center.x, center.y + tTip)
                lineTo(center.x + tSpan, center.y + tBase)
                close()
                moveTo(center.x - tBase, center.y - tSpan)
                lineTo(center.x - tTip, center.y)
                lineTo(center.x - tBase, center.y + tSpan)
                close()
                moveTo(center.x + tBase, center.y - tSpan)
                lineTo(center.x + tTip, center.y)
                lineTo(center.x + tBase, center.y + tSpan)
                close()
            }
            drawPath(ptrs, color = triCol)

            // Bright white circular thumb knob with crisp dark outline & 4-way pixel D-pad cross
            val kc = center + knobOffset
            val knobR = size.width * 0.195f
            drawCircle(Color(0x70000000), radius = knobR + 2.5f, center = Offset(kc.x, kc.y + 2.5f))
            drawCircle(inkDark, radius = knobR + 2.2f, center = kc)
            drawCircle(knobWhite, radius = knobR, center = kc)

            // Dark 4-way pixel D-pad cross inside thumb knob
            val armThick = knobR * 0.44f
            val armLen = knobR * 1.48f
            drawRoundRect(
                color = Color(0xFF1F232B),
                topLeft = Offset(kc.x - armThick / 2f, kc.y - armLen / 2f),
                size = Size(armThick, armLen),
                cornerRadius = CornerRadius(2f, 2f)
            )
            drawRoundRect(
                color = Color(0xFF1F232B),
                topLeft = Offset(kc.x - armLen / 2f, kc.y - armThick / 2f),
                size = Size(armLen, armThick),
                cornerRadius = CornerRadius(2f, 2f)
            )
            // Small white center pip & tiny directional pips inside D-pad cross
            drawCircle(knobWhite, radius = knobR * 0.11f, center = kc)
            val pipOff = knobR * 0.50f
            val pipR = knobR * 0.08f
            drawCircle(knobWhite, radius = pipR, center = Offset(kc.x, kc.y - pipOff))
            drawCircle(knobWhite, radius = pipR, center = Offset(kc.x, kc.y + pipOff))
            drawCircle(knobWhite, radius = pipR, center = Offset(kc.x - pipOff, kc.y))
            drawCircle(knobWhite, radius = pipR, center = Offset(kc.x + pipOff, kc.y))
        }
    }
}
