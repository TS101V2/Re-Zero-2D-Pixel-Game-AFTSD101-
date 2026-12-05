package com.example.game.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.game.data.BestiaryRepository
import com.example.game.data.ImportValidationResult
import com.example.game.data.NarrativeDatabase
import com.example.game.data.SaveBackupEntity
import com.example.game.data.SaveSlotEntity
import com.example.game.data.SkillNode
import com.example.game.data.SkillTreeCatalog
import com.example.game.graphics.PixelArtSprites
import com.example.game.model.EnemyArchetype
import com.example.game.model.EquipSlot
import com.example.game.model.EquipmentCatalog
import com.example.game.model.HudUiState
import com.example.game.model.InventoryItem
import com.example.game.model.ItemCategory
import com.example.game.model.PlayableCharacterId
import com.example.ui.theme.CrimsonBlood
import com.example.ui.theme.EmiliaIce
import com.example.ui.theme.EmeraldCrest
import com.example.ui.theme.RoyalSlate
import com.example.ui.theme.SatellaViolet
import com.example.ui.theme.SubaruOrange
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.hypot

// ── PHASE 3: EQUIPMENT TAB WITH LIVE STAT DELTAS ────────────────────────────────────

@Composable
fun EquipTab(
    hud: HudUiState,
    onEquipItem: (String) -> Unit,
    onUnequipSlot: (EquipSlot) -> Unit
) {
    val activeChar = hud.activeCharacter
    val isMage = activeChar.isMageRole()
    val currentStats = remember(activeChar, hud.equipped) {
        EquipmentCatalog.computeStats(activeChar, hud.equipped)
    }
    val ownedGear = remember(hud.inventory) {
        hud.inventory.mapNotNull { inv ->
            EquipmentCatalog.get(inv.id)?.let { def -> def to inv.quantity }
        }
    }
    var selectedGearId by remember(ownedGear) {
        mutableStateOf(ownedGear.firstOrNull()?.first?.id)
    }
    val selectedDef = EquipmentCatalog.get(selectedGearId)
    val previewStats = remember(selectedDef, activeChar, hud.equipped) {
        if (selectedDef == null) null
        else EquipmentCatalog.computeStats(activeChar, hud.equipped + (selectedDef.slot to selectedDef.id))
    }

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // Left: 3 Equipped Slot Cards + Aggregate Stat Sheet
        Column(modifier = Modifier.weight(0.95f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "${activeChar.effectiveDisplayName(hud.emiliaNameKnown).uppercase()} • ${if (isMage) "MAGE (ATK→MP/SPELL)" else "BRAWLER"}",
                style = MaterialTheme.typography.labelLarge,
                color = EmiliaIce
            )
            EquipSlot.entries.forEach { slot ->
                val eqId = hud.equipped[slot]
                val def = EquipmentCatalog.get(eqId)
                RetroPixelBox(
                    borderColor = if (def != null && def.id != "fists_placeholder") RetroPixelGold else RetroPixelRim,
                    contentPadding = PaddingValues(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(slot.label, style = MaterialTheme.typography.labelSmall, color = EmiliaIce)
                            Text(
                                text = def?.name?.uppercase() ?: "EMPTY",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (def != null) Color.White else Color.Gray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (def != null && def.id != "fists_placeholder") {
                            RetroPixelButton(
                                text = "REMOVE",
                                onClick = { onUnequipSlot(slot) },
                                modifier = Modifier.testTag("unequip_${slot.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            RetroPixelBox(
                borderColor = EmiliaIce,
                contentPadding = PaddingValues(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("EQUIPPED BONUSES & DELTA", style = MaterialTheme.typography.labelMedium, color = RetroPixelGold)
                    StatDeltaRow("ATK", currentStats.atkBonus, previewStats?.atkBonus)
                    StatDeltaRow("DEF", currentStats.defBonus, previewStats?.defBonus)
                    StatDeltaRow("CRIT%", currentStats.critChancePct, previewStats?.critChancePct)
                    StatDeltaRow("MP", currentStats.mpBonus, previewStats?.mpBonus)
                    if (isMage) {
                        StatDeltaRow("SPELL", currentStats.spellPowerBonus, previewStats?.spellPowerBonus)
                    }
                    Text(
                        text = "STYLE: ${currentStats.weaponStyle.name}" +
                            (if (currentStats.hasStaminaRegenBonus) " • +10% STAM" else "") +
                            (if (currentStats.hasShopDiscount) " • -5% SHOP" else ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldCrest
                    )
                }
            }
        }

        // Right: Owned Gear List + Equip Action
        Column(modifier = Modifier.weight(1.15f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("OWNED GEAR (${ownedGear.size})", style = MaterialTheme.typography.labelLarge, color = RetroPixelGold)
            if (ownedGear.isEmpty()) {
                RetroPixelBox(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            "No weapons, armor, or accessories in satchel yet.\nCheck Loot Cellar chests, defeat enemies, or browse Kadomon & Rom's Fence!",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmiliaIce
                        )
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ownedGear, key = { it.first.id }) { (def, qty) ->
                        val isEq = hud.equipped[def.slot] == def.id
                        val isSel = selectedGearId == def.id
                        RetroPixelMenuRow(
                            selected = isSel,
                            onClick = { selectedGearId = def.id },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                val bmp = remember(def.id) { PixelArtSprites.getItemIcon(def.id) }
                                Canvas(modifier = Modifier.size(30.dp)) {
                                    drawImage(bmp, dstSize = IntSize(size.width.toInt(), size.height.toInt()), filterQuality = FilterQuality.None)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${def.name.uppercase()}${if (qty > 1) " x$qty" else ""}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isEq) RetroPixelGold else Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${def.slot.label} • ${def.loreText}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = EmiliaIce,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                RetroPixelButton(
                                    text = if (isEq) "EQUIPPED" else "EQUIP",
                                    onClick = { onEquipItem(def.id) },
                                    enabled = !isEq,
                                    accent = !isEq,
                                    modifier = Modifier.testTag("equip_${def.id}")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatDeltaRow(label: String, cur: Int, next: Int?) {
    val delta = if (next != null) next - cur else 0
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("+$cur", style = MaterialTheme.typography.labelSmall, color = EmiliaIce)
            if (delta != 0) {
                Text(
                    text = if (delta > 0) "(+$delta)" else "($delta)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (delta > 0) EmeraldCrest else CrimsonBlood
                )
            }
        }
    }
}

// ── PHASE 4: INTERACTIVE CANVAS SKILL TREE & SPELL LOADOUT ──────────────────────────

@Composable
fun SkillsTab(
    hud: HudUiState,
    onUnlockSkill: (String) -> Unit,
    onBindSpell: (PlayableCharacterId, String) -> Unit
) {
    var viewedChar by remember(hud.activeCharacter) { mutableStateOf(hud.activeCharacter) }
    val nodes = remember(viewedChar) { SkillTreeCatalog.nodesFor(viewedChar) }
    var selectedNodeId by remember(viewedChar) { mutableStateOf(nodes.firstOrNull()?.id) }
    val selectedNode: SkillNode? = nodes.firstOrNull { it.id == selectedNodeId } ?: nodes.firstOrNull()
    val spAvail = hud.persistentMemory.skillPoints[viewedChar.name] ?: 0
    val unlocked = hud.persistentMemory.unlockedSkills
    val branch = SkillTreeCatalog.branchFor(viewedChar)

    val inf = rememberInfiniteTransition(label = "skill_pulse")
    val pulse by inf.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
        label = "pulse"
    )

    val labelPaint = remember {
        android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 20f
            isAntiAlias = true
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            textAlign = android.graphics.Paint.Align.CENTER
            setShadowLayer(3f, 0f, 1f, android.graphics.Color.BLACK)
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Character selector strip + SP counter
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PlayableCharacterId.entries.forEach { cid ->
                    val isKnown = cid in hud.unlockedCharacters
                    val isSel = viewedChar == cid
                    val cSp = hud.persistentMemory.skillPoints[cid.name] ?: 0
                    RetroPixelButton(
                        text = "${cid.effectiveDisplayName(hud.emiliaNameKnown).substringBefore(" ").uppercase()}${if (cSp > 0) " ($cSp)" else ""}",
                        onClick = { viewedChar = cid },
                        accent = isSel,
                        enabled = isKnown || cid == PlayableCharacterId.SUBARU
                    )
                }
            }
            RetroPixelBox(borderColor = RetroPixelGold, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                Text("${branch.title.uppercase()} • $spAvail SP", style = MaterialTheme.typography.labelLarge, color = RetroPixelGold)
            }
        }

        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            // Left: Interactive Canvas Node Graph
            RetroPixelBox(
                modifier = Modifier.weight(1.25f).fillMaxHeight(),
                borderColor = EmiliaIce,
                contentPadding = PaddingValues(6.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    fun nodePos(n: SkillNode, w: Float, h: Float): Offset {
                        val colX = w * (0.14f + (n.tier - 1) * 0.24f)
                        val rowCount = nodes.count { it.tier == n.tier }.coerceAtLeast(1)
                        val rowY = if (rowCount == 1) h * 0.50f else h * (0.20f + n.row * (0.60f / (rowCount - 1).coerceAtLeast(1)))
                        return Offset(colX, rowY)
                    }

                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("skill_tree_canvas")
                            .pointerInput(viewedChar, nodes) {
                                detectTapGestures { tap ->
                                    val w = size.width.toFloat()
                                    val h = size.height.toFloat()
                                    val hit = nodes.minByOrNull { n ->
                                        val p = nodePos(n, w, h)
                                        hypot(tap.x - p.x, tap.y - p.y)
                                    }
                                    if (hit != null) {
                                        val p = nodePos(hit, w, h)
                                        if (hypot(tap.x - p.x, tap.y - p.y) <= 56f) {
                                            selectedNodeId = hit.id
                                        }
                                    }
                                }
                            }
                    ) {
                        val nodeById = nodes.associateBy { it.id }
                        // Prerequisite lines
                        for (n in nodes) {
                            val to = nodePos(n, size.width, size.height)
                            for (reqId in n.requires) {
                                val req = nodeById[reqId] ?: continue
                                val from = nodePos(req, size.width, size.height)
                                val bothUnlocked = req.id in unlocked && n.id in unlocked
                                val reqUnlocked = req.id in unlocked
                                drawLine(
                                    color = when {
                                        bothUnlocked -> RetroPixelGold
                                        reqUnlocked -> EmiliaIce.copy(alpha = 0.7f)
                                        else -> Color(0x55526492)
                                    },
                                    start = from,
                                    end = to,
                                    strokeWidth = if (bothUnlocked) 5f else 3f
                                )
                            }
                        }

                        // Nodes
                        for (n in nodes) {
                            val pos = nodePos(n, size.width, size.height)
                            val isOwned = n.id in unlocked
                            val isArcGated = n.arc > hud.currentArc
                            val isFlagGated = n.requiredStoryFlag != null &&
                                n.requiredStoryFlag !in hud.persistentMemory.permanentFlags &&
                                n.requiredStoryFlag !in hud.worldFlags
                            val isAvail = SkillTreeCatalog.isNodeAvailable(
                                n, unlocked, hud.currentArc, hud.persistentMemory.permanentFlags, hud.worldFlags
                            )
                            val canAfford = isAvail && spAvail >= n.costSp
                            val isSel = selectedNode?.id == n.id
                            val r = if (n.tier == 4) 30f else 24f

                            if (canAfford) {
                                drawCircle(
                                    color = EmeraldCrest.copy(alpha = 0.30f * pulse),
                                    radius = r + 9f,
                                    center = pos
                                )
                            }
                            if (isSel) {
                                drawCircle(
                                    color = Color.White,
                                    radius = r + 5f,
                                    center = pos,
                                    style = Stroke(width = 3f)
                                )
                            }

                            val fill = when {
                                isOwned -> Color(0xFF473712)
                                canAfford -> Color(0xFF144B3C)
                                isArcGated || isFlagGated -> Color(0xFF28182C)
                                else -> Color(0xFF131D3B)
                            }
                            val stroke = when {
                                isOwned -> RetroPixelGold
                                canAfford -> EmeraldCrest
                                isArcGated || isFlagGated -> SatellaViolet
                                isAvail -> EmiliaIce
                                else -> Color(0xFF4B5B87)
                            }
                            drawCircle(fill, radius = r, center = pos)
                            drawCircle(stroke, radius = r, center = pos, style = Stroke(width = 3.5f))

                            val badge = when {
                                isOwned -> "✓"
                                isArcGated -> "ARC 2"
                                isFlagGated -> "HORN"
                                else -> "${n.costSp}SP"
                            }
                            labelPaint.textSize = if (badge.length > 3) 14f else 18f
                            labelPaint.color = if (isOwned) 0xFFFFD43B.toInt() else android.graphics.Color.WHITE
                            drawContext.canvas.nativeCanvas.drawText(badge, pos.x, pos.y + 6f, labelPaint)

                            labelPaint.textSize = 15f
                            labelPaint.color = 0xFFE6EEFF.toInt()
                            drawContext.canvas.nativeCanvas.drawText(
                                n.title.take(15),
                                pos.x,
                                pos.y + r + 17f,
                                labelPaint
                            )
                        }
                    }
                }
            }

            // Right: Selected Node Detail + Spend SP + Spell Loadout Binder
            RetroPixelBox(
                modifier = Modifier.weight(0.85f).fillMaxHeight(),
                borderColor = RetroPixelGold,
                contentPadding = PaddingValues(12.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                    if (selectedNode != null) {
                        val isOwned = selectedNode.id in unlocked
                        val isAvail = SkillTreeCatalog.isNodeAvailable(
                            selectedNode, unlocked, hud.currentArc, hud.persistentMemory.permanentFlags, hud.worldFlags
                        )
                        val canBuy = isAvail && spAvail >= selectedNode.costSp

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(selectedNode.title.uppercase(), style = MaterialTheme.typography.titleSmall, color = RetroPixelGold)
                            Text(
                                text = "TIER ${selectedNode.tier} • COST: ${selectedNode.costSp} SP${if (selectedNode.arc > 1) " • ARC ${selectedNode.arc}" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmiliaIce
                            )
                            Text(selectedNode.effectSummary, style = MaterialTheme.typography.labelLarge, color = EmeraldCrest)
                            Text(selectedNode.loreText, style = MaterialTheme.typography.bodySmall, color = Color.White)
                            if (selectedNode.gateNote.isNotBlank() && !isOwned && !isAvail) {
                                Text("GATE: ${selectedNode.gateNote}", style = MaterialTheme.typography.labelSmall, color = SatellaViolet)
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val btnText = when {
                                isOwned -> "UNLOCKED ✓"
                                selectedNode.arc > hud.currentArc -> "LOCKED (ARC ${selectedNode.arc})"
                                selectedNode.requiredStoryFlag != null && !isAvail -> "STORY LOCKED"
                                !isAvail -> "NEED PREREQUISITE"
                                spAvail < selectedNode.costSp -> "NEED ${selectedNode.costSp} SP"
                                else -> "▶ UNLOCK (${selectedNode.costSp} SP)"
                            }
                            RetroPixelButton(
                                text = btnText,
                                onClick = { onUnlockSkill(selectedNode.id) },
                                enabled = canBuy,
                                accent = canBuy,
                                modifier = Modifier.fillMaxWidth().testTag("unlock_skill_button")
                            )

                            // Spell Loadout binding section
                            val spells = SkillTreeCatalog.unlockedSpellsFor(viewedChar, unlocked)
                            val boundId = hud.persistentMemory.boundSpells[viewedChar.name] ?: spells.firstOrNull()?.id
                            Text("ACTION RING MAGIC SLOT:", style = MaterialTheme.typography.labelSmall, color = EmiliaIce)
                            if (spells.isEmpty()) {
                                Text(
                                    if (viewedChar == PlayableCharacterId.SUBARU)
                                        "Locked in Arc 1 (Unlock 'Spirit Contract' in Arc 2 for Shamak)"
                                    else "No spells bound.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.Gray
                                )
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    spells.forEach { sp ->
                                        val isBound = boundId == sp.id
                                        RetroPixelButton(
                                            text = "${sp.shortLabel} (${sp.mpCost}MP)",
                                            onClick = { onBindSpell(viewedChar, sp.id) },
                                            accent = isBound
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── PHASE 2: BESTIARY DOSSIERS (SURVIVES RETURN BY DEATH) ───────────────────────────

@Composable
fun BestiaryTab(hud: HudUiState) {
    val unlocked = hud.persistentMemory.bestiaryUnlocked
    var selectedArch by remember { mutableStateOf(EnemyArchetype.entries.first()) }
    val isUnlocked = selectedArch.name in unlocked
    val dossier = BestiaryRepository.getDossier(selectedArch)

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        LazyColumn(modifier = Modifier.weight(0.85f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                Text("FOES RECORDED: ${unlocked.size}/${EnemyArchetype.entries.size}", style = MaterialTheme.typography.labelLarge, color = SatellaViolet)
            }
            items(EnemyArchetype.entries) { arch ->
                val known = arch.name in unlocked
                val d = BestiaryRepository.getDossier(arch)
                RetroPixelMenuRow(
                    selected = selectedArch == arch,
                    onClick = { selectedArch = arch },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (known) (d?.title ?: arch.name).uppercase() else "??? (UNKNOWN FOE)",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (known) Color.White else Color.Gray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (known) d?.threatRating.orEmpty() else "LOCKED",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (known) RetroPixelGold else Color.Gray
                        )
                    }
                }
            }
        }

        RetroPixelBox(
            modifier = Modifier.weight(1.25f).fillMaxHeight(),
            borderColor = if (isUnlocked) SatellaViolet else RetroPixelRim,
            contentPadding = PaddingValues(14.dp)
        ) {
            if (isUnlocked && dossier != null) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        Text(dossier.title.uppercase(), style = MaterialTheme.typography.titleSmall, color = RetroPixelGold)
                        Text("THREAT: ${dossier.threatRating}", style = MaterialTheme.typography.labelSmall, color = CrimsonBlood)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(dossier.loreSummary, style = MaterialTheme.typography.bodySmall, color = Color.White)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("QUICK HINT: ${dossier.encounterHint}", style = MaterialTheme.typography.labelMedium, color = EmeraldCrest)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("MOVES & COUNTERS", style = MaterialTheme.typography.labelLarge, color = EmiliaIce)
                    }
                    items(dossier.movesAndCounters) { line ->
                        Text("• $line", style = MaterialTheme.typography.bodySmall, color = Color.White)
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "Dossier sealed.\nDefeat this enemy — or fall to it via Return by Death — to retain its attack telegraphs and +2 SP!",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmiliaIce
                    )
                }
            }
        }
    }
}

// ── PHASE 5: UPGRADED TRADING, SELLING & HAGGLING SHOP TAB ──────────────────────────

@Composable
fun EnhancedShopTab(
    hud: HudUiState,
    computeSellPrice: (String, InventoryItem) -> Int,
    isItemEquipped: (String) -> Boolean,
    onBuyItem: (InventoryItem) -> Unit,
    onSellItem: (String) -> Unit,
    onAttemptHaggle: (String) -> Unit
) {
    val shopId = hud.activeShopId ?: "kadomon_stand"
    var mode by remember(shopId) { mutableStateOf("BUY") }
    var pendingSellItem by remember { mutableStateOf<InventoryItem?>(null) }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                RetroPixelButton(
                    text = "BUY",
                    onClick = { mode = "BUY" },
                    accent = mode == "BUY",
                    modifier = Modifier.testTag("shop_mode_buy")
                )
                RetroPixelButton(
                    text = "SELL",
                    onClick = { mode = "SELL" },
                    accent = mode == "SELL",
                    modifier = Modifier.testTag("shop_mode_sell")
                )
                RetroPixelButton(
                    text = if (hud.shopHaggleAvailable) "HAGGLE" else "HAGGLE (LOCK)",
                    onClick = { onAttemptHaggle(shopId) },
                    enabled = hud.shopHaggleAvailable,
                    accent = hud.shopHaggleAvailable,
                    modifier = Modifier.testTag("shop_haggle_button")
                )
            }
            Text(
                text = "PURSE: ${hud.copperCoins}C  •  RATE: ${hud.shopRateLabel}",
                style = MaterialTheme.typography.labelLarge,
                color = RetroPixelGold
            )
        }

        if (hud.shopHaggleNote != null) {
            Text(hud.shopHaggleNote, style = MaterialTheme.typography.labelSmall, color = EmeraldCrest)
        }
        if (hud.shopApothecaryDrained) {
            Text(
                "⚠ Loop 1 Rumor: A fast blonde thief swiped the top shelf of Healing Salves earlier!",
                style = MaterialTheme.typography.labelSmall,
                color = SubaruOrange
            )
        }
        if (shopId == "kadomon_stand" && mode == "SELL") {
            Text(
                "Kadomon: \"Got any Wolgarm Fangs from the forest? Keep it quiet and I'll pay 180%!\"",
                style = MaterialTheme.typography.labelSmall,
                color = EmiliaIce
            )
        } else if (shopId == "rom_fence" && mode == "SELL") {
            Text(
                "Old Man Rom: \"Fence bonus active — +5% extra copper on all non-quest goods.\"",
                style = MaterialTheme.typography.labelSmall,
                color = EmiliaIce
            )
        }

        if (mode == "BUY") {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(hud.shopStock, key = { it.item.id }) { entry ->
                    RetroPixelBox(
                        borderColor = if (entry.isGoodDeal) EmeraldCrest else RetroPixelRim,
                        contentPadding = PaddingValues(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val bmp = remember(entry.item.id) { PixelArtSprites.getItemIcon(entry.item.id) }
                            Canvas(modifier = Modifier.size(34.dp)) {
                                drawImage(bmp, dstSize = IntSize(size.width.toInt(), size.height.toInt()), filterQuality = FilterQuality.None)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(entry.item.name.uppercase(), style = MaterialTheme.typography.labelLarge, color = Color.White)
                                    if (entry.tag.isNotBlank()) {
                                        Text(
                                            text = "[${entry.tag}]",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (entry.isGoodDeal) EmeraldCrest else RetroPixelGold
                                        )
                                    }
                                }
                                Text(entry.item.description, style = MaterialTheme.typography.bodySmall, color = EmiliaIce)
                            }
                            RetroPixelButton(
                                text = "${entry.effectivePrice}C",
                                onClick = { onBuyItem(entry.item) },
                                enabled = hud.copperCoins >= entry.effectivePrice,
                                accent = hud.copperCoins >= entry.effectivePrice
                            )
                        }
                    }
                }
            }
        } else {
            val sellables = hud.inventory.filter {
                it.category != ItemCategory.QUEST && it.category != ItemCategory.MEMORY_RELIC && it.priceCopper > 0
            }
            if (sellables.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("No sellable items in satchel. (Quest & memory relics are protected.)", style = MaterialTheme.typography.bodySmall, color = EmiliaIce)
                }
            } else {
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(sellables, key = { it.id }) { item ->
                        val payout = computeSellPrice(shopId, item)
                        val blockedByEquip = isItemEquipped(item.id) && item.quantity <= 1
                        val isFangBonus = shopId == "kadomon_stand" && item.id == "mabeast_fang"
                        RetroPixelBox(
                            borderColor = if (isFangBonus) RetroPixelGold else RetroPixelRim,
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = "${item.name.uppercase()} x${item.quantity}" + if (isFangBonus) " [180% PREMIUM!]" else "",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isFangBonus) RetroPixelGold else Color.White
                                    )
                                    Text(
                                        text = if (blockedByEquip) "Equipped — unequip in EQUIP tab first" else "Sell value: +${payout}c each",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (blockedByEquip) CrimsonBlood else EmeraldCrest
                                    )
                                }
                                RetroPixelButton(
                                    text = if (blockedByEquip) "EQUIPPED" else "SELL +${payout}C",
                                    onClick = { pendingSellItem = item },
                                    enabled = !blockedByEquip,
                                    accent = isFangBonus
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingSellItem?.let { item ->
        val payout = computeSellPrice(shopId, item)
        AlertDialog(
            onDismissRequest = { pendingSellItem = null },
            containerColor = RoyalSlate,
            title = { Text("CONFIRM SALE", color = RetroPixelGold, style = MaterialTheme.typography.titleSmall) },
            text = { Text("Sell 1× ${item.name} for +${payout} Copper Coins?", color = Color.White, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = {
                    onSellItem(item.id)
                    pendingSellItem = null
                }) { Text("SELL", color = EmeraldCrest) }
            },
            dismissButton = {
                TextButton(onClick = { pendingSellItem = null }) { Text("CANCEL", color = Color.White) }
            }
        )
    }
}

// ── PHASE 6: SAVES, ROTATING BACKUPS, RBD AUTOSAVES & EXPORT/IMPORT ─────────────────

@Composable
fun EnhancedSavesTab(
    saveSlots: List<SaveSlotEntity>,
    saveBackups: List<SaveBackupEntity>,
    onSaveSlot: (Int, String) -> Unit,
    onLoadSlot: (Int) -> Unit,
    onRestoreBackup: (Long) -> Unit,
    onDeleteBackup: (Long) -> Unit,
    onExportJson: () -> String,
    onImportJson: (String) -> ImportValidationResult
) {
    val context = LocalContext.current
    val slotMap = saveSlots.associateBy { it.slotId }
    val fmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    var showImportDialog by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var importError by remember { mutableStateOf<String?>(null) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var confirmBackupRestore by remember { mutableStateOf<SaveBackupEntity?>(null) }
    var confirmBackupDelete by remember { mutableStateOf<SaveBackupEntity?>(null) }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Export / Import Action Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RetroPixelButton(
                    text = "COPY JSON",
                    onClick = {
                        val json = onExportJson()
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("ReZero Save JSON", json))
                        statusBanner = "Copied schema v2 save JSON (${json.length} chars) to clipboard!"
                    },
                    modifier = Modifier.testTag("export_copy_button")
                )
                RetroPixelButton(
                    text = "SHARE",
                    onClick = {
                        val json = onExportJson()
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Re:Zero Returning World Save Backup")
                            putExtra(Intent.EXTRA_TEXT, json)
                        }
                        runCatching { context.startActivity(Intent.createChooser(intent, "Share Save Backup")) }
                    },
                    modifier = Modifier.testTag("export_share_button")
                )
                RetroPixelButton(
                    text = "IMPORT JSON",
                    onClick = {
                        importError = null
                        showImportDialog = true
                    },
                    accent = true,
                    modifier = Modifier.testTag("import_json_button")
                )
            }
            if (statusBanner != null) {
                Text(statusBanner.orEmpty(), style = MaterialTheme.typography.labelSmall, color = EmeraldCrest, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            // Left: Primary 4 Slots (0 = Auto, 1..3 = Manual)
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Text("PRIMARY SLOTS", style = MaterialTheme.typography.labelLarge, color = RetroPixelGold)
                }
                items(listOf(0, 1, 2, 3)) { slotId ->
                    val entity = slotMap[slotId]
                    val title = if (slotId == 0) "AUTO-SAVE SLOT" else "MEMORY SLOT $slotId"
                    RetroPixelBox(contentPadding = PaddingValues(10.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(title, style = MaterialTheme.typography.labelLarge, color = RetroPixelGold)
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

            // Right: Rotating Slot Backups & Pre-Death RbD Snapshots
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    Text("BACKUPS & RBD SNAPSHOTS (${saveBackups.size})", style = MaterialTheme.typography.labelLarge, color = SatellaViolet)
                }
                if (saveBackups.isEmpty()) {
                    item {
                        RetroPixelBox(contentPadding = PaddingValues(12.dp)) {
                            Text(
                                "Overwriting a manual slot rotates up to 5 backups per slot.\nEvery Return by Death also keeps the last 5 pre-death snapshots here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmiliaIce
                            )
                        }
                    }
                } else {
                    items(saveBackups, key = { it.id }) { bk ->
                        RetroPixelBox(
                            borderColor = if (bk.isRbdAutosave) SatellaViolet else RetroPixelRim,
                            contentPadding = PaddingValues(8.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = bk.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (bk.isRbdAutosave) SatellaViolet else Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "L${bk.loopNumber} • ${bk.mapName} • ${fmt.format(Date(bk.savedAtMillis))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmiliaIce
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    RetroPixelButton(text = "RESTORE", onClick = { confirmBackupRestore = bk }, accent = true)
                                    RetroPixelButton(text = "DEL", onClick = { confirmBackupDelete = bk })
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = RoyalSlate,
            title = { Text("IMPORT SAVE JSON", color = RetroPixelGold, style = MaterialTheme.typography.titleSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = importText,
                        onValueChange = { importText = it; importError = null },
                        label = { Text("Paste exported JSON", color = EmiliaIce) },
                        maxLines = 6,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = RetroPixelGold,
                            unfocusedBorderColor = RetroPixelRim
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (importError != null) {
                        Text(importError.orEmpty(), color = CrimsonBlood, style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val res = onImportJson(importText)
                    if (res.payload != null) {
                        showImportDialog = false
                        importText = ""
                    } else {
                        importError = res.error ?: "Import failed."
                    }
                }) { Text("IMPORT", color = EmeraldCrest) }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("CANCEL", color = Color.White) }
            }
        )
    }

    confirmBackupRestore?.let { bk ->
        AlertDialog(
            onDismissRequest = { confirmBackupRestore = null },
            containerColor = RoyalSlate,
            title = { Text("RESTORE SNAPSHOT?", color = RetroPixelGold, style = MaterialTheme.typography.titleSmall) },
            text = { Text("Load '${bk.label}'? Unsaved progress in the current loop will be replaced.", color = Color.White) },
            confirmButton = {
                TextButton(onClick = {
                    onRestoreBackup(bk.id)
                    confirmBackupRestore = null
                }) { Text("RESTORE", color = EmeraldCrest) }
            },
            dismissButton = {
                TextButton(onClick = { confirmBackupRestore = null }) { Text("CANCEL", color = Color.White) }
            }
        )
    }

    confirmBackupDelete?.let { bk ->
        AlertDialog(
            onDismissRequest = { confirmBackupDelete = null },
            containerColor = RoyalSlate,
            title = { Text("DELETE BACKUP?", color = CrimsonBlood, style = MaterialTheme.typography.titleSmall) },
            text = { Text("Permanently remove '${bk.label}'?", color = Color.White) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteBackup(bk.id)
                    confirmBackupDelete = null
                }) { Text("DELETE", color = CrimsonBlood) }
            },
            dismissButton = {
                TextButton(onClick = { confirmBackupDelete = null }) { Text("CANCEL", color = Color.White) }
            }
        )
    }
}
