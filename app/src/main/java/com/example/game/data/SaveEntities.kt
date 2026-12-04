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

@Database(entities = [SaveSlotEntity::class], version = 1, exportSchema = false)
abstract class ReZeroDatabase : RoomDatabase() {
    abstract fun saveSlotDao(): SaveSlotDao

    companion object {
        @Volatile
        private var INSTANCE: ReZeroDatabase? = null

        fun getInstance(context: Context): ReZeroDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ReZeroDatabase::class.java,
                    "rezero_returning_world.db"
                ).build()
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

class SaveRepository(private val context: Context) {
    private val dao = ReZeroDatabase.getInstance(context).saveSlotDao()

    val saveSlots: Flow<List<SaveSlotEntity>> = dao.observeAllSlots()

    private object Keys {
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val SFX_ENABLED = booleanPreferencesKey("sfx_enabled")
        val MUSIC_VOL = floatPreferencesKey("music_volume")
        val SFX_VOL = floatPreferencesKey("sfx_volume")
        val AUTO_ASSIST = booleanPreferencesKey("auto_target_assist")
        val MINI_HINTS = booleanPreferencesKey("show_mini_hints")
    }

    val settingsFlow: Flow<GameSettings> = context.settingsDataStore.data.map { prefs ->
        GameSettings(
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
            sfxEnabled = prefs[Keys.SFX_ENABLED] ?: true,
            musicVolume = prefs[Keys.MUSIC_VOL] ?: 0.65f,
            sfxVolume = prefs[Keys.SFX_VOL] ?: 0.8f,
            autoTargetAssist = prefs[Keys.AUTO_ASSIST] ?: true,
            showMiniHints = prefs[Keys.MINI_HINTS] ?: true
        )
    }

    suspend fun updateSettings(settings: GameSettings) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.MUSIC_ENABLED] = settings.musicEnabled
            prefs[Keys.SFX_ENABLED] = settings.sfxEnabled
            prefs[Keys.MUSIC_VOL] = settings.musicVolume
            prefs[Keys.SFX_VOL] = settings.sfxVolume
            prefs[Keys.AUTO_ASSIST] = settings.autoTargetAssist
            prefs[Keys.MINI_HINTS] = settings.showMiniHints
        }
    }

    suspend fun saveToSlot(slotId: Int, label: String, payload: FullSavePayload) {
        val json = encodePayload(payload)
        dao.upsertSlot(
            SaveSlotEntity(
                slotId = slotId,
                slotLabel = label,
                mapName = payload.world.currentMapId.displayName,
                loopNumber = payload.memory.loopCount,
                totalDeaths = payload.memory.totalDeaths,
                playTimeSeconds = payload.playTimeSeconds,
                savedAtMillis = System.currentTimeMillis(),
                payloadJson = json
            )
        )
    }

    suspend fun loadFromSlot(slotId: Int): FullSavePayload? {
        val entity = dao.getSlot(slotId) ?: return null
        return runCatching { decodePayload(entity.payloadJson) }.getOrNull()
    }

    suspend fun getMostRecentSlot(): SaveSlotEntity? {
        for (id in listOf(0, 1, 2, 3)) {
            val s = dao.getSlot(id)
            if (s != null) return s
        }
        return null
    }

    suspend fun deleteSlot(slotId: Int) = dao.deleteSlot(slotId)

    private fun encodePayload(p: FullSavePayload): String {
        val root = JSONObject()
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

    private fun decodePayload(raw: String): FullSavePayload {
        val root = JSONObject(raw)
        val memObj = root.getJSONObject("memory")
        fun JSONArray.toStringList(): List<String> =
            List(length()) { idx -> getString(idx) }

        val memory = PersistentMemory(
            loopCount = memObj.getInt("loopCount"),
            totalDeaths = memObj.getInt("totalDeaths"),
            knownNames = memObj.getJSONArray("knownNames").toStringList().toSet(),
            discoveredLore = memObj.getJSONArray("discoveredLore").toStringList(),
            bossPatternsLearned = memObj.getJSONArray("bossPatternsLearned").toStringList().toSet(),
            permanentFlags = memObj.getJSONArray("permanentFlags").toStringList().toSet(),
            unlockedCharacters = memObj.getJSONArray("unlockedCharacters").toStringList()
                .mapNotNull { runCatching { PlayableCharacterId.valueOf(it) }.getOrNull() }
                .toSet().ifEmpty { setOf(PlayableCharacterId.SUBARU) },
            pastLoopDeathCauses = memObj.getJSONArray("pastLoopDeathCauses").toStringList()
        )

        val wObj = root.getJSONObject("world")
        val invArr = wObj.getJSONArray("inventory")
        val inv = List(invArr.length()) { i ->
            val o = invArr.getJSONObject(i)
            InventoryItem(
                id = o.getString("id"),
                name = o.getString("name"),
                description = o.getString("description"),
                category = ItemCategory.valueOf(o.getString("category")),
                quantity = o.getInt("quantity"),
                isPersistentMemory = o.getBoolean("isPersistentMemory"),
                healHp = o.getInt("healHp"),
                healMp = o.getInt("healMp"),
                priceCopper = o.getInt("priceCopper")
            )
        }

        val qArr = wObj.getJSONArray("quests")
        val quests = List(qArr.length()) { i ->
            val o = qArr.getJSONObject(i)
            QuestState(
                id = o.getString("id"),
                title = o.getString("title"),
                isMain = o.getBoolean("isMain"),
                description = o.getString("description"),
                objectiveText = o.getString("objectiveText"),
                loopHint = o.optString("loopHint", ""),
                status = QuestStatus.valueOf(o.getString("status")),
                progress = o.getInt("progress"),
                maxProgress = o.getInt("maxProgress")
            )
        }

        val relArr = wObj.getJSONArray("relationships")
        val relMap = mutableMapOf<NpcId, RelationshipState>()
        for (i in 0 until relArr.length()) {
            val o = relArr.getJSONObject(i)
            val npcId = NpcId.valueOf(o.getString("npcId"))
            relMap[npcId] = RelationshipState(
                npcId = npcId,
                affinity = o.getInt("affinity"),
                metInCurrentLoop = o.getBoolean("metInCurrentLoop"),
                rememberedFromPastLoop = o.getBoolean("rememberedFromPastLoop"),
                note = o.optString("note", "")
            )
        }

        val world = WorldSnapshot(
            currentMapId = MapId.valueOf(wObj.getString("currentMapId")),
            checkpointMapId = MapId.valueOf(wObj.getString("checkpointMapId")),
            checkpointX = wObj.getDouble("checkpointX").toFloat(),
            checkpointY = wObj.getDouble("checkpointY").toFloat(),
            gameHour = wObj.getDouble("gameHour").toFloat(),
            weather = WeatherType.valueOf(wObj.getString("weather")),
            copperCoins = wObj.getInt("copperCoins"),
            worldFlags = wObj.getJSONArray("worldFlags").toStringList().toSet(),
            inventory = inv,
            quests = quests,
            relationships = relMap,
            openedChestIds = wObj.getJSONArray("openedChestIds").toStringList().toSet(),
            defeatedEnemyIds = wObj.getJSONArray("defeatedEnemyIds").toStringList().toSet()
        )

        return FullSavePayload(
            world = world,
            memory = memory,
            playerX = root.getDouble("playerX").toFloat(),
            playerY = root.getDouble("playerY").toFloat(),
            hp = root.getInt("hp"),
            mp = root.getInt("mp"),
            activeCharacter = PlayableCharacterId.valueOf(root.getString("activeCharacter")),
            playTimeSeconds = root.getLong("playTimeSeconds")
        )
    }
}
