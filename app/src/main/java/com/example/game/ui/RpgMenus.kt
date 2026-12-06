package com.example.game.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.data.ImportValidationResult
import com.example.game.data.NarrativeDatabase
import com.example.game.data.SaveBackupEntity
import com.example.game.data.SaveSlotEntity
import com.example.game.graphics.PixelArtSprites
import com.example.game.model.EquipSlot
import com.example.game.model.GameSettings
import com.example.game.model.HudUiState
import com.example.game.model.InventoryItem
import com.example.game.model.ItemCategory
import com.example.game.model.MapId
import com.example.game.model.NpcId
import com.example.game.model.PlayableCharacterId
import com.example.game.model.QuestStatus
import com.example.ui.theme.CrimsonBlood
import com.example.ui.theme.EmiliaIce
import com.example.ui.theme.EmeraldCrest
import com.example.ui.theme.SatellaViolet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RpgMenuModal(
    hud: HudUiState,
    saveSlots: List<SaveSlotEntity>,
    saveBackups: List<SaveBackupEntity>,
    settings: GameSettings,
    computeSellPrice: (String, InventoryItem) -> Int,
    isItemEquipped: (String) -> Boolean,
    onSelectTab: (String?) -> Unit,
    onUseItem: (String) -> Unit,
    onEquipItem: (String) -> Unit,
    onUnequipSlot: (EquipSlot) -> Unit,
    onUnlockSkill: (String) -> Unit,
    onBindSpell: (PlayableCharacterId, String) -> Unit,
    onBuyItem: (InventoryItem) -> Unit,
    onSellItem: (String) -> Unit,
    onAttemptHaggle: (String) -> Unit,
    onSwitchCharacter: (PlayableCharacterId) -> Unit,
    onFastTravel: (MapId, Float, Float) -> Unit,
    onSaveSlot: (Int, String) -> Unit,
    onLoadSlot: (Int) -> Unit,
    onRestoreBackup: (Long) -> Unit,
    onDeleteBackup: (Long) -> Unit,
    onExportJson: () -> String,
    onImportJson: (String) -> ImportValidationResult,
    onUpdateSettings: (GameSettings) -> Unit,
    onExitToTitle: () -> Unit
) {
    val activeTab = hud.openMenuTab ?: return
    val activeSp = hud.persistentMemory.skillPoints[hud.activeCharacter.name] ?: 0

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xA6030714))
            .safeDrawingPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        RetroPixelBox(
            modifier = Modifier
                .widthIn(max = 980.dp)
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.93f),
            contentPadding = PaddingValues(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Left Retro Command Rail
                if (activeTab != "SHOP") {
                    RetroPixelBox(
                        modifier = Modifier
                            .width(164.dp)
                            .fillMaxHeight(),
                        borderColor = RetroPixelGold,
                        contentPadding = PaddingValues(6.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "COMMAND",
                                style = MaterialTheme.typography.titleSmall,
                                color = RetroPixelGold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp)
                            )
                            MenuRailTab("INVENTORY", "ITEM", Icons.Default.Backpack, activeTab, onSelectTab)
                            MenuRailTab("EQUIP", "EQUIP", Icons.Default.Shield, activeTab, onSelectTab)
                            MenuRailTab("SKILLS", if (activeSp > 0) "SKILL($activeSp)" else "SKILLS", Icons.Default.AutoAwesome, activeTab, onSelectTab)
                            MenuRailTab("QUESTS", "QUEST", Icons.Default.Book, activeTab, onSelectTab)
                            MenuRailTab("BESTIARY", "FOES", Icons.Default.MenuBook, activeTab, onSelectTab)
                            MenuRailTab("RELATIONS", "PARTY", Icons.Default.Group, activeTab, onSelectTab)
                            MenuRailTab("MAP", "MAP", Icons.Default.Map, activeTab, onSelectTab)
                            MenuRailTab("SAVES", "SAVE", Icons.Default.Save, activeTab, onSelectTab)
                            MenuRailTab("PAUSE", "CONFIG", Icons.Default.Settings, activeTab, onSelectTab)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "ARC ${hud.currentArc} • LOOP ${hud.loopCount}\n${hud.copperCoins} COPPER",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmiliaIce,
                                modifier = Modifier.padding(4.dp)
                            )
                        }
                    }
                }

                // Right Retro Detail Pane
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when (activeTab) {
                                "INVENTORY" -> "SATCHEL INVENTORY"
                                "EQUIP" -> "WEAPONS & EQUIPMENT"
                                "SKILLS" -> "SKILL TREE & SPELLS"
                                "QUESTS" -> "QUEST LOG & LOOPS"
                                "BESTIARY" -> "RETURN BY DEATH BESTIARY"
                                "RELATIONS" -> "PARTY & BONDS"
                                "MAP" -> "KINGDOM OF LUGUNICA"
                                "SHOP" -> NarrativeDatabase.shopDisplayName(hud.activeShopId ?: "kadomon_stand")
                                "SAVES" -> "SAVES & BACKUPS"
                                else -> "SYSTEM CONFIG"
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            color = RetroPixelGold
                        )
                        RetroPixelBox(
                            modifier = Modifier.size(48.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            IconButton(
                                onClick = { onSelectTab(null) },
                                modifier = Modifier.fillMaxSize().testTag("close_menu_button")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close menu", tint = Color.White)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        when (activeTab) {
                            "INVENTORY" -> InventoryTab(hud, onUseItem)
                            "EQUIP" -> EquipTab(hud, onEquipItem, onUnequipSlot)
                            "SKILLS" -> SkillsTab(hud, onUnlockSkill, onBindSpell)
                            "QUESTS" -> QuestsAndLoopsTab(hud)
                            "BESTIARY" -> BestiaryTab(hud)
                            "RELATIONS" -> PartyAndRelationsTab(hud, onSwitchCharacter)
                            "MAP" -> WorldMapTab(hud, onFastTravel, onClose = { onSelectTab(null) })
                            "SHOP" -> EnhancedShopTab(hud, computeSellPrice, isItemEquipped, onBuyItem, onSellItem, onAttemptHaggle)
                            "SAVES" -> EnhancedSavesTab(saveSlots, saveBackups, onSaveSlot, onLoadSlot, onRestoreBackup, onDeleteBackup, onExportJson, onImportJson)
                            "PAUSE" -> PauseSettingsTab(settings, onUpdateSettings, onSelectTab, onExitToTitle)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuRailTab(
    tabKey: String,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    activeTab: String,
    onSelect: (String?) -> Unit
) {
    val selected = activeTab == tabKey
    RetroPixelMenuRow(
        selected = selected,
        onClick = { onSelect(tabKey) },
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("menu_tab_$tabKey")
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(
                text = if (selected) "▶" else " ",
                style = MaterialTheme.typography.labelLarge,
                color = RetroPixelGold
            )
            Icon(
                icon,
                contentDescription = label,
                modifier = Modifier.size(16.dp),
                tint = if (selected) RetroPixelGold else Color.White
            )
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) RetroPixelGold else Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun InventoryTab(hud: HudUiState, onUseItem: (String) -> Unit) {
    var selectedItemId by remember(hud.inventory) {
        mutableStateOf(hud.inventory.firstOrNull()?.id)
    }
    val selectedItem = hud.inventory.firstOrNull { it.id == selectedItemId } ?: hud.inventory.firstOrNull()
    val gridSlots: List<InventoryItem?> = List(12) { idx -> hud.inventory.getOrNull(idx) }

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // Minimalist Retro 4-Column Inventory Grid
        Column(modifier = Modifier.weight(1.1f).fillMaxHeight()) {
            Text(
                text = "COINS: ${hud.copperCoins} C  |  SLOTS: ${hud.inventory.size}/12",
                style = MaterialTheme.typography.labelMedium,
                color = EmiliaIce
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(gridSlots) { item ->
                    val isSelected = item != null && item.id == selectedItem?.id
                    RetroPixelMenuRow(
                        selected = isSelected,
                        onClick = { if (item != null) selectedItemId = item.id },
                        modifier = Modifier.height(74.dp)
                    ) {
                        if (item != null) {
                            Box(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                                val bmp = remember(item.id) { PixelArtSprites.getItemIcon(item.id) }
                                Canvas(modifier = Modifier.size(38.dp).align(Alignment.Center)) {
                                    drawImage(
                                        image = bmp,
                                        dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                                        filterQuality = FilterQuality.None
                                    )
                                }
                                Text(
                                    text = "x${item.quantity}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (item.isPersistentMemory) EmiliaIce else Color.White,
                                    modifier = Modifier.align(Alignment.BottomEnd)
                                )
                            }
                        } else {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("·", style = MaterialTheme.typography.labelLarge, color = Color(0xFF42548A))
                            }
                        }
                    }
                }
            }
        }

        // Right Retro Inspector Panel
        RetroPixelBox(
            modifier = Modifier.weight(0.9f).fillMaxHeight(),
            borderColor = RetroPixelGold,
            contentPadding = PaddingValues(14.dp)
        ) {
            if (selectedItem != null) {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            RetroPixelBox(
                                modifier = Modifier.size(56.dp),
                                contentPadding = PaddingValues(6.dp)
                            ) {
                                val bmp = remember(selectedItem.id) { PixelArtSprites.getItemIcon(selectedItem.id) }
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawImage(
                                        image = bmp,
                                        dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                                        filterQuality = FilterQuality.None
                                    )
                                }
                            }
                            Column {
                                Text(selectedItem.name.uppercase(), style = MaterialTheme.typography.titleSmall, color = RetroPixelGold)
                                Text(
                                    text = if (selectedItem.isPersistentMemory) "PERSISTENT MEMORY" else selectedItem.category.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmiliaIce
                                )
                            }
                        }
                        Text(
                            text = selectedItem.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White
                        )
                    }

                    if (selectedItem.category == ItemCategory.CONSUMABLE) {
                        val onCd = hud.potionCooldownSec > 0.04f
                        val cdSec = kotlin.math.ceil(hud.potionCooldownSec).toInt().coerceAtLeast(1)
                        RetroPixelButton(
                            text = if (onCd) "⏳ COOLDOWN (${cdSec}s)" else "▶ USE ITEM",
                            onClick = { onUseItem(selectedItem.id) },
                            accent = !onCd,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else if (selectedItem.category == ItemCategory.WEAPON ||
                        selectedItem.category == ItemCategory.ARMOR ||
                        selectedItem.category == ItemCategory.ACCESSORY
                    ) {
                        RetroPixelButton(
                            text = "▶ EQUIP GEAR",
                            onClick = { onUseItem(selectedItem.id) },
                            accent = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("EMPTY SATCHEL", style = MaterialTheme.typography.labelLarge, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun QuestsAndLoopsTab(hud: HudUiState) {
    val completedStep = if (hud.loopCount > 1 || hud.currentArc > 1) {
        NarrativeDatabase.arc1StoryBeats.size
    } else {
        NarrativeDatabase.currentLoop1StoryStep(hud.worldFlags)
    }
    val activeBeatStep = (completedStep + 1).coerceAtMost(NarrativeDatabase.arc1StoryBeats.size)

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // Left: 13-Step Chapter 1 Story Mode Checklist
        RetroPixelBox(
            modifier = Modifier
                .weight(1.25f)
                .fillMaxHeight()
                .testTag("story_mode_checklist"),
            borderColor = RetroPixelGold,
            contentPadding = PaddingValues(10.dp)
        ) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "STORY MODE • CH.1",
                            style = MaterialTheme.typography.titleSmall,
                            color = RetroPixelGold
                        )
                        Text(
                            "$completedStep / ${NarrativeDatabase.arc1StoryBeats.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (completedStep >= NarrativeDatabase.arc1StoryBeats.size) EmeraldCrest else EmiliaIce
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "CURRENT: ${hud.activeQuestObjective}",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmiliaIce
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
                items(NarrativeDatabase.arc1StoryBeats) { beat ->
                    val isDone = beat.step <= completedStep
                    val isActive = !isDone && beat.step == activeBeatStep && hud.loopCount == 1 && hud.currentArc == 1
                    val borderCol = when {
                        isDone -> EmeraldCrest
                        isActive -> RetroPixelGold
                        else -> Color(0xFF33436E)
                    }
                    val bgCol = when {
                        isActive -> Color(0x552B3B78)
                        isDone -> Color(0x33103228)
                        else -> Color(0x220A1228)
                    }
                    val badge = when {
                        isDone -> "✓"
                        isActive -> "▶"
                        else -> "•"
                    }
                    val titleCol = when {
                        isDone -> EmeraldCrest
                        isActive -> RetroPixelGold
                        else -> Color(0xFF8B99BE)
                    }
                    val subtitleCol = when {
                        isActive -> Color.White
                        isDone -> Color(0xFFB5E3D2)
                        else -> Color(0xFF6B789B)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(bgCol, RoundedCornerShape(3.dp))
                            .border(1.dp, borderCol, RoundedCornerShape(3.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelMedium,
                            color = titleCol
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${beat.step}. ${beat.title.uppercase()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = titleCol
                                )
                                Text(
                                    text = beat.mapHint.displayName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = subtitleCol
                                )
                            }
                            if (isActive || isDone) {
                                Text(
                                    text = beat.shortObjective,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subtitleCol
                                )
                            }
                        }
                    }
                }
            }
        }

        // Right: Active Quests & Return by Death Loop Log
        Column(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LazyColumn(
                modifier = Modifier.weight(1.1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(hud.quests) { q ->
                    RetroPixelBox(
                        borderColor = if (q.status == QuestStatus.COMPLETED) EmeraldCrest else RetroPixelGold,
                        contentPadding = PaddingValues(10.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(q.title.uppercase(), style = MaterialTheme.typography.labelLarge, color = RetroPixelGold)
                                Text(
                                    if (q.status == QuestStatus.COMPLETED) "CLEAR" else "ACTIVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (q.status == QuestStatus.COMPLETED) EmeraldCrest else EmiliaIce
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(q.description, style = MaterialTheme.typography.bodySmall, color = Color.White)
                            Spacer(modifier = Modifier.height(3.dp))
                            Text("▶ ${q.objectiveText}", style = MaterialTheme.typography.labelSmall, color = EmiliaIce)
                        }
                    }
                }
            }

            RetroPixelBox(
                modifier = Modifier
                    .weight(0.9f)
                    .fillMaxWidth(),
                borderColor = SatellaViolet,
                contentPadding = PaddingValues(10.dp)
            ) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        Text("RETURN BY DEATH LOG", style = MaterialTheme.typography.titleSmall, color = SatellaViolet)
                        Text("LOOP #${hud.loopCount} • DEATHS: ${hud.totalDeaths}", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                    if (hud.persistentMemory.bossPatternsLearned.isNotEmpty()) {
                        item {
                            Text("INTEL: Elsa's coat blocks 1 magic hit.", style = MaterialTheme.typography.bodySmall, color = EmiliaIce)
                        }
                    }
                    items(hud.persistentMemory.pastLoopDeathCauses) { cause ->
                        Text("• $cause", style = MaterialTheme.typography.bodySmall, color = CrimsonBlood)
                    }
                }
            }
        }
    }
}

@Composable
private fun PartyAndRelationsTab(
    hud: HudUiState,
    onSwitchCharacter: (PlayableCharacterId) -> Unit
) {
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Text("PLAYABLE PARTY (${hud.unlockedCharacters.size}/5)", style = MaterialTheme.typography.labelLarge, color = RetroPixelGold)
            }
            items(PlayableCharacterId.entries) { char ->
                val unlocked = char in hud.unlockedCharacters
                val isActive = hud.activeCharacter == char
                RetroPixelBox(
                    borderColor = if (isActive) RetroPixelGold else RetroPixelRim,
                    contentPadding = PaddingValues(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            val res = when (char) {
                                PlayableCharacterId.SUBARU -> R.drawable.img_portrait_subaru
                                PlayableCharacterId.EMILIA -> R.drawable.img_portrait_emilia
                                PlayableCharacterId.REM -> R.drawable.img_portrait_rem
                                PlayableCharacterId.RAM -> R.drawable.img_portrait_ram
                                PlayableCharacterId.BEATRICE -> R.drawable.img_portrait_beatrice
                            }
                            val charDisplayName = char.effectiveDisplayName(hud.emiliaNameKnown)
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .border(1.5.dp, RetroPixelGold, RoundedCornerShape(2.dp))
                                    .padding(1.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = res),
                                    contentDescription = charDisplayName,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop,
                                    alignment = Alignment.TopCenter
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(charDisplayName.uppercase(), style = MaterialTheme.typography.labelLarge, color = Color.White)
                                Text(char.specialName, style = MaterialTheme.typography.bodySmall, color = EmiliaIce)
                            }
                        }
                        if (unlocked) {
                            RetroPixelButton(
                                text = if (isActive) "ACTIVE" else "LEAD",
                                onClick = { onSwitchCharacter(char) },
                                enabled = !isActive,
                                accent = isActive
                            )
                        } else {
                            Text("LOCKED", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                        }
                    }
                }
            }
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Text("CHARACTER AFFINITY", style = MaterialTheme.typography.labelLarge, color = RetroPixelGold)
            }
            val bondedNpcs = setOf(
                NpcId.EMILIA, NpcId.FELT, NpcId.ROM, NpcId.REINHARD,
                NpcId.REM, NpcId.RAM, NpcId.BEATRICE, NpcId.KADOMON, NpcId.PLUM
            )
            items(hud.relationships.filter { it.npcId in bondedNpcs }) { rel ->
                RetroPixelBox(contentPadding = PaddingValues(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val portraitRes = when (rel.npcId) {
                            NpcId.EMILIA -> R.drawable.img_portrait_emilia
                            NpcId.FELT -> R.drawable.img_portrait_felt
                            NpcId.ROM -> R.drawable.img_portrait_rom
                            NpcId.REINHARD -> R.drawable.img_portrait_reinhard
                            NpcId.REM -> R.drawable.img_portrait_rem
                            NpcId.RAM -> R.drawable.img_portrait_ram
                            NpcId.BEATRICE -> R.drawable.img_portrait_beatrice
                            NpcId.KADOMON -> R.drawable.img_portrait_kadomon
                            NpcId.PLUM -> R.drawable.img_portrait_plum
                            else -> R.drawable.img_portrait_subaru
                        }
                        val relDisplayName = rel.npcId.effectiveDisplayName(hud.emiliaNameKnown)
                        Box(modifier = Modifier.size(40.dp).border(1.dp, RetroPixelRim).padding(1.dp)) {
                            Image(
                                painter = painterResource(id = portraitRes),
                                contentDescription = relDisplayName,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.TopCenter
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(relDisplayName.uppercase(), style = MaterialTheme.typography.labelMedium, color = Color.White)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Default.Favorite, contentDescription = null, tint = CrimsonBlood, modifier = Modifier.size(12.dp))
                                    Text("${rel.affinity}%", style = MaterialTheme.typography.labelSmall, color = RetroPixelGold)
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            RetroPixelBar(progress = rel.affinity / 100f, fillColor = CrimsonBlood, height = 5.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorldMapTab(
    hud: HudUiState,
    onFastTravel: (MapId, Float, Float) -> Unit,
    onClose: () -> Unit
) {
    val regions = listOf(
        Triple(MapId.CAPITAL_INN, 320f, 432f),
        Triple(MapId.ROYAL_PLAZA, 1536f, 1184f),
        Triple(MapId.BACK_ALLEY, 816f, 288f),
        Triple(MapId.SLUMS_DISTRICT, 480f, 72f),
        Triple(MapId.LOOT_CELLAR, 320f, 428f),
        Triple(MapId.FOREST_PATH, 64f, 192f),
        Triple(MapId.ROSWALL_COURTYARD, 72f, 320f)
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "LOCATION: ${hud.mapDisplayName.uppercase()} (${hud.timePhase.label.uppercase()})",
            style = MaterialTheme.typography.labelLarge,
            color = EmiliaIce
        )
        Spacer(modifier = Modifier.height(8.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(regions) { (mapId, tx, ty) ->
                val isHere = hud.mapId == mapId
                val unlocked = mapId != MapId.ROSWALL_COURTYARD || "epilogue_completed" in hud.persistentMemory.permanentFlags || hud.mapId == MapId.FOREST_PATH || hud.mapId == MapId.ROSWALL_COURTYARD
                RetroPixelBox(
                    borderColor = if (isHere) RetroPixelGold else RetroPixelRim,
                    contentPadding = PaddingValues(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(mapId.displayName.uppercase(), style = MaterialTheme.typography.labelLarge, color = if (isHere) RetroPixelGold else Color.White)
                            Text(mapId.subtitle, style = MaterialTheme.typography.bodySmall, color = EmiliaIce)
                        }
                        if (isHere) {
                            Text("HERE", style = MaterialTheme.typography.labelSmall, color = EmeraldCrest)
                        } else if (unlocked) {
                            RetroPixelButton(
                                text = "WARP",
                                onClick = {
                                    onFastTravel(mapId, tx, ty)
                                    onClose()
                                },
                                accent = true
                            )
                        } else {
                            Text("LOCKED", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopTab(hud: HudUiState, onBuyItem: (InventoryItem) -> Unit) {
    val items = NarrativeDatabase.getShopItems(hud.activeShopId ?: "kadomon_stand")
    Column(modifier = Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.Store, contentDescription = null, tint = RetroPixelGold)
            Text("PURSE: ${hud.copperCoins} COPPER COINS", style = MaterialTheme.typography.titleSmall, color = RetroPixelGold)
        }
        Spacer(modifier = Modifier.height(10.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(items) { item ->
                RetroPixelBox(contentPadding = PaddingValues(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val bmp = remember(item.id) { PixelArtSprites.getItemIcon(item.id) }
                        Canvas(modifier = Modifier.size(34.dp).padding(end = 6.dp)) {
                            drawImage(bmp, dstSize = IntSize(size.width.toInt(), size.height.toInt()), filterQuality = FilterQuality.None)
                        }
                        Column(modifier = Modifier.weight(1f).padding(horizontal = 6.dp)) {
                            Text(item.name.uppercase(), style = MaterialTheme.typography.labelLarge, color = Color.White)
                            Text(item.description, style = MaterialTheme.typography.bodySmall, color = EmiliaIce)
                        }
                        RetroPixelButton(text = "${item.priceCopper}C", onClick = { onBuyItem(item) }, accent = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun SavesTab(
    saveSlots: List<SaveSlotEntity>,
    onSaveSlot: (Int, String) -> Unit,
    onLoadSlot: (Int) -> Unit
) {
    val slotMap = saveSlots.associateBy { it.slotId }
    val fmt = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(listOf(0, 1, 2, 3)) { slotId ->
            val entity = slotMap[slotId]
            val title = if (slotId == 0) "AUTO-SAVE SLOT" else "MEMORY SLOT $slotId"
            RetroPixelBox(contentPadding = PaddingValues(12.dp)) {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, color = RetroPixelGold)
                    if (entity != null) {
                        Text(
                            "Loop #${entity.loopNumber} • ${entity.mapName} • ${fmt.format(Date(entity.savedAtMillis))}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White
                        )
                    } else {
                        Text("Empty Slot", style = MaterialTheme.typography.bodySmall, color = EmiliaIce)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (slotId != 0) {
                            RetroPixelButton(text = "SAVE", onClick = { onSaveSlot(slotId, title) }, accent = true)
                        }
                        if (entity != null) {
                            RetroPixelButton(text = "LOAD", onClick = { onLoadSlot(slotId) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PauseSettingsTab(
    settings: GameSettings,
    onUpdateSettings: (GameSettings) -> Unit,
    onSelectTab: (String?) -> Unit,
    onExitToTitle: () -> Unit
) {
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        RetroPixelBox(modifier = Modifier.weight(1.3f), contentPadding = PaddingValues(14.dp)) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("MUSIC", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    Switch(checked = settings.musicEnabled, onCheckedChange = { onUpdateSettings(settings.copy(musicEnabled = it)) })
                }
                Slider(value = settings.musicVolume, onValueChange = { onUpdateSettings(settings.copy(musicVolume = it)) })

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("SFX", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    Switch(checked = settings.sfxEnabled, onCheckedChange = { onUpdateSettings(settings.copy(sfxEnabled = it)) })
                }
                Slider(value = settings.sfxVolume, onValueChange = { onUpdateSettings(settings.copy(sfxVolume = it)) })

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("AMBIENT", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    Switch(checked = settings.ambientEnabled, onCheckedChange = { onUpdateSettings(settings.copy(ambientEnabled = it)) })
                }
                Slider(value = settings.ambientVolume, onValueChange = { onUpdateSettings(settings.copy(ambientVolume = it)) })

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("AUTO-TARGET", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    Switch(checked = settings.autoTargetAssist, onCheckedChange = { onUpdateSettings(settings.copy(autoTargetAssist = it)) })
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("HAPTICS", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    Switch(checked = settings.hapticsEnabled, onCheckedChange = { onUpdateSettings(settings.copy(hapticsEnabled = it)) })
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("LEFT-HANDED RING", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    Switch(checked = settings.leftHandedMode, onCheckedChange = { onUpdateSettings(settings.copy(leftHandedMode = it)) })
                }
            }
        }

        Column(modifier = Modifier.weight(0.7f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            RetroPixelButton(text = "▶ RESUME", onClick = { onSelectTab(null) }, accent = true, modifier = Modifier.fillMaxWidth())
            RetroPixelButton(text = "TITLE SCREEN", onClick = onExitToTitle, modifier = Modifier.fillMaxWidth())
        }
    }
}
