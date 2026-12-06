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
    private val skyCreatureCache = mutableMapOf<String, ImageBitmap>()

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
        if (HdCityBuildings.isCityAsset(type, variant)) {
            val f = if (HdCityBuildings.isAnimatedCityAsset(type)) animFrame % 4 else 0
            val mirror = angle == com.example.game.model.PropAngle.ISO_SE
            val key = "CITY_${type.name}_${variant}_${f}_$mirror"
            return cityPropCache.getOrPut(key) {
                val bmp = HdCityBuildings.renderCityProp(type, f, variant)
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

    fun getSkyCreatureBitmap(isBat: Boolean, flapFrame: Int): ImageBitmap {
        val f = ((flapFrame % 3) + 3) % 3
        val key = "${if (isBat) "BAT" else "DOVE"}_$f"
        return skyCreatureCache.getOrPut(key) {
            buildSkyCreatureBuffer(isBat, f).toBitmap().asImageBitmap()
        }
    }

    fun buildSkyCreatureBuffer(isBat: Boolean, flapFrame: Int): PixelBuffer {
        val f = ((flapFrame % 3) + 3) % 3
        return if (isBat) buildBatBuffer(f) else buildDoveBuffer(f)
    }

    private fun buildDoveBuffer(flapFrame: Int): PixelBuffer {
        val buf = PixelBuffer(20, 16)
        val white = 0xFFF8FAFF.toInt()
        val shade = 0xFFB8C9E2.toInt()
        val tailCol = 0xFFDDE7F6.toInt()
        val beakCol = 0xFFF5A623.toInt()
        val eyeCol = 0xFF151926.toInt()
        val outline = 0xFF1F273B.toInt()

        // Fanned dove tail (left side, flying East +X)
        buf.rect(1, 7, 4, 3, tailCol)
        buf.px(1, 6, white)
        buf.px(1, 10, shade)
        // Plump white body & breast
        buf.ellipseShaded(8.5f, 8.5f, 4.4f, 2.7f, white, white, shade)
        // Rounded head & small crest
        buf.ellipse(13.2f, 6.4f, 2.2f, 2.1f, white)
        buf.px(13, 6, shade)
        // Eye & tiny beak facing East
        buf.px(14, 6, eyeCol)
        buf.px(16, 6, beakCol)
        buf.px(17, 7, beakCol)

        // Wing pose per frame: 0 = upstroke, 1 = level glide, 2 = downstroke
        when (flapFrame) {
            0 -> {
                buf.line(7, 7, 10, 2, white)
                buf.line(8, 7, 11, 3, white)
                buf.line(6, 6, 9, 2, tailCol)
                buf.px(12, 3, shade)
            }
            1 -> {
                buf.rect(6, 5, 6, 2, white)
                buf.rect(5, 6, 5, 2, tailCol)
                buf.px(5, 5, shade)
            }
            else -> {
                buf.line(7, 9, 9, 13, white)
                buf.line(8, 9, 10, 13, shade)
                buf.line(6, 9, 7, 12, tailCol)
            }
        }
        buf.outlineOpaque(outline)
        return buf
    }

    private fun buildBatBuffer(flapFrame: Int): PixelBuffer {
        val buf = PixelBuffer(20, 14)
        val fur = 0xFF191128.toInt()
        val wingDark = 0xFF2B164A.toInt()
        val wingVein = 0xFF6B3DB5.toInt()
        val eyeCol = 0xFFFF4D6D.toInt()
        val outline = 0xFF06030B.toInt()

        // Furry nocturnal body & tiny pointed ears
        buf.ellipse(10.5f, 7.2f, 2.7f, 2.2f, fur)
        buf.ellipse(13.5f, 6.5f, 1.8f, 1.8f, fur)
        buf.px(13, 4, fur)
        buf.px(15, 4, fur)
        buf.px(14, 6, eyeCol)

        // Scalloped bat wings across 3 flap frames
        when (flapFrame) {
            0 -> {
                // Wings swept high
                for (x in 4..11) {
                    val topY = (7 - (x - 3) / 2).coerceIn(1, 7)
                    buf.line(9, 6, x, topY, wingDark)
                }
                buf.line(9, 6, 5, 2, wingVein)
                buf.line(9, 6, 8, 1, wingVein)
            }
            1 -> {
                // Wide glide wings
                buf.rect(3, 5, 7, 3, wingDark)
                buf.px(3, 8, wingDark)
                buf.px(5, 8, wingDark)
                buf.px(7, 8, wingDark)
                buf.line(9, 6, 4, 5, wingVein)
                buf.line(9, 6, 6, 6, wingVein)
            }
            else -> {
                // Wings swept downward
                for (x in 5..11) {
                    val botY = (7 + (11 - x)).coerceIn(7, 12)
                    buf.line(9, 7, x, botY, wingDark)
                }
                buf.line(9, 7, 6, 11, wingVein)
                buf.line(9, 7, 8, 12, wingVein)
            }
        }
        buf.outlineOpaque(outline)
        return buf
    }
}
