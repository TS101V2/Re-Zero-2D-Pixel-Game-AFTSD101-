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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsKabaddi
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.game.engine.GameEngine
import com.example.game.model.PlayableCharacterId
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
    val settings by engine.settings.collectAsStateWithLifecycle()

    when (hud.screen) {
        ScreenRoute.MAIN_MENU -> MainMenuScreen(
            hasSavedGame = engine.hasSavedGame(),
            settings = settings,
            onContinue = { engine.continueMostRecent() },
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
            settings = settings
        )
    }
}

@Composable
private fun GamePlayScreen(
    engine: GameEngine,
    hud: com.example.game.model.HudUiState,
    saveSlots: List<com.example.game.data.SaveSlotEntity>,
    settings: com.example.game.model.GameSettings
) {
    val focusRequester = remember { FocusRequester() }
    val pressedKeys = remember { mutableSetOf<Key>() }
    var sprintToggled by remember { mutableStateOf(false) }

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
            hud.activeCutscene != null -> engine.advanceCutscene()
            hud.openMenuTab != null -> engine.openMenu(null)
            hud.dialogue != null -> engine.advanceDialogue()
            else -> engine.openMenu("PAUSE")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { ev ->
                val isDown = ev.type == KeyEventType.KeyDown
                val isUp = ev.type == KeyEventType.KeyUp
                if (!isDown && !isUp) return@onPreviewKeyEvent false

                if (hud.activeCutscene != null) {
                    return@onPreviewKeyEvent when (ev.key) {
                        Key.Spacebar, Key.Enter, Key.E -> { if (isDown) engine.advanceCutscene(); true }
                        Key.Escape -> { if (isDown) engine.skipCutscene(); true }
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
                            else if (hud.combatUnlocked) engine.triggerPlayerAttack()
                        }
                        true
                    }
                    Key.Q, Key.F -> { if (isDown && hud.magicUnlocked) engine.triggerPlayerSpecial(); true }
                    Key.C -> { if (isDown && hud.dodgeUnlocked) engine.triggerDodge(); true }
                    Key.I -> { if (isDown && hud.menuUnlocked) engine.openMenu(if (hud.openMenuTab == "INVENTORY") null else "INVENTORY"); true }
                    Key.J -> { if (isDown && hud.menuUnlocked) engine.openMenu(if (hud.openMenuTab == "QUESTS") null else "QUESTS"); true }
                    Key.M -> { if (isDown && hud.menuUnlocked) engine.openMenu(if (hud.openMenuTab == "MAP") null else "MAP"); true }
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

        // 2. Retro Dark-Blue Pixel Top HUD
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
                    modifier = Modifier.width(232.dp),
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
                                    AnimatedVisibility(visible = hud.magicUnlocked) {
                                        Column {
                                            Spacer(modifier = Modifier.height(3.dp))
                                            RetroPixelBar(
                                                progress = hud.mp.toFloat() / hud.maxMp.coerceAtLeast(1),
                                                fillColor = EmiliaIce,
                                                height = 6.dp
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (hud.magicUnlocked) "HP ${hud.hp}/${hud.maxHp} MP ${hud.mp}" else "HP ${hud.hp}/${hud.maxHp}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(top = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Top-Center: Retro Region & Objective Banners
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    RetroPixelBox(contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                        Text(
                            text = "${hud.mapDisplayName.uppercase()} • ${hud.timePhase.label.uppercase()} • ${hud.weather.label.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    RetroPixelBox(
                        modifier = Modifier.widthIn(max = 420.dp),
                        borderColor = RetroPixelGold,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "▶ ${hud.activeQuestObjective}",
                            style = MaterialTheme.typography.labelSmall,
                            color = RetroPixelGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (hud.bossName != null && hud.bossMaxHp > 0) {
                        RetroPixelBox(
                            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
                            borderColor = CrimsonBlood,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(hud.bossName.uppercase(), style = MaterialTheme.typography.labelSmall, color = CrimsonBlood)
                                    if (hud.bossCoatActive) {
                                        Text("WARD", style = MaterialTheme.typography.labelSmall, color = SatellaViolet)
                                    }
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                RetroPixelBar(
                                    progress = hud.bossHp.toFloat() / hud.bossMaxHp,
                                    fillColor = SatellaViolet,
                                    height = 8.dp
                                )
                            }
                        }
                    }
                }

                // Top-Right: Retro Dark-Blue Menu Action Squares (progressive unlock)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AnimatedVisibility(visible = hud.menuUnlocked) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            HudIconButton(Icons.Default.Backpack, "Inventory", "hud_bag_button") { engine.openMenu("INVENTORY") }
                            HudIconButton(Icons.Default.Book, "Quests", "hud_quests_button") { engine.openMenu("QUESTS") }
                            HudIconButton(Icons.Default.Map, "World Map", "hud_map_button") { engine.openMenu("MAP") }
                        }
                    }
                    HudIconButton(Icons.Default.Pause, "Pause Menu", "hud_pause_button") { engine.openMenu("PAUSE") }
                }
            }
        }

        // Toast Notification Banner
        AnimatedVisibility(
            visible = hud.toastMessage != null,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .safeDrawingPadding()
                .padding(top = 74.dp)
        ) {
            RetroPixelBox(
                borderColor = RetroPixelGold,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text(
                    text = hud.toastMessage.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White
                )
            }
        }

        // 3. Ergonomic Landscape Touch Controls (Retro-styled dark-blue & gold, progressive unlock)
        if (hud.activeCutscene == null && hud.dialogue == null && hud.openMenuTab == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.align(Alignment.BottomStart),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    VirtualJoystick(
                        onMove = { dx, dy ->
                            engine.joyX = dx
                            engine.joyY = dy
                        },
                        modifier = Modifier.testTag("virtual_joystick")
                    )

                    AnimatedVisibility(visible = hud.combatUnlocked) {
                        RetroPixelBox(
                            modifier = Modifier
                                .size(48.dp)
                                .clickable {
                                    sprintToggled = !sprintToggled
                                    engine.isSprinting = sprintToggled
                                }
                                .testTag("sprint_button"),
                            borderColor = if (sprintToggled) SubaruOrange else RetroPixelRim,
                            topColor = if (sprintToggled) Color(0xFF284699) else RetroNavyTop,
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.DirectionsRun,
                                    contentDescription = "Toggle Sprint",
                                    tint = if (sprintToggled) SubaruOrange else Color.White
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.align(Alignment.BottomEnd),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (hud.interactionPrompt != null) {
                        RetroPixelBox(
                            modifier = Modifier
                                .clickable { engine.interactNearest() }
                                .testTag("interact_button"),
                            borderColor = RetroPixelGold,
                            topColor = Color(0xFF244599),
                            bottomColor = Color(0xFF142863),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.TouchApp, contentDescription = "Interact", tint = RetroPixelGold, modifier = Modifier.size(18.dp))
                                Text(hud.interactionPrompt.uppercase(), style = MaterialTheme.typography.labelLarge, color = Color.White)
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedVisibility(visible = hud.combatUnlocked) {
                            RetroPixelBox(
                                modifier = Modifier
                                    .size(50.dp)
                                    .pointerInput(Unit) {
                                        detectTapGestures(
                                            onPress = {
                                                engine.setBlocking(true)
                                                tryAwaitRelease()
                                                engine.setBlocking(false)
                                            }
                                        )
                                    }
                                    .testTag("block_button"),
                                borderColor = if (hud.isBlocking) EmiliaIce else RetroPixelRim,
                                topColor = if (hud.isBlocking) Color(0xFF225599) else RetroNavyTop,
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Shield, contentDescription = "Block", tint = EmiliaIce)
                                }
                            }
                        }

                        AnimatedVisibility(visible = hud.dodgeUnlocked) {
                            ActionSquareButton(
                                icon = Icons.Default.DirectionsRun,
                                label = "Dodge",
                                tint = EmeraldCrest,
                                sizeDp = 50,
                                testTag = "dodge_button",
                                onClick = { engine.triggerDodge() }
                            )
                        }

                        AnimatedVisibility(visible = hud.magicUnlocked) {
                            ActionSquareButton(
                                icon = Icons.Default.AutoAwesome,
                                label = "Special",
                                tint = if (hud.specialCooldownRatio > 0f) Color.Gray else SatellaViolet,
                                sizeDp = 54,
                                testTag = "special_button",
                                onClick = { engine.triggerPlayerSpecial() }
                            )
                        }

                        AnimatedVisibility(visible = hud.combatUnlocked) {
                            ActionSquareButton(
                                icon = Icons.Default.SportsKabaddi,
                                label = "Attack",
                                tint = RetroPixelGold,
                                sizeDp = 62,
                                testTag = "attack_button",
                                onClick = { engine.triggerPlayerAttack() }
                            )
                        }
                    }
                }
            }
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
                settings = settings,
                onSelectTab = { engine.openMenu(it) },
                onUseItem = { engine.useInventoryItem(it) },
                onBuyItem = { engine.buyShopItem(it) },
                onSwitchCharacter = { engine.switchPlayableCharacter(it) },
                onFastTravel = { m, tx, ty -> engine.warpToMap(m, tx, ty) },
                onSaveSlot = { id, lbl -> engine.saveToSlot(id, lbl) },
                onLoadSlot = { id -> engine.loadFromSlot(id) },
                onUpdateSettings = { engine.updateSettings(it) },
                onExitToTitle = { engine.returnToMainMenu() }
            )
        }

        if (hud.activeCutscene != null) {
            CutsceneOverlay(
                cutscene = hud.activeCutscene,
                onAdvance = { engine.advanceCutscene() },
                onSkip = { engine.skipCutscene() }
            )
        }
    }
}

@Composable
private fun HudIconButton(
    icon: ImageVector,
    description: String,
    tag: String,
    onClick: () -> Unit
) {
    RetroPixelBox(
        modifier = Modifier.size(48.dp).testTag(tag),
        contentPadding = PaddingValues(0.dp)
    ) {
        IconButton(onClick = onClick, modifier = Modifier.fillMaxSize()) {
            Icon(icon, contentDescription = description, tint = Color.White)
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
    onClick: () -> Unit
) {
    RetroPixelBox(
        modifier = Modifier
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
            .size(124.dp)
            .pointerInput(Unit) {
                val maxR = size.width / 2f - 22f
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
            drawCircle(Color(0xB80A1436), radius = outerR, center = center)
            drawCircle(RetroPixelRim.copy(alpha = 0.8f), radius = outerR, center = center, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.5f))
            drawCircle(RetroPixelGold, radius = 21f, center = center + knobOffset)
        }
    }
}
