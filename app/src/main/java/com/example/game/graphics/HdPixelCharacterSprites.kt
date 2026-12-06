package com.example.game.graphics

import android.graphics.Bitmap
import com.example.game.model.AnimState
import com.example.game.model.Direction8

/**
 * Renders crisp 64x64 pixel-art RPG character sprites with expressive faces, role-distinct clothing,
 * 4-directional walk/sprint cycles, dynamic multi-frame combat attacks & weapons, dodge dashes,
 * hurt recoils, and grounded shadows.
 */
object HdPixelCharacterSprites {

    private const val INK = 0xFF191321.toInt()

    enum class RoleKind {
        SUBARU, EMILIA, REM, RAM, BEATRICE, REINHARD, ELSA,
        FELT, ROM, KADOMON, PLUM, PUCK, GUARD, MERCHANT, INNKEEPER, THUG,
        KONBINI_CASHIER, KONBINI_STAFF
    }

    data class Spec(
        val role: RoleKind,
        val hair: Int,
        val hairHi: Int,
        val hairSh: Int,
        val skin: Int,
        val skinSh: Int,
        val eyeCol: Int,
        val outfit1: Int,
        val outfit1Hi: Int,
        val outfit1Sh: Int,
        val outfit2: Int,
        val accent: Int,
        val boots: Int,
        val longHair: Boolean = false,
        val hasRibbon: Boolean = false,
        val hasCapeOrScarf: Boolean = false,
        val hasApron: Boolean = false,
        val isArmor: Boolean = false,
        val isGiant: Boolean = false,
        val isChild: Boolean = false
    )

    fun specFor(key: String): Spec = when (key) {
        "SUBARU" -> Spec(
            RoleKind.SUBARU,
            hair = 0xFF23222E.toInt(), hairHi = 0xFF3E3D52.toInt(), hairSh = 0xFF14131B.toInt(),
            skin = 0xFFF5CAA9.toInt(), skinSh = 0xFFD4A07B.toInt(), eyeCol = 0xFF292433.toInt(),
            outfit1 = 0xFF232533.toInt(), outfit1Hi = 0xFF3D4054.toInt(), outfit1Sh = 0xFF151621.toInt(),
            outfit2 = 0xFFF2F4F8.toInt(), accent = 0xFFF57C2A.toInt(), boots = 0xFF3B404F.toInt()
        )
        "EMILIA" -> Spec(
            RoleKind.EMILIA,
            hair = 0xFFF0ECF7.toInt(), hairHi = 0xFFFFFFFF.toInt(), hairSh = 0xFFC3B8D9.toInt(),
            skin = 0xFFFAE2D8.toInt(), skinSh = 0xFFDDB8AC.toInt(), eyeCol = 0xFF7B57B8.toInt(),
            outfit1 = 0xFFF7F5FC.toInt(), outfit1Hi = 0xFFFFFFFF.toInt(), outfit1Sh = 0xFFD2CCE0.toInt(),
            outfit2 = 0xFF7B57B8.toInt(), accent = 0xFF53D69A.toInt(), boots = 0xFFE3DEEE.toInt(),
            longHair = true, hasRibbon = true
        )
        "REM" -> Spec(
            RoleKind.REM,
            hair = 0xFF5EB1FF.toInt(), hairHi = 0xFF9CD1FF.toInt(), hairSh = 0xFF3372C2.toInt(),
            skin = 0xFFFCE2D9.toInt(), skinSh = 0xFFDDB8AC.toInt(), eyeCol = 0xFF3D8BFF.toInt(),
            outfit1 = 0xFF222130.toInt(), outfit1Hi = 0xFF3A384F.toInt(), outfit1Sh = 0xFF14131C.toInt(),
            outfit2 = 0xFFF7F7FC.toInt(), accent = 0xFF9C72FF.toInt(), boots = 0xFF1A1924.toInt(),
            hasRibbon = true, hasApron = true
        )
        "RAM" -> Spec(
            RoleKind.RAM,
            hair = 0xFFFF8DB6.toInt(), hairHi = 0xFFFFC2D8.toInt(), hairSh = 0xFFCC5884.toInt(),
            skin = 0xFFFCE2D9.toInt(), skinSh = 0xFFDDB8AC.toInt(), eyeCol = 0xFFFF5E94.toInt(),
            outfit1 = 0xFF222130.toInt(), outfit1Hi = 0xFF3A384F.toInt(), outfit1Sh = 0xFF14131C.toInt(),
            outfit2 = 0xFFF7F7FC.toInt(), accent = 0xFF9C72FF.toInt(), boots = 0xFF1A1924.toInt(),
            hasRibbon = true, hasApron = true
        )
        "BEATRICE" -> Spec(
            RoleKind.BEATRICE,
            hair = 0xFFFFE58F.toInt(), hairHi = 0xFFFFF6C7.toInt(), hairSh = 0xFFD6AA42.toInt(),
            skin = 0xFFFBE3D8.toInt(), skinSh = 0xFFDDB8AC.toInt(), eyeCol = 0xFF5FB0FF.toInt(),
            outfit1 = 0xFFA32648.toInt(), outfit1Hi = 0xFFC93C62.toInt(), outfit1Sh = 0xFF701630.toInt(),
            outfit2 = 0xFFF7C9E4.toInt(), accent = 0xFFFF59A1.toInt(), boots = 0xFF731C35.toInt(),
            longHair = true, hasRibbon = true, isChild = true
        )
        "REINHARD" -> Spec(
            RoleKind.REINHARD,
            hair = 0xFFE84335.toInt(), hairHi = 0xFFFF7A6B.toInt(), hairSh = 0xFFA6221B.toInt(),
            skin = 0xFFF7D1B7.toInt(), skinSh = 0xFFD6A587.toInt(), eyeCol = 0xFF2980E8.toInt(),
            outfit1 = 0xFFF4F6FC.toInt(), outfit1Hi = 0xFFFFFFFF.toInt(), outfit1Sh = 0xFFC8CEE0.toInt(),
            outfit2 = 0xFF9F8CE8.toInt(), accent = 0xFFE9C46A.toInt(), boots = 0xFF3A3E4A.toInt(),
            hasCapeOrScarf = true
        )
        "ELSA" -> Spec(
            RoleKind.ELSA,
            hair = 0xFF231E2E.toInt(), hairHi = 0xFF3E3652.toInt(), hairSh = 0xFF110D17.toInt(),
            skin = 0xFFF6D9DD.toInt(), skinSh = 0xFFD1A9B0.toInt(), eyeCol = 0xFF8C42F5.toInt(),
            outfit1 = 0xFF2B1726.toInt(), outfit1Hi = 0xFF4A2842.toInt(), outfit1Sh = 0xFF170B14.toInt(),
            outfit2 = 0xFF7A213E.toInt(), accent = 0xFFA855F7.toInt(), boots = 0xFF1A1018.toInt(),
            longHair = true, hasCapeOrScarf = true
        )
        "FELT" -> Spec(
            RoleKind.FELT,
            hair = 0xFFF8D663.toInt(), hairHi = 0xFFFFEE9E.toInt(), hairSh = 0xFFC79B2A.toInt(),
            skin = 0xFFF5D0B1.toInt(), skinSh = 0xFFD1A27E.toInt(), eyeCol = 0xFFD93848.toInt(),
            outfit1 = 0xFF8C6239.toInt(), outfit1Hi = 0xFFB58352.toInt(), outfit1Sh = 0xFF5E3F22.toInt(),
            outfit2 = 0xFF2C2C36.toInt(), accent = 0xFF3A7BD5.toInt(), boots = 0xFF735032.toInt(),
            hasCapeOrScarf = true, hasRibbon = true
        )
        "ROM" -> Spec(
            RoleKind.ROM,
            hair = 0xFFDAD4CE.toInt(), hairHi = 0xFFF2EDE8.toInt(), hairSh = 0xFF9C958E.toInt(),
            skin = 0xFFC99372.toInt(), skinSh = 0xFF9E6B4D.toInt(), eyeCol = 0xFF3B3530.toInt(),
            outfit1 = 0xFF47424B.toInt(), outfit1Hi = 0xFF665F6B.toInt(), outfit1Sh = 0xFF2E2A30.toInt(),
            outfit2 = 0xFF7D92A6.toInt(), accent = 0xFFD95B7A.toInt(), boots = 0xFF3B281B.toInt(),
            isGiant = true
        )
        "KADOMON" -> Spec(
            RoleKind.KADOMON,
            hair = 0xFF45A159.toInt(), hairHi = 0xFF72CC84.toInt(), hairSh = 0xFF276935.toInt(),
            skin = 0xFFE8B58D.toInt(), skinSh = 0xFFC28B61.toInt(), eyeCol = 0xFF2B6EA6.toInt(),
            outfit1 = 0xFF2E2A33.toInt(), outfit1Hi = 0xFF4B4454.toInt(), outfit1Sh = 0xFF1B181F.toInt(),
            outfit2 = 0xFFB83E6B.toInt(), accent = 0xFFE9C46A.toInt(), boots = 0xFF3D2E24.toInt(),
            hasRibbon = true, hasApron = true
        )
        "PLUM" -> Spec(
            RoleKind.PLUM,
            hair = 0xFF6FE3B5.toInt(), hairHi = 0xFFA6F7D7.toInt(), hairSh = 0xFF3FA67E.toInt(),
            skin = 0xFFFCE2D6.toInt(), skinSh = 0xFFD9B3A3.toInt(), eyeCol = 0xFF3D8BFF.toInt(),
            outfit1 = 0xFFF29CB8.toInt(), outfit1Hi = 0xFFFFC4D8.toInt(), outfit1Sh = 0xFFC26D89.toInt(),
            outfit2 = 0xFFF7F4F8.toInt(), accent = 0xFFFFD166.toInt(), boots = 0xFF7A384B.toInt(),
            isChild = true, hasApron = true, hasRibbon = true
        )
        "PUCK" -> Spec(
            RoleKind.PUCK,
            hair = 0xFFB8C0CC.toInt(), hairHi = 0xFFE3E8F0.toInt(), hairSh = 0xFF7D8594.toInt(),
            skin = 0xFFEAF0F6.toInt(), skinSh = 0xFFC0C8D4.toInt(), eyeCol = 0xFF2B6EA6.toInt(),
            outfit1 = 0xFFA2AAB8.toInt(), outfit1Hi = 0xFFC8D0DE.toInt(), outfit1Sh = 0xFF757D8C.toInt(),
            outfit2 = 0xFFF4F6F8.toInt(), accent = 0xFF7BE3FF.toInt(), boots = 0xFF7D8594.toInt()
        )
        "GUARD" -> Spec(
            RoleKind.GUARD,
            hair = 0xFF3B4252.toInt(), hairHi = 0xFF5D6780.toInt(), hairSh = 0xFF232833.toInt(),
            skin = 0xFFE8BE9E.toInt(), skinSh = 0xFFC29472.toInt(), eyeCol = 0xFF242936.toInt(),
            outfit1 = 0xFFA3B0C4.toInt(), outfit1Hi = 0xFFD4DFEE.toInt(), outfit1Sh = 0xFF6D7A8F.toInt(),
            outfit2 = 0xFF2B4C7E.toInt(), accent = 0xFFE9C46A.toInt(), boots = 0xFF3B3F47.toInt(),
            isArmor = true
        )
        "MERCHANT" -> Spec(
            RoleKind.MERCHANT,
            hair = 0xFF6B4C35.toInt(), hairHi = 0xFF946D4E.toInt(), hairSh = 0xFF422C1D.toInt(),
            skin = 0xFFEBC3A2.toInt(), skinSh = 0xFFC29572.toInt(), eyeCol = 0xFF2B231D.toInt(),
            outfit1 = 0xFF3A6A75.toInt(), outfit1Hi = 0xFF548F9C.toInt(), outfit1Sh = 0xFF25464F.toInt(),
            outfit2 = 0xFFE8D8B9.toInt(), accent = 0xFFF4A261.toInt(), boots = 0xFF4D3828.toInt(),
            hasApron = true
        )
        "INNKEEPER" -> Spec(
            RoleKind.INNKEEPER,
            hair = 0xFF8D5524.toInt(), hairHi = 0xFFB8763B.toInt(), hairSh = 0xFF5C3312.toInt(),
            skin = 0xFFF2C9AC.toInt(), skinSh = 0xFFC99B7B.toInt(), eyeCol = 0xFF3D2719.toInt(),
            outfit1 = 0xFF873B53.toInt(), outfit1Hi = 0xFFB35472.toInt(), outfit1Sh = 0xFF592334.toInt(),
            outfit2 = 0xFFF6EAD7.toInt(), accent = 0xFFE9C46A.toInt(), boots = 0xFF4B3228.toInt(),
            hasApron = true
        )
        "KONBINI_CASHIER" -> Spec(
            RoleKind.KONBINI_CASHIER,
            hair = 0xFF28222E.toInt(), hairHi = 0xFF4B4257.toInt(), hairSh = 0xFF15111A.toInt(),
            skin = 0xFFF7D5BE.toInt(), skinSh = 0xFFD4A78B.toInt(), eyeCol = 0xFF25324D.toInt(),
            outfit1 = 0xFF1D4ED8.toInt(), outfit1Hi = 0xFF60A5FA.toInt(), outfit1Sh = 0xFF1E3A8A.toInt(),
            outfit2 = 0xFFF8FAFC.toInt(), accent = 0xFF38BDF8.toInt(), boots = 0xFF1E293B.toInt(),
            hasApron = true, hasRibbon = true
        )
        "KONBINI_STAFF" -> Spec(
            RoleKind.KONBINI_STAFF,
            hair = 0xFF6B4226.toInt(), hairHi = 0xFF99623D.toInt(), hairSh = 0xFF402513.toInt(),
            skin = 0xFFF4CEB4.toInt(), skinSh = 0xFFCC9F80.toInt(), eyeCol = 0xFF2C221E.toInt(),
            outfit1 = 0xFF2563EB.toInt(), outfit1Hi = 0xFF93C5FD.toInt(), outfit1Sh = 0xFF1E40AF.toInt(),
            outfit2 = 0xFFF1F5F9.toInt(), accent = 0xFFF59E0B.toInt(), boots = 0xFF1E293B.toInt(),
            hasApron = true, hasRibbon = true
        )
        else -> Spec(
            RoleKind.THUG,
            hair = 0xFF4A3B32.toInt(), hairHi = 0xFF6E594D.toInt(), hairSh = 0xFF2B221D.toInt(),
            skin = 0xFFE2B491.toInt(), skinSh = 0xFFBA8965.toInt(), eyeCol = 0xFF211815.toInt(),
            outfit1 = 0xFF54434D.toInt(), outfit1Hi = 0xFF78626E.toInt(), outfit1Sh = 0xFF362A31.toInt(),
            outfit2 = 0xFF7D695F.toInt(), accent = 0xFFC4554D.toInt(), boots = 0xFF2B2420.toInt()
        )
    }

    fun renderCharacter64(
        spec: Spec,
        facing: Direction8,
        state: AnimState,
        frameIndex: Int
    ): Bitmap {
        val pb = PixelBuffer(64, 64)
        val f = frameIndex % 4

        if (spec.role == RoleKind.PUCK) {
            return renderPuck64(spec, f)
        }

        if (state == AnimState.DEAD) {
            pb.ellipse(32f, 54f, 20f, 7f, 0x770B0814)
            pb.ellipseShaded(26f, 48f, 12f, 6f, spec.outfit1, spec.outfit1Hi, spec.outfit1Sh, INK)
            pb.ellipseShaded(41f, 46f, 8f, 7f, spec.hair, spec.hairHi, spec.hairSh, INK)
            return pb.toBitmap()
        }

        val hurt = state == AnimState.HURT
        fun tint(c: Int): Int = if (hurt) 0xFFFF6E7F.toInt() else c

        val cardDir = when (facing) {
            Direction8.N, Direction8.NE, Direction8.NW -> 0 // North
            Direction8.W -> 1 // West
            Direction8.E -> 2 // East
            else -> 3 // South
        }
        val facingNorth = cardDir == 0
        val facingWest = cardDir == 1
        val facingEast = cardDir == 2
        val dirSignX = if (facingWest) -1 else if (facingEast) 1 else 0
        val dirSignY = if (facingNorth) -1 else if (!facingWest && !facingEast) 1 else 0

        // Multi-frame lunge, crouch, and recoil dynamics
        val attackLungeX = if (state == AnimState.ATTACK) {
            val mag = when (f) { 0 -> -2; 1 -> 5; 2 -> 4; else -> 1 }
            dirSignX * mag
        } else 0
        val attackLungeY = if (state == AnimState.ATTACK) {
            val mag = when (f) { 0 -> -1; 1 -> 3; 2 -> 2; else -> 0 }
            dirSignY * mag
        } else 0

        val dodgeShiftX = if (state == AnimState.DODGE) dirSignX * 4 else 0
        val hurtShiftX = if (hurt) -dirSignX * 3 else 0

        val bobY = when (state) {
            AnimState.WALK -> if (f % 2 == 1) -2 else 0
            AnimState.RUN -> if (f % 2 == 1) -3 else 1
            AnimState.IDLE -> if (f == 2) 1 else 0
            AnimState.TALK -> if (f % 2 == 1) -1 else 0
            AnimState.GESTURE -> if (f == 1 || f == 2) -2 else 0
            AnimState.JUMP -> when (f) { 0 -> 2; 1 -> -6; 2 -> -8; else -> -3 }
            AnimState.FALL -> 4
            AnimState.GET_UP -> when (f) { 0 -> 6; 1 -> 4; 2 -> 2; else -> 0 }
            AnimState.CAST -> if (f == 1 || f == 2) -2 else 0
            AnimState.DODGE -> 4
            AnimState.ATTACK -> when (f) { 0 -> 1; 1 -> -3; 2 -> -2; else -> 0 }
            AnimState.HURT -> -1
            else -> 0
        } + (if (spec.isChild) 5 else 0) + attackLungeY

        val stride = when (state) {
            AnimState.WALK -> when (f) { 1 -> 3; 3 -> -3; else -> 0 }
            AnimState.RUN -> when (f) { 1 -> 5; 3 -> -5; else -> 0 }
            AnimState.ATTACK -> when (f) { 1 -> 4; 2 -> 3; else -> 0 }
            else -> 0
        }

        val cx = 32 + attackLungeX + dodgeShiftX + hurtShiftX
        val sideShift = if (facingWest) -2 else if (facingEast) 2 else 0
        val bulk = if (spec.isGiant) 3 else if (spec.isChild) -2 else 0

        // 0. Dodge Afterimage Speed Streaks & Dust Puff
        if (state == AnimState.DODGE) {
            val trailX = cx - dirSignX * 9
            pb.ellipse(trailX.toFloat(), 36f + bobY, 10f, 14f, 0x557BE3FF)
            pb.line(trailX - 6, 30 + bobY, cx - 2, 30 + bobY, 0xCCFFFFFF.toInt())
            pb.line(trailX - 8, 40 + bobY, cx - 2, 40 + bobY, 0xAA7BE3FF.toInt())
        } else if (state == AnimState.RUN && f % 2 == 1) {
            pb.ellipse((cx - dirSignX * 10).toFloat(), 56f, 5f, 3f, 0x66E6D5B8)
        }

        // 1. Soft Ambient Ground Shadow
        pb.ellipse(cx.toFloat(), 58f, 14f + bulk, 5f, 0x660B0814)

        // 2. Flowing Cape / Scarf Behind Body (billows sharply during attacks/sprints)
        if (spec.hasCapeOrScarf && !facingNorth) {
            val flow = when (state) {
                AnimState.ATTACK, AnimState.RUN, AnimState.DODGE -> 4
                else -> if (f % 2 == 1) 2 else 0
            }
            pb.roundedStone(cx - 11 - bulk, 32 + bobY, 22 + bulk * 2, 20 + flow, tint(spec.accent), tint(spec.accent), tint(spec.outfit1Sh), INK)
        }

        // 3. Legs & Boots with wide combat stance / stride
        val stanceSpread = if (state == AnimState.ATTACK) 2 else 0
        val leftBootY = 49 + (stride.coerceAtLeast(0))
        val rightBootY = 49 + ((-stride).coerceAtLeast(0))
        if (facingWest || facingEast) {
            pb.roundedStone(cx - 5 + stride, 47, 8, 10, tint(spec.boots), tint(spec.boots), tint(spec.outfit1Sh), INK)
            pb.roundedStone(cx - 3 - stride, 48, 8, 10, tint(spec.boots), tint(spec.boots), tint(spec.outfit1Sh), INK)
        } else {
            pb.roundedStone(cx - 10 - stanceSpread, leftBootY, 8, 9, tint(spec.boots), tint(spec.boots), tint(spec.outfit1Sh), INK)
            pb.roundedStone(cx + 2 + stanceSpread, rightBootY, 8, 9, tint(spec.boots), tint(spec.boots), tint(spec.outfit1Sh), INK)
        }

        // 4. Torso & Role-Distinct Outfit
        val torsoW = 24 + bulk * 2
        val torsoX = cx - torsoW / 2
        pb.roundedStone(torsoX, 31 + bobY, torsoW, 20, tint(spec.outfit1), tint(spec.outfit1Hi), tint(spec.outfit1Sh), INK)

        if (!facingNorth) {
            if (spec.hasApron) {
                pb.roundedStone(cx - 7, 34 + bobY, 14, 16, tint(spec.outfit2), 0xFFFFFFFF.toInt(), tint(spec.outfit1Sh), INK)
            } else if (spec.isArmor) {
                pb.roundedStone(cx - 9, 33 + bobY, 18, 13, tint(spec.outfit1Hi), 0xFFFFFFFF.toInt(), tint(spec.outfit1Sh), INK)
                pb.rect(cx - 4, 36 + bobY, 8, 12, tint(spec.outfit2))
                pb.rect(cx - 2, 38 + bobY, 4, 4, tint(spec.accent))
            } else {
                pb.rect(cx - 4, 32 + bobY, 8, 16, tint(spec.outfit2))
                pb.rect(cx - 1, 32 + bobY, 2, 16, tint(spec.accent))
            }
            pb.rect(cx - 7, 30 + bobY, 14, 4, tint(spec.accent))
        }

        // 5. Dynamic Arms & Role Weapons
        val armSwing = when (state) {
            AnimState.ATTACK -> when (f) { 0 -> 5; 1 -> -9; 2 -> -7; else -> -2 }
            AnimState.GESTURE -> when (f) { 0 -> -4; 1 -> -8; 2 -> -6; else -> -2 }
            AnimState.CAST -> -8
            AnimState.JUMP -> -6
            AnimState.DODGE -> -4
            else -> stride
        }
        val offArmX = torsoX - 5
        val mainArmX = torsoX + torsoW - 1
        pb.roundedStone(offArmX, 32 + bobY - armSwing / 2, 6, 13, tint(spec.outfit1), tint(spec.outfit1Hi), tint(spec.outfit1Sh), INK)
        pb.roundedStone(mainArmX, 32 + bobY + armSwing / 2, 6, 13, tint(spec.outfit1), tint(spec.outfit1Hi), tint(spec.outfit1Sh), INK)
        pb.rect(offArmX + 1, 42 + bobY - armSwing / 2, 4, 4, tint(spec.skin))
        pb.rect(mainArmX, 42 + bobY + armSwing / 2, 4, 4, tint(spec.skin))

        drawRoleWeaponOrProp(pb, spec, cx, bobY, f, state, facingWest, facingNorth, tint = ::tint)

        // 6. Long Back Hair (Emilia, Beatrice, Elsa)
        if (spec.longHair) {
            pb.roundedStone(cx - 12 + sideShift, 18 + bobY, 24, 24, tint(spec.hairSh), tint(spec.hair), tint(spec.hairSh), INK)
            if (spec.role == RoleKind.BEATRICE) {
                pb.roundedStone(cx - 17, 22 + bobY, 7, 19, tint(spec.hair), tint(spec.hairHi), tint(spec.hairSh), INK)
                pb.roundedStone(cx + 10, 22 + bobY, 7, 19, tint(spec.hair), tint(spec.hairHi), tint(spec.hairSh), INK)
            }
        }

        // 7. Expressive Rounded Head & Face
        val hx = cx + sideShift
        val hy = 20 + bobY
        pb.ellipseShaded(hx.toFloat(), hy.toFloat(), 11f, 11f, tint(spec.skin), tint(spec.skin), tint(spec.skinSh), INK)
        pb.ellipseShaded(hx.toFloat(), (hy - 4).toFloat(), 11.5f, 8.5f, tint(spec.hair), tint(spec.hairHi), tint(spec.hairSh), INK)
        pb.rect(hx - 11, hy - 4, 4, 11, tint(spec.hair))
        pb.rect(hx + 7, hy - 4, 4, 11, tint(spec.hair))

        if (facingNorth) {
            pb.ellipseShaded(hx.toFloat(), hy.toFloat(), 11f, 10.5f, tint(spec.hair), tint(spec.hairHi), tint(spec.hairSh), INK)
        } else {
            val eyeY = hy + 1
            if (hurt) {
                // Dramatic clenched hurt eyes (> <)
                pb.line(hx - 6, eyeY, hx - 3, eyeY + 2, INK)
                pb.line(hx - 6, eyeY + 4, hx - 3, eyeY + 2, INK)
                pb.line(hx + 6, eyeY, hx + 3, eyeY + 2, INK)
                pb.line(hx + 6, eyeY + 4, hx + 3, eyeY + 2, INK)
            } else {
                if (!facingWest) {
                    val ex = hx + 3
                    pb.rect(ex, eyeY, 3, 4, spec.eyeCol)
                    pb.px(ex, eyeY, 0xFFFFFFFF.toInt())
                }
                if (!facingEast) {
                    val ex = hx - 6
                    pb.rect(ex, eyeY, 3, 4, spec.eyeCol)
                    pb.px(ex, eyeY, 0xFFFFFFFF.toInt())
                }
            }
            if ((spec.longHair || spec.hasApron || spec.isChild) && !hurt) {
                pb.rect(hx - 8, eyeY + 4, 3, 2, 0x66FF7A99)
                pb.rect(hx + 5, eyeY + 4, 3, 2, 0x66FF7A99)
            }
        }

        // Accessories
        if (spec.isArmor) {
            pb.ellipseShaded(hx.toFloat(), (hy - 6).toFloat(), 12f, 6f, tint(spec.outfit1Hi), 0xFFFFFFFF.toInt(), tint(spec.outfit1Sh), INK)
            pb.rect(hx - 2, hy - 14, 4, 5, tint(spec.accent))
        } else if (spec.role == RoleKind.KONBINI_CASHIER || spec.role == RoleKind.KONBINI_STAFF) {
            // Crisp Lawson-style blue retail cap & visor
            pb.ellipseShaded(hx.toFloat(), (hy - 8).toFloat(), 11f, 5.5f, tint(spec.outfit1), tint(spec.outfit1Hi), tint(spec.outfit1Sh), INK)
            pb.rect(hx - 9, hy - 5, 18, 2, tint(spec.outfit2))
            if (!facingNorth) {
                pb.rect(hx - 7 + sideShift, hy - 4, 14, 3, tint(spec.outfit1Sh))
            }
        } else if (spec.hasRibbon) {
            pb.rect(hx - 9, hy - 9, 18, 3, tint(spec.outfit2))
            pb.rect(hx + 5, hy - 11, 5, 4, tint(spec.accent))
        }

        return pb.toBitmap()
    }

    private fun drawRoleWeaponOrProp(
        pb: PixelBuffer,
        spec: Spec,
        cx: Int,
        bobY: Int,
        f: Int,
        state: AnimState,
        facingWest: Boolean,
        facingNorth: Boolean,
        tint: (Int) -> Int
    ) {
        val dir = if (facingWest) -1 else 1
        val handX = cx + dir * 15
        val handY = 36 + bobY

        // Non-combat idle props
        if (state != AnimState.ATTACK) {
            when (spec.role) {
                RoleKind.KADOMON -> if (!facingNorth) {
                    pb.ellipseShaded(cx + 14f, (38 + bobY).toFloat(), 4f, 4f, 0xFFE63946.toInt(), 0xFFFF8590.toInt(), 0xFF941D29.toInt(), INK)
                }
                RoleKind.REINHARD -> pb.rect(cx - 13, 38 + bobY, 3, 14, 0xFFE9C46A.toInt())
                RoleKind.GUARD -> {
                    pb.rect(cx + 15, 16 + bobY, 2, 34, 0xFF8C5A34.toInt())
                    pb.rect(cx + 14, 12 + bobY, 4, 6, 0xFFD4DFEE.toInt())
                }
                RoleKind.ELSA -> {
                    pb.line(cx - 14, 38 + bobY, cx - 18, 48 + bobY, 0xFFD9DCE8.toInt())
                    pb.line(cx + 14, 38 + bobY, cx + 18, 48 + bobY, 0xFFD9DCE8.toInt())
                }
                RoleKind.REM -> {
                    pb.ellipseShaded(cx + 16f, (46 + bobY).toFloat(), 4f, 4f, 0xFF9BA8BD.toInt(), 0xFFFFFFFF.toInt(), 0xFF475061.toInt(), INK)
                }
                else -> {}
            }
            return
        }

        // Dynamic multi-frame combat weapon & slash arcs!
        val reach = when (f) { 0 -> 4; 1 -> 13; 2 -> 11; else -> 6 }
        val tipX = (handX + dir * reach).coerceIn(4, 59)
        val tipY = (handY - when (f) { 0 -> 6; 1 -> 4; 2 -> -3; else -> 1 }).coerceIn(6, 56)

        when (spec.role) {
            RoleKind.SUBARU -> {
                // Heavy Oak Club / Punch + Violet Yin Shamac Fist Sparks
                pb.line(handX, handY, tipX, tipY - 5, 0xFF8C5A34.toInt())
                pb.ellipseShaded(tipX.toFloat(), (tipY - 5).toFloat(), 4f, 4f, 0xFFA66C41.toInt(), 0xFFD1935E.toInt(), 0xFF543219.toInt(), INK)
                if (f == 1 || f == 2) {
                    drawSlashArc(pb, tipX, tipY - 4, dir, 0xFFF57C2A.toInt(), 0xFFFFE58F.toInt())
                }
            }
            RoleKind.EMILIA -> {
                // Radiant Ice Crystal Lance & Snow Sparkles
                pb.line(handX, handY, tipX, tipY - 8, 0xFF53B2E8.toInt())
                pb.ellipseShaded(tipX.toFloat(), (tipY - 8).toFloat(), 5f, 5f, 0xFF9EEBFF.toInt(), 0xFFFFFFFF.toInt(), 0xFF3A8DC2.toInt(), INK)
                if (f == 1 || f == 2) {
                    drawSlashArc(pb, tipX, tipY - 6, dir, 0xFF7BE3FF.toInt(), 0xFFFFFFFF.toInt())
                }
            }
            RoleKind.REM -> {
                // Iconic Chained Silver Spiked Morningstar Flail Swing
                val chainEndX = (handX + dir * (reach + 3)).coerceIn(5, 58)
                val chainEndY = (handY - when (f) { 0 -> 10; 1 -> 2; 2 -> -8; else -> 0 }).coerceIn(6, 56)
                pb.line(handX, handY, chainEndX, chainEndY, 0xFFB8C4D4.toInt())
                pb.ellipseShaded(chainEndX.toFloat(), chainEndY.toFloat(), 5.5f, 5.5f, 0xFF9BA8BD.toInt(), 0xFFFFFFFF.toInt(), 0xFF475061.toInt(), INK)
                if (f == 1 || f == 2) {
                    drawSlashArc(pb, chainEndX, chainEndY, dir, 0xFF5FA8FF.toInt(), 0xFFFFFFFF.toInt())
                }
            }
            RoleKind.RAM -> {
                // Twin Rose-Pink El Fura Wind Blades
                drawSlashArc(pb, tipX, tipY - 4, dir, 0xFFFF82B2.toInt(), 0xFFFFE3EF.toInt())
                if (f == 1 || f == 2) {
                    drawSlashArc(pb, (tipX - dir * 3).coerceIn(4, 59), tipY + 2, dir, 0xFFFFB7D5.toInt(), 0xFFFFFFFF.toInt())
                }
            }
            RoleKind.BEATRICE -> {
                // Floating Crimson/Gold Grimoire & Minya Amethyst Spears
                pb.roundedStone(handX - 3, handY - 12, 8, 10, 0xFF942248.toInt(), 0xFFE9C46A.toInt(), 0xFF470D21.toInt(), INK)
                pb.ellipseShaded(tipX.toFloat(), (tipY - 7).toFloat(), 4f, 6f, 0xFFD06BFF.toInt(), 0xFFF5D0FF.toInt(), 0xFF6B21A8.toInt(), INK)
            }
            RoleKind.ELSA -> {
                // Dual Reverse-Grip Kukri Blades + Crimson-Violet Crescent Arc
                pb.line(handX, handY, tipX, tipY - 9, 0xFFE8EEF8.toInt())
                pb.line(cx - dir * 13, handY, (cx - dir * 18).coerceIn(3, 60), handY - 7, 0xFFD0D8E8.toInt())
                if (f == 1 || f == 2) {
                    drawSlashArc(pb, tipX, tipY - 5, dir, 0xFFA855F7.toInt(), 0xFFFF4D6D.toInt())
                }
            }
            RoleKind.REINHARD, RoleKind.GUARD -> {
                // Dragon Sword Reid / Guard Spear Golden-Silver Slash
                pb.line(handX, handY, tipX, tipY - 11, 0xFFF4F7FF.toInt())
                if (f == 1 || f == 2) {
                    drawSlashArc(pb, tipX, tipY - 6, dir, 0xFFE9C46A.toInt(), 0xFFFFFFFF.toInt())
                }
            }
            else -> {
                pb.line(handX, handY, tipX, tipY - 7, 0xFFD4C4A8.toInt())
                if (f == 1 || f == 2) {
                    drawSlashArc(pb, tipX, tipY - 5, dir, tint(spec.accent), 0xFFFFFFFF.toInt())
                }
            }
        }
    }

    private fun drawSlashArc(pb: PixelBuffer, cx: Int, cy: Int, dir: Int, outerCol: Int, coreCol: Int) {
        for (dy in -9..9) {
            val curve = (9 - kotlin.math.abs(dy)) / 2
            val x = (cx + dir * curve).coerceIn(2, 61)
            val y = (cy + dy).coerceIn(2, 61)
            pb.rect(x - 1, y, 3, 1, outerCol)
            pb.px(x, y, coreCol)
        }
    }

    private fun renderPuck64(spec: Spec, f: Int): Bitmap {
        val pb = PixelBuffer(64, 64)
        val bob = if (f % 2 == 0) 0 else -3
        pb.ellipse(32f, 56f, 10f, 3.5f, 0x440B0814)
        pb.ellipseShaded(32f, (30 + bob).toFloat(), 10f, 10f, spec.hair, spec.hairHi, spec.hairSh, INK)
        pb.roundedStone(21, 16 + bob, 6, 8, spec.hair, spec.hairHi, spec.hairSh, INK)
        pb.roundedStone(37, 16 + bob, 6, 8, spec.hair, spec.hairHi, spec.hairSh, INK)
        pb.rect(23, 18 + bob, 2, 4, 0xFFFFB7C5.toInt())
        pb.rect(39, 18 + bob, 2, 4, 0xFFFFB7C5.toInt())
        pb.rect(27, 29 + bob, 3, 4, spec.eyeCol)
        pb.px(27, 29 + bob, 0xFFFFFFFF.toInt())
        pb.rect(34, 29 + bob, 3, 4, spec.eyeCol)
        pb.px(34, 29 + bob, 0xFFFFFFFF.toInt())
        pb.roundedStone(26, 39 + bob, 12, 11, spec.outfit2, 0xFFFFFFFF.toInt(), spec.hairSh, INK)
        pb.ellipseShaded(43f, (42 + bob).toFloat(), 6f, 4f, spec.hair, spec.hairHi, spec.hairSh, INK)
        return pb.toBitmap()
    }

    fun renderWolgarm64(facing: Direction8, state: AnimState, frameIndex: Int): Bitmap {
        val pb = PixelBuffer(64, 64)
        val f = frameIndex % 4
        val attacking = state == AnimState.ATTACK
        val hurt = state == AnimState.HURT
        val facingLeft = facing == Direction8.W || facing == Direction8.NW || facing == Direction8.SW
        val dir = if (facingLeft) -1 else 1
        val lungeX = if (attacking) dir * (if (f == 1 || f == 2) 5 else -2) else 0
        val bob = (if (f % 2 == 1) -2 else 0) + (if (attacking && (f == 1 || f == 2)) -3 else 0)
        val fur = if (hurt) 0xFFFF7788.toInt() else 0xFF3E384D.toInt()
        val furHi = if (hurt) 0xFFFFB0BA.toInt() else 0xFF5D5573.toInt()
        val furSh = 0xFF211C2B.toInt()

        pb.ellipse(32f + lungeX, 54f, 18f, 6f, 0x660B0814)

        // Muscular body & animated legs
        pb.ellipseShaded(32f + lungeX, (38 + bob).toFloat(), 16f, 10f, fur, furHi, furSh, INK)
        val stride = if (f % 2 == 0) 3 else -3
        pb.roundedStone(20 + lungeX + stride, 44, 5, 11, furSh, fur, furSh, INK)
        pb.roundedStone(38 + lungeX - stride, 44, 5, 11, furSh, fur, furSh, INK)

        // Wolf head, bone horn, crimson eye, and snapping jaw + claw swipe on ATTACK
        val headX = 32 + lungeX + dir * 13
        pb.ellipseShaded(headX.toFloat(), (29 + bob).toFloat(), 9f, 8f, fur, furHi, furSh, INK)
        pb.rect(headX - 2, 17 + bob, 4, 7, 0xFFE9C46A.toInt())
        pb.rect(headX + dir * 3, 27 + bob, 3, 3, 0xFFFF2E55.toInt())
        pb.px(headX + dir * 3, 27 + bob, 0xFFFFFFFF.toInt())

        if (attacking && (f == 1 || f == 2)) {
            val biteX = (headX + dir * 9).coerceIn(3, 60)
            pb.rect(biteX - 1, 31 + bob, 3, 3, 0xFFFFFFFF.toInt())
            drawSlashArc(pb, biteX, 34 + bob, dir, 0xFFFF4D6D.toInt(), 0xFFFFFFFF.toInt())
        }
        return pb.toBitmap()
    }
}
