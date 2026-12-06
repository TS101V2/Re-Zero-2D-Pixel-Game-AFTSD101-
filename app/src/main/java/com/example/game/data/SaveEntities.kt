package com.example.game.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.game.engine.GameBalance
import com.example.game.model.EquipmentCatalog
import com.example.game.model.GameSettings
import com.example.game.model.InventoryItem
import com.example.game.model.ItemCategory
import com.example.game.model.MapId
import com.example.game.model.NpcId
import com.example.game.model.PersistentMemory
import com.example.game.model.PlayableCharacterId
import com.example.game.model.QuestState
import com.example.game.model.QuestStatus
import com.example.game.model.RelationshipState
import com.example.game.model.WeatherType
import com.example.game.model.WorldSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "rezero_settings")

@Entity(tableName = "save_slots")
data class SaveSlotEntity(
    @PrimaryKey val slotId: Int,
    val slotLabel: String,
    val mapName: String,
    val loopNumber: Int,
    val totalDeaths: Int,
    val playTimeSeconds: Long,
    val savedAtMillis: Long,
    val payloadJson: String
)

/**
 * Rotating backup snapshot or pre-death Return-by-Death autosave (Phase 6).
 * Preserved across non-destructive Room migration v1 -> v2.
 */
@Entity(tableName = "save_backups")
data class SaveBackupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sourceSlotId: Int,
    val isRbdAutosave: Boolean,
    val label: String,
    val mapName: String,
    val loopNumber: Int,
    val deathCause: String,
    val savedAtMillis: Long,
    val payloadJson: String
)

@Dao
interface SaveSlotDao {
    @Query("SELECT * FROM save_slots ORDER BY slotId ASC")
    fun observeAllSlots(): Flow<List<SaveSlotEntity>>

    @Query("SELECT * FROM save_slots WHERE slotId = :slotId LIMIT 1")
    suspend fun getSlot(slotId: Int): SaveSlotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSlot(slot: SaveSlotEntity)

    @Query("DELETE FROM save_slots WHERE slotId = :slotId")
    suspend fun deleteSlot(slotId: Int)
}

@Dao
interface SaveBackupDao {
    @Query("SELECT * FROM save_backups ORDER BY savedAtMillis DESC")
    fun observeAllBackups(): Flow<List<SaveBackupEntity>>

    @Query("SELECT * FROM save_backups WHERE id = :id LIMIT 1")
    suspend fun getBackup(id: Long): SaveBackupEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBackup(backup: SaveBackupEntity): Long

    @Query("DELETE FROM save_backups WHERE id = :id")
    suspend fun deleteBackup(id: Long)

    @Query(
        """
        DELETE FROM save_backups
        WHERE isRbdAutosave = 0 AND sourceSlotId = :slotId
          AND id NOT IN (
            SELECT id FROM save_backups
            WHERE isRbdAutosave = 0 AND sourceSlotId = :slotId
            ORDER BY savedAtMillis DESC
            LIMIT :keepCount
          )
        """
    )
    suspend fun pruneSlotBackups(slotId: Int, keepCount: Int)

    @Query(
        """
        DELETE FROM save_backups
        WHERE isRbdAutosave = 1
          AND id NOT IN (
            SELECT id FROM save_backups
            WHERE isRbdAutosave = 1
            ORDER BY savedAtMillis DESC
            LIMIT :keepCount
          )
        """
    )
    suspend fun pruneRbdAutosaves(keepCount: Int)
}

@Database(
    entities = [SaveSlotEntity::class, SaveBackupEntity::class],
    version = 2,
    exportSchema = false
)
abstract class ReZeroDatabase : RoomDatabase() {
    abstract fun saveSlotDao(): SaveSlotDao
    abstract fun saveBackupDao(): SaveBackupDao

    companion object {
        @Volatile
        private var INSTANCE: ReZeroDatabase? = null

        /** Non-destructive v1 -> v2 migration adding rotating backup & RbD snapshot table. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `save_backups` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `sourceSlotId` INTEGER NOT NULL,
                        `isRbdAutosave` INTEGER NOT NULL,
                        `label` TEXT NOT NULL,
                        `mapName` TEXT NOT NULL,
                        `loopNumber` INTEGER NOT NULL,
                        `deathCause` TEXT NOT NULL,
                        `savedAtMillis` INTEGER NOT NULL,
                        `payloadJson` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): ReZeroDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ReZeroDatabase::class.java,
                    "rezero_returning_world.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

data class FullSavePayload(
    val world: WorldSnapshot,
    val memory: PersistentMemory,
    val playerX: Float,
    val playerY: Float,
    val hp: Int,
    val mp: Int,
    val activeCharacter: PlayableCharacterId,
    val playTimeSeconds: Long
)

data class ImportValidationResult(
    val payload: FullSavePayload?,
    val error: String? = null,
    val warnings: List<String> = emptyList()
)

class SaveRepository(private val context: Context) {
    private val db = ReZeroDatabase.getInstance(context)
    private val dao = db.saveSlotDao()
    private val backupDao = db.saveBackupDao()

    val saveSlots: Flow<List<SaveSlotEntity>> = dao.observeAllSlots()
    val saveBackups: Flow<List<SaveBackupEntity>> = backupDao.observeAllBackups()

    private object Keys {
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val SFX_ENABLED = booleanPreferencesKey("sfx_enabled")
        val AMBIENT_ENABLED = booleanPreferencesKey("ambient_enabled")
        val MUSIC_VOL = floatPreferencesKey("music_volume")
        val SFX_VOL = floatPreferencesKey("sfx_volume")
        val AMBIENT_VOL = floatPreferencesKey("ambient_volume")
        val AUTO_ASSIST = booleanPreferencesKey("auto_target_assist")
        val MINI_HINTS = booleanPreferencesKey("show_mini_hints")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val LEFT_HANDED = booleanPreferencesKey("left_handed_mode")
    }

    val settingsFlow: Flow<GameSettings> = context.settingsDataStore.data.map { prefs ->
        GameSettings(
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
            sfxEnabled = prefs[Keys.SFX_ENABLED] ?: true,
            ambientEnabled = prefs[Keys.AMBIENT_ENABLED] ?: true,
            musicVolume = prefs[Keys.MUSIC_VOL] ?: 0.65f,
            sfxVolume = prefs[Keys.SFX_VOL] ?: 0.8f,
            ambientVolume = prefs[Keys.AMBIENT_VOL] ?: 0.45f,
            autoTargetAssist = prefs[Keys.AUTO_ASSIST] ?: true,
            showMiniHints = prefs[Keys.MINI_HINTS] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            leftHandedMode = prefs[Keys.LEFT_HANDED] ?: false
        )
    }

    suspend fun updateSettings(settings: GameSettings) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.MUSIC_ENABLED] = settings.musicEnabled
            prefs[Keys.SFX_ENABLED] = settings.sfxEnabled
            prefs[Keys.AMBIENT_ENABLED] = settings.ambientEnabled
            prefs[Keys.MUSIC_VOL] = settings.musicVolume
            prefs[Keys.SFX_VOL] = settings.sfxVolume
            prefs[Keys.AMBIENT_VOL] = settings.ambientVolume
            prefs[Keys.AUTO_ASSIST] = settings.autoTargetAssist
            prefs[Keys.MINI_HINTS] = settings.showMiniHints
            prefs[Keys.HAPTICS] = settings.hapticsEnabled
            prefs[Keys.LEFT_HANDED] = settings.leftHandedMode
        }
    }

    suspend fun saveToSlot(slotId: Int, label: String, payload: FullSavePayload, rotateBackup: Boolean = true) {
        val now = System.currentTimeMillis()
        val json = encodePayload(payload)
        // Before overwriting an existing manual slot, rotate its prior copy into save_backups (keep newest 5)
        if (rotateBackup && slotId in 1..3) {
            val previous = dao.getSlot(slotId)
            if (previous != null) {
                backupDao.insertBackup(
                    SaveBackupEntity(
                        sourceSlotId = slotId,
                        isRbdAutosave = false,
                        label = "Backup: ${previous.slotLabel} (L${previous.loopNumber})",
                        mapName = previous.mapName,
                        loopNumber = previous.loopNumber,
                        deathCause = "",
                        savedAtMillis = previous.savedAtMillis,
                        payloadJson = previous.payloadJson
                    )
                )
                backupDao.pruneSlotBackups(slotId, GameBalance.MAX_BACKUPS_PER_SLOT)
            }
        }
        dao.upsertSlot(
            SaveSlotEntity(
                slotId = slotId,
                slotLabel = label,
                mapName = payload.world.currentMapId.displayName,
                loopNumber = payload.memory.loopCount,
                totalDeaths = payload.memory.totalDeaths,
                playTimeSeconds = payload.playTimeSeconds,
                savedAtMillis = now,
                payloadJson = json
            )
        )
    }

    suspend fun createRbdAutosave(label: String, deathCause: String, payload: FullSavePayload) {
        val json = encodePayload(payload)
        backupDao.insertBackup(
            SaveBackupEntity(
                sourceSlotId = 0,
                isRbdAutosave = true,
                label = label,
                mapName = payload.world.currentMapId.displayName,
                loopNumber = payload.memory.loopCount,
                deathCause = deathCause,
                savedAtMillis = System.currentTimeMillis(),
                payloadJson = json
            )
        )
        backupDao.pruneRbdAutosaves(GameBalance.MAX_RBD_AUTOSAVES)
    }

    suspend fun loadFromSlot(slotId: Int): FullSavePayload? {
        val entity = dao.getSlot(slotId) ?: return null
        return runCatching { decodePayload(entity.payloadJson) }.getOrNull()
    }

    suspend fun loadBackup(backupId: Long): FullSavePayload? {
        val entity = backupDao.getBackup(backupId) ?: return null
        return runCatching { decodePayload(entity.payloadJson) }.getOrNull()
    }

    suspend fun deleteBackup(backupId: Long) = backupDao.deleteBackup(backupId)

    suspend fun getMostRecentSlot(): SaveSlotEntity? {
        val candidates = listOfNotNull(dao.getSlot(0), dao.getSlot(1), dao.getSlot(2), dao.getSlot(3))
        return candidates.maxByOrNull { it.savedAtMillis }
    }

    suspend fun deleteSlot(slotId: Int) = dao.deleteSlot(slotId)

    fun exportPayloadJson(payload: FullSavePayload, appVersion: String = "2.0"): String =
        encodePayload(payload, appVersion = appVersion)

    companion object {
        fun encodePayload(p: FullSavePayload, appVersion: String = "2.0"): String {
            val root = JSONObject()
            root.put("schemaVersion", GameBalance.SAVE_SCHEMA_VERSION)
            root.put("exportedAt", System.currentTimeMillis())
            root.put("appVersion", appVersion)
            root.put("playerX", p.playerX.toDouble())
            root.put("playerY", p.playerY.toDouble())
            root.put("hp", p.hp)
            root.put("mp", p.mp)
            root.put("activeCharacter", p.activeCharacter.name)
            root.put("playTimeSeconds", p.playTimeSeconds)

            val mem = JSONObject().apply {
                put("loopCount", p.memory.loopCount)
                put("totalDeaths", p.memory.totalDeaths)
                put("knownNames", JSONArray(p.memory.knownNames.toList()))
                put("discoveredLore", JSONArray(p.memory.discoveredLore))
                put("bossPatternsLearned", JSONArray(p.memory.bossPatternsLearned.toList()))
                put("permanentFlags", JSONArray(p.memory.permanentFlags.toList()))
                put("unlockedCharacters", JSONArray(p.memory.unlockedCharacters.map { it.name }))
                put("pastLoopDeathCauses", JSONArray(p.memory.pastLoopDeathCauses))
                put("unlockedMechanics", JSONArray(p.memory.unlockedMechanics.toList()))
                put("bestiaryUnlocked", JSONArray(p.memory.bestiaryUnlocked.toList()))
                put("unlockedSkills", JSONArray(p.memory.unlockedSkills.toList()))
                put("pendingSkillPoints", p.memory.pendingSkillPoints)
                put("deathSpClaimedArchetypes", JSONArray(p.memory.deathSpClaimedArchetypes.toList()))
                put("elsaKukriDropped", p.memory.elsaKukriDropped)

                val spObj = JSONObject()
                p.memory.skillPoints.forEach { (k, v) -> spObj.put(k, v) }
                put("skillPoints", spObj)

                val spellObj = JSONObject()
                p.memory.boundSpells.forEach { (k, v) -> spellObj.put(k, v) }
                put("boundSpells", spellObj)

                val killsObj = JSONObject()
                p.memory.totalKillsByChar.forEach { (k, v) -> killsObj.put(k, v) }
                put("totalKillsByChar", killsObj)
            }
            root.put("memory", mem)

            val w = p.world
            val worldObj = JSONObject().apply {
                put("currentMapId", w.currentMapId.name)
                put("checkpointMapId", w.checkpointMapId.name)
                put("checkpointX", w.checkpointX.toDouble())
                put("checkpointY", w.checkpointY.toDouble())
                put("gameHour", w.gameHour.toDouble())
                put("weather", w.weather.name)
                put("copperCoins", w.copperCoins)
                put("worldFlags", JSONArray(w.worldFlags.toList()))
                put("openedChestIds", JSONArray(w.openedChestIds.toList()))
                put("defeatedEnemyIds", JSONArray(w.defeatedEnemyIds.toList()))

                val eqObj = JSONObject()
                w.equipped.forEach { (k, v) -> eqObj.put(k, v) }
                put("equipped", eqObj)

                val invArr = JSONArray()
                w.inventory.forEach { item ->
                    invArr.put(JSONObject().apply {
                        put("id", item.id)
                        put("name", item.name)
                        put("description", item.description)
                        put("category", item.category.name)
                        put("quantity", item.quantity)
                        put("isPersistentMemory", item.isPersistentMemory)
                        put("healHp", item.healHp)
                        put("healMp", item.healMp)
                        put("priceCopper", item.priceCopper)
                    })
                }
                put("inventory", invArr)

                val qArr = JSONArray()
                w.quests.forEach { q ->
                    qArr.put(JSONObject().apply {
                        put("id", q.id)
                        put("title", q.title)
                        put("isMain", q.isMain)
                        put("description", q.description)
                        put("objectiveText", q.objectiveText)
                        put("loopHint", q.loopHint)
                        put("status", q.status.name)
                        put("progress", q.progress)
                        put("maxProgress", q.maxProgress)
                    })
                }
                put("quests", qArr)

                val relArr = JSONArray()
                w.relationships.values.forEach { r ->
                    relArr.put(JSONObject().apply {
                        put("npcId", r.npcId.name)
                        put("affinity", r.affinity)
                        put("metInCurrentLoop", r.metInCurrentLoop)
                        put("rememberedFromPastLoop", r.rememberedFromPastLoop)
                        put("note", r.note)
                    })
                }
                put("relationships", relArr)
            }
            root.put("world", worldObj)
            return root.toString()
        }

        /** Backward-compatible v1 & v2 JSON save decoder with safe defaults for newly added fields. */
        fun decodePayload(raw: String): FullSavePayload {
            val root = JSONObject(raw)
            val memObj = root.getJSONObject("memory")
            fun JSONArray?.toStringList(): List<String> =
                if (this == null) emptyList() else List(length()) { idx -> optString(idx) }.filter { it.isNotEmpty() }

            fun JSONObject?.toIntMap(): Map<String, Int> {
                if (this == null) return emptyMap()
                val out = mutableMapOf<String, Int>()
                val it = keys()
                while (it.hasNext()) {
                    val k = it.next()
                    out[k] = optInt(k, 0)
                }
                return out
            }

            fun JSONObject?.toStringMap(): Map<String, String> {
                if (this == null) return emptyMap()
                val out = mutableMapOf<String, String>()
                val it = keys()
                while (it.hasNext()) {
                    val k = it.next()
                    val v = optString(k, "")
                    if (v.isNotEmpty()) out[k] = v
                }
                return out
            }

            val memory = PersistentMemory(
                loopCount = memObj.optInt("loopCount", 1).coerceAtLeast(1),
                totalDeaths = memObj.optInt("totalDeaths", 0).coerceAtLeast(0),
                knownNames = memObj.optJSONArray("knownNames").toStringList().toSet(),
                discoveredLore = memObj.optJSONArray("discoveredLore").toStringList(),
                bossPatternsLearned = memObj.optJSONArray("bossPatternsLearned").toStringList().toSet(),
                permanentFlags = memObj.optJSONArray("permanentFlags").toStringList().toSet(),
                unlockedCharacters = memObj.optJSONArray("unlockedCharacters").toStringList()
                    .mapNotNull { runCatching { PlayableCharacterId.valueOf(it) }.getOrNull() }
                    .toSet().ifEmpty { setOf(PlayableCharacterId.SUBARU) },
                pastLoopDeathCauses = memObj.optJSONArray("pastLoopDeathCauses").toStringList(),
                unlockedMechanics = memObj.optJSONArray("unlockedMechanics").toStringList().toSet(),
                bestiaryUnlocked = memObj.optJSONArray("bestiaryUnlocked").toStringList().toSet(),
                skillPoints = memObj.optJSONObject("skillPoints").toIntMap(),
                unlockedSkills = memObj.optJSONArray("unlockedSkills").toStringList().toSet(),
                boundSpells = memObj.optJSONObject("boundSpells").toStringMap(),
                totalKillsByChar = memObj.optJSONObject("totalKillsByChar").toIntMap(),
                pendingSkillPoints = memObj.optInt("pendingSkillPoints", 0),
                deathSpClaimedArchetypes = memObj.optJSONArray("deathSpClaimedArchetypes").toStringList().toSet(),
                elsaKukriDropped = memObj.optBoolean("elsaKukriDropped", false)
            )

            val wObj = root.getJSONObject("world")
            val invArr = wObj.optJSONArray("inventory") ?: JSONArray()
            val inv = List(invArr.length()) { i ->
                val o = invArr.getJSONObject(i)
                val cat = runCatching { ItemCategory.valueOf(o.optString("category", "CONSUMABLE")) }
                    .getOrDefault(ItemCategory.CONSUMABLE)
                InventoryItem(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    description = o.optString("description", ""),
                    category = cat,
                    quantity = o.optInt("quantity", 1).coerceAtLeast(1),
                    isPersistentMemory = o.optBoolean("isPersistentMemory", false),
                    healHp = o.optInt("healHp", 0),
                    healMp = o.optInt("healMp", 0),
                    priceCopper = o.optInt("priceCopper", 0)
                )
            }

            val qArr = wObj.optJSONArray("quests") ?: JSONArray()
            val quests = List(qArr.length()) { i ->
                val o = qArr.getJSONObject(i)
                QuestState(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    isMain = o.optBoolean("isMain", false),
                    description = o.optString("description", ""),
                    objectiveText = o.optString("objectiveText", ""),
                    loopHint = o.optString("loopHint", ""),
                    status = runCatching { QuestStatus.valueOf(o.optString("status", "ACTIVE")) }
                        .getOrDefault(QuestStatus.ACTIVE),
                    progress = o.optInt("progress", 0),
                    maxProgress = o.optInt("maxProgress", 1).coerceAtLeast(1)
                )
            }

            val relArr = wObj.optJSONArray("relationships") ?: JSONArray()
            val relMap = mutableMapOf<NpcId, RelationshipState>()
            for (i in 0 until relArr.length()) {
                val o = relArr.getJSONObject(i)
                val npcId = runCatching { NpcId.valueOf(o.getString("npcId")) }.getOrNull() ?: continue
                relMap[npcId] = RelationshipState(
                    npcId = npcId,
                    affinity = o.optInt("affinity", 10).coerceIn(0, 100),
                    metInCurrentLoop = o.optBoolean("metInCurrentLoop", false),
                    rememberedFromPastLoop = o.optBoolean("rememberedFromPastLoop", false),
                    note = o.optString("note", "")
                )
            }

            val world = WorldSnapshot(
                currentMapId = runCatching { MapId.valueOf(wObj.getString("currentMapId")) }.getOrDefault(MapId.ROYAL_PLAZA),
                checkpointMapId = runCatching { MapId.valueOf(wObj.optString("checkpointMapId", "ROYAL_PLAZA")) }.getOrDefault(MapId.ROYAL_PLAZA),
                checkpointX = wObj.optDouble("checkpointX", 512.0).toFloat(),
                checkpointY = wObj.optDouble("checkpointY", 448.0).toFloat(),
                gameHour = wObj.optDouble("gameHour", 9.5).toFloat().coerceIn(0f, 24f),
                weather = runCatching { WeatherType.valueOf(wObj.optString("weather", "CLEAR")) }.getOrDefault(WeatherType.CLEAR),
                copperCoins = wObj.optInt("copperCoins", 0).coerceAtLeast(0),
                worldFlags = wObj.optJSONArray("worldFlags").toStringList().toSet(),
                inventory = inv,
                quests = quests,
                relationships = relMap,
                openedChestIds = wObj.optJSONArray("openedChestIds").toStringList().toSet(),
                defeatedEnemyIds = wObj.optJSONArray("defeatedEnemyIds").toStringList().toSet(),
                equipped = wObj.optJSONObject("equipped").toStringMap()
            )

            return FullSavePayload(
                world = world,
                memory = memory,
                playerX = root.optDouble("playerX", 512.0).toFloat(),
                playerY = root.optDouble("playerY", 448.0).toFloat(),
                hp = root.optInt("hp", 100).coerceAtLeast(1),
                mp = root.optInt("mp", 40).coerceAtLeast(0),
                activeCharacter = runCatching { PlayableCharacterId.valueOf(root.optString("activeCharacter", "SUBARU")) }
                    .getOrDefault(PlayableCharacterId.SUBARU),
                playTimeSeconds = root.optLong("playTimeSeconds", 0L).coerceAtLeast(0L)
            )
        }

        /** Strict import validator checking JSON format, schema version, and known item/skill IDs. */
        fun validateAndImportJson(raw: String): ImportValidationResult {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return ImportValidationResult(null, "Paste a JSON save string first.")
            val root = runCatching { JSONObject(trimmed) }.getOrElse {
                return ImportValidationResult(null, "Invalid JSON format: ${it.message}")
            }
            val schemaVer = root.optInt("schemaVersion", 1)
            if (schemaVer < 1 || schemaVer > GameBalance.SAVE_SCHEMA_VERSION) {
                return ImportValidationResult(
                    null,
                    "Unsupported save schemaVersion=$schemaVer (supported: 1..${GameBalance.SAVE_SCHEMA_VERSION})."
                )
            }
            if (!root.has("world") || !root.has("memory")) {
                return ImportValidationResult(null, "Missing required 'world' or 'memory' sections.")
            }

            val decoded = runCatching { decodePayload(trimmed) }.getOrElse {
                return ImportValidationResult(null, "Save payload corrupted: ${it.message}")
            }

            val warnings = mutableListOf<String>()
            val validItems = decoded.world.inventory.filter { item ->
                val ok = item.id in NarrativeDatabase.allItems || item.id in EquipmentCatalog.all
                if (!ok) warnings.add("Skipped unknown item '${item.id}'")
                ok
            }
            val validSkills = decoded.memory.unlockedSkills.filter { sid ->
                val ok = sid in SkillTreeCatalog.byId
                if (!ok) warnings.add("Skipped unknown skill '$sid'")
                ok
            }.toSet()
            val validEquipped = decoded.world.equipped.filterValues { eid ->
                val ok = eid in EquipmentCatalog.all
                if (!ok) warnings.add("Unequipped unknown gear '$eid'")
                ok
            }

            val sanitized = decoded.copy(
                world = decoded.world.copy(inventory = validItems, equipped = validEquipped),
                memory = decoded.memory.copy(unlockedSkills = validSkills)
            )
            return ImportValidationResult(payload = sanitized, warnings = warnings)
        }
    }
}
