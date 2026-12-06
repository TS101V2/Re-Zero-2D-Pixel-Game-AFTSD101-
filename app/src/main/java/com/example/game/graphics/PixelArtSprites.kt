package com.example.game.graphics

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.game.model.AnimState
import com.example.game.model.Direction8
import com.example.game.model.EnemyArchetype
import com.example.game.model.NpcId
import com.example.game.model.PlayableCharacterId
import com.example.game.model.PropType

/**
 * Cached facade serving image-backed HD pixel-art sprites for trees, buildings,
 * fountain, stalls, and characters/enemies (with procedural fallbacks for small props & tiles).
 */
object PixelArtSprites {

    private val spriteCache = mutableMapOf<String, ImageBitmap>()
    private val portraitCache = mutableMapOf<NpcId, ImageBitmap>()
    private val tileCache = mutableMapOf<String, ImageBitmap>()
    private val propCache = mutableMapOf<String, ImageBitmap>()
    private val itemIconCache = mutableMapOf<String, ImageBitmap>()

    fun init(resources: Resources) {
        SpriteImageLoader.init(resources)
    }

    fun getPlayerAnimFrames(charId: PlayableCharacterId): SpriteImageLoader.CharacterAnimFrames? =
        SpriteImageLoader.getCharacterAnimFrames(charId.name)

    fun getNpcAnimFrames(npcId: NpcId): SpriteImageLoader.CharacterAnimFrames? {
        val key = when (npcId) {
            NpcId.TON, NpcId.CHIN, NpcId.KAN -> "THUG"
            else -> npcId.name
        }
        return SpriteImageLoader.getCharacterAnimFrames(key)
    }

    fun getEnemyAnimFrames(archetype: EnemyArchetype): SpriteImageLoader.CharacterAnimFrames? {
        val key = when (archetype) {
            EnemyArchetype.ELSA_BOSS -> "ELSA"
            EnemyArchetype.SLUM_BRUTE -> "SLUM_BRUTE"
            EnemyArchetype.ALLEY_THUG -> "THUG"
            EnemyArchetype.WOLGARM_PUP -> "WOLGARM_PUP"
            EnemyArchetype.WOLGARM_ALPHA -> "WOLGARM_ALPHA"
        }
        return SpriteImageLoader.getCharacterAnimFrames(key)
    }

    fun getCitizenAnimFrames(roleKey: String): SpriteImageLoader.CharacterAnimFrames? =
        SpriteImageLoader.getCharacterAnimFrames(roleKey)

    fun getCarriageSprite(): SpriteImageLoader.LoadedSprite? =
        SpriteImageLoader.getCarriageImage()

    fun getPlayerSpriteImage(charId: PlayableCharacterId): SpriteImageLoader.LoadedSprite? =
        SpriteImageLoader.getCharacterImage(charId.name)

    fun getNpcSpriteImage(npcId: NpcId): SpriteImageLoader.LoadedSprite? {
        val key = when (npcId) {
            NpcId.TON, NpcId.CHIN, NpcId.KAN -> "THUG"
            else -> npcId.name
        }
        return SpriteImageLoader.getCharacterImage(key)
    }

    fun getEnemySpriteImage(archetype: EnemyArchetype): SpriteImageLoader.LoadedSprite? {
        val key = when (archetype) {
            EnemyArchetype.ELSA_BOSS -> "ELSA"
            EnemyArchetype.SLUM_BRUTE -> "SLUM_BRUTE"
            EnemyArchetype.ALLEY_THUG -> "THUG"
            EnemyArchetype.WOLGARM_PUP -> "WOLGARM_PUP"
            EnemyArchetype.WOLGARM_ALPHA -> "WOLGARM_ALPHA"
        }
        return SpriteImageLoader.getCharacterImage(key)
    }

    fun getNpcTintHex(npcId: NpcId): Long = when (npcId) {
        NpcId.TON -> 0xFFFFD6C2L
        NpcId.CHIN -> 0xFFC8E6FFL
        NpcId.KAN -> 0xFFD9C7FFL
        else -> 0xFFFFFFFFL
    }

    private val cityPropCache = mutableMapOf<String, SpriteImageLoader.LoadedSprite>()

    fun getPropSpriteImage(
        type: PropType,
        angle: com.example.game.model.PropAngle = com.example.game.model.PropAngle.ISO_SW,
        variant: Int = 0,
        animFrame: Int = 0
    ): SpriteImageLoader.LoadedSprite? {
        if (HdCityBuildings.isCityAsset(type)) {
            val f = if (HdCityBuildings.isAnimatedCityAsset(type)) animFrame % 4 else 0
            val mirror = angle == com.example.game.model.PropAngle.ISO_SE
            val key = "CITY_${type.name}_${f}_$mirror"
            return cityPropCache.getOrPut(key) {
                val bmp = HdCityBuildings.renderCityProp(type, f)
                SpriteImageLoader.LoadedSprite(
                    bitmap = bmp.asImageBitmap(),
                    widthPx = bmp.width,
                    heightPx = bmp.height,
                    defaultFacesRight = true,
                    mirrorX = mirror
                )
            }
        }
        return SpriteImageLoader.getPropImage(type, angle, variant)
    }

    fun getPlayerFrame(
        charId: PlayableCharacterId,
        facing: Direction8,
        animState: AnimState,
        frameIndex: Int
    ): ImageBitmap {
        val key = "P64_${charId.name}_${facing.name}_${animState.name}_${frameIndex % 4}"
        return spriteCache.getOrPut(key) {
            val spec = HdPixelCharacterSprites.specFor(charId.name)
            HdPixelCharacterSprites.renderCharacter64(spec, facing, animState, frameIndex % 4).asImageBitmap()
        }
    }

    fun getNpcFrame(
        npcId: NpcId,
        facing: Direction8,
        isMoving: Boolean,
        frameIndex: Int
    ): ImageBitmap {
        val pKey = when (npcId) {
            NpcId.TON, NpcId.CHIN, NpcId.KAN -> "THUG"
            else -> npcId.name
        }
        val state = if (isMoving) AnimState.WALK else AnimState.IDLE
        return getRoleFrame(pKey, facing, state, frameIndex)
    }

    fun getRoleFrame(
        roleKey: String,
        facing: Direction8,
        animState: AnimState,
        frameIndex: Int
    ): ImageBitmap {
        val key = "ROLE64_${roleKey}_${facing.name}_${animState.name}_${frameIndex % 4}"
        return spriteCache.getOrPut(key) {
            val spec = HdPixelCharacterSprites.specFor(roleKey)
            HdPixelCharacterSprites.renderCharacter64(spec, facing, animState, frameIndex % 4).asImageBitmap()
        }
    }

    fun getEnemyFrame(
        archetype: EnemyArchetype,
        facing: Direction8,
        isHurt: Boolean,
        isAttacking: Boolean,
        frameIndex: Int,
        isMoving: Boolean = false
    ): ImageBitmap {
        val state = when {
            isHurt -> AnimState.HURT
            isAttacking -> AnimState.ATTACK
            isMoving -> AnimState.WALK
            else -> AnimState.IDLE
        }
        val key = "EN64_${archetype.name}_${facing.name}_${state.name}_${frameIndex % 4}"
        return spriteCache.getOrPut(key) {
            when (archetype) {
                EnemyArchetype.WOLGARM_PUP,
                EnemyArchetype.WOLGARM_ALPHA -> HdPixelCharacterSprites.renderWolgarm64(facing, state, frameIndex % 4)
                EnemyArchetype.ELSA_BOSS -> HdPixelCharacterSprites.renderCharacter64(
                    HdPixelCharacterSprites.specFor("ELSA"), facing, state, frameIndex % 4
                )
                EnemyArchetype.SLUM_BRUTE -> HdPixelCharacterSprites.renderCharacter64(
                    HdPixelCharacterSprites.specFor("THUG").copy(isGiant = true, outfit1 = 0xFF45232E.toInt()),
                    facing, state, frameIndex % 4
                )
                EnemyArchetype.ALLEY_THUG -> HdPixelCharacterSprites.renderCharacter64(
                    HdPixelCharacterSprites.specFor("THUG"), facing, state, frameIndex % 4
                )
            }.asImageBitmap()
        }
    }

    fun getPixelPortrait(npcId: NpcId): ImageBitmap {
        return portraitCache.getOrPut(npcId) {
            val pKey = when (npcId) {
                NpcId.TON, NpcId.CHIN, NpcId.KAN -> "THUG"
                else -> npcId.name
            }
            val spec = HdPixelCharacterSprites.specFor(pKey)
            renderPortraitBitmap(spec, npcId).asImageBitmap()
        }
    }

    fun getTile(tileId: String, animFrame: Int = 0, variant: Int = 0): ImageBitmap {
        val f = if (tileId == "water" || tileId == "flowers") animFrame % 4 else 0
        val v = variant and 3
        val key = "T64_${tileId}_${f}_$v"
        return tileCache.getOrPut(key) {
            HdPixelTiles.renderTile64(tileId, f, v).asImageBitmap()
        }
    }

    fun getPropSprite(type: PropType, opened: Boolean = false, animFrame: Int = 0, variant: Int = 0): ImageBitmap {
        val animated = type == PropType.FOUNTAIN_PLAZA || type == PropType.CAMPFIRE ||
            type == PropType.TORCH || type == PropType.LANTERN || type == PropType.SAVE_CRYSTAL ||
            type == PropType.KONBINI_FRIDGE || type == PropType.KONBINI_FREEZER || type == PropType.INSIGNIA_RELIC
        val f = if (animated) animFrame % 4 else 0
        val key = "PROP64_${type.name}_${opened}_${variant}_$f"
        return propCache.getOrPut(key) {
            HdPixelTiles.renderPropBitmap(type, opened, f, variant).asImageBitmap()
        }
    }

    fun getItemIcon(itemId: String): ImageBitmap {
        return itemIconCache.getOrPut(itemId) {
            HdPixelTiles.renderItemIcon32(itemId).asImageBitmap()
        }
    }

    private fun renderPortraitBitmap(spec: HdPixelCharacterSprites.Spec, npcId: NpcId): Bitmap {
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint().apply { isAntiAlias = false }
        p.color = 0xFF0E1B42.toInt()
        c.drawRect(0f, 0f, 64f, 64f, p)
        val sprite = HdPixelCharacterSprites.renderCharacter64(spec, Direction8.S, AnimState.IDLE, 0)
        // Zoom upper bust into portrait frame cleanly
        c.drawBitmap(
            sprite,
            android.graphics.Rect(14, 6, 50, 42),
            android.graphics.Rect(4, 4, 60, 60),
            p
        )
        if (npcId == NpcId.PUCK) {
            p.color = 0x447BE3FF
            c.drawRect(4f, 4f, 60f, 60f, p)
        }
        return bmp
    }
}
