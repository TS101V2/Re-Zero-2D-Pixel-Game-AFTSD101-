package com.example.game.engine

import com.example.game.model.ComicPanelItem
import com.example.game.model.CutsceneSequence
import com.example.game.model.CutsceneSlide
import com.example.game.model.CutsceneVisualKind
import com.example.game.model.NpcId

/**
 * Image-based cutscene & multi-panel comic sequence controller for key Re:Zero story beats.
 * Drives the canon late-night Japanese convenience store opening (everyday shopping, eerie
 * foreshadowing flashes, sudden sensory-distortion transport to Lugunica), plus alley rescue,
 * manor arrival, and Emilia's true-name reveal.
 */
class CutsceneManager {

    var activeCutscene: CutsceneSequence? = null
        private set

    fun isActive(): Boolean = activeCutscene != null

    fun start(sequence: CutsceneSequence): CutsceneSequence {
        val started = sequence.copy(slideIndex = 0)
        activeCutscene = started
        return started
    }

    fun restore(sequence: CutsceneSequence?) {
        activeCutscene = sequence
    }

    fun clear() {
        activeCutscene = null
    }

    /**
     * Advances to the next cutscene slide or panel; completes and invokes [onFinished] when done.
     */
    fun advance(onFinished: (CutsceneSequence) -> Unit): CutsceneSequence? {
        val seq = activeCutscene ?: return null
        return if (seq.slideIndex + 1 < seq.slides.size) {
            val next = seq.copy(slideIndex = seq.slideIndex + 1)
            activeCutscene = next
            next
        } else {
            activeCutscene = null
            onFinished(seq)
            null
        }
    }

    fun skip(onFinished: (CutsceneSequence) -> Unit) {
        val seq = activeCutscene ?: return
        activeCutscene = null
        onFinished(seq)
    }

    companion object {
        /** Backwards-compatible alias that now launches the canon convenience store intro. */
        fun buildIntroTruckCutscene(): CutsceneSequence = buildIntroKonbiniCutscene()

        fun buildIntroKonbiniCutscene(): CutsceneSequence = CutsceneSequence(
            id = "intro_konbini_isekai",
            slides = listOf(
                CutsceneSlide(
                    title = "EVERYDAY SHOPPING — LATE-NIGHT KONBINI",
                    speaker = "SUBARU NATSUKI",
                    caption = "Cup ramen, corn soup chips, and a cold drink... Just a quiet late-night convenience store run under buzzing fluorescent lights.",
                    visualKind = CutsceneVisualKind.KONBINI_SHOP,
                    sfxBurst = "DING-DONG",
                    isSubaru = true
                ),
                CutsceneSlide(
                    title = "EERIE FORESHADOWING — FLEETING FLASH",
                    speaker = "SUBARU NATSUKI",
                    caption = "...W-wait, what was that just now?! Cold blood, a silver-haired girl reaching through shadow, the glint of curved blades—my chest hurts... Did I imagine it?",
                    visualKind = CutsceneVisualKind.KONBINI_FORESHADOW,
                    isComicPage = true,
                    showFlashOnEnter = true,
                    sfxBurst = "THUMP...!",
                    isSubaru = true,
                    comicPanels = listOf(
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.KONBINI_SHOP,
                            sfxBurst = "FLICKER...",
                            borderHex = 0xFF7BE3FF
                        ),
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.KONBINI_FORESHADOW,
                            sfxBurst = "GLINT!!",
                            borderHex = 0xFF9C4DFF
                        ),
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.KONBINI_FORESHADOW,
                            sfxBurst = "DON'T DIE",
                            borderHex = 0xFFE0485A,
                            portraitNpc = NpcId.EMILIA
                        )
                    )
                ),
                CutsceneSlide(
                    title = "SUDDEN TRANSPORT — STEPPING OUTSIDE",
                    speaker = "SUBARU NATSUKI",
                    caption = "I grip my plastic grocery bag and step past the sliding doors... Wait—my eyes blink dry, the street noise warps, and neon night splits open into sunlight—?!",
                    visualKind = CutsceneVisualKind.KONBINI_WARP,
                    showFlashOnEnter = true,
                    sfxBurst = "WARP!!",
                    isSubaru = true
                ),
                CutsceneSlide(
                    title = "ROYAL CAPITAL OF LUGUNICA",
                    speaker = "SUBARU NATSUKI",
                    caption = "...Whoa!! No convenience store, no asphalt—cobblestone plazas, market stalls, and giant ground dragons?! I actually got summoned to another world! Let's ask around!",
                    visualKind = CutsceneVisualKind.PLAZA_ARRIVAL,
                    isSubaru = true
                )
            ),
            onFinishToast = "Welcome to Lugunica! Move with the stick and talk to Kadomon."
        )

        fun buildAlleyRescueCutscene(emiliaKnown: Boolean): CutsceneSequence = CutsceneSequence(
            id = "alley_spirit_rescue",
            slides = listOf(
                CutsceneSlide(
                    title = "BACK ALLEY ICE BURST",
                    speaker = if (emiliaKnown) "EMILIA" else "SATELLA",
                    caption = "Hold right there! Pick on someone your own size—Puck, freeze the alley cobblestones!",
                    visualKind = CutsceneVisualKind.ALLEY_RESCUE,
                    isComicPage = true,
                    showFlashOnEnter = true,
                    sfxBurst = "SHATTER!!",
                    portraitNpc = NpcId.EMILIA,
                    comicPanels = listOf(
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.ALLEY_RESCUE,
                            sfxBurst = "FREEZE!!",
                            borderHex = 0xFF7BE3FF,
                            portraitNpc = NpcId.EMILIA
                        ),
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.PLAZA_ARRIVAL,
                            sfxBurst = "SAVED!!",
                            borderHex = 0xFFF57C2A,
                            isSubaru = true
                        )
                    )
                )
            ),
            onFinishToast = "Silver Spirit Arts & Party Mechanics unlocked!"
        )

        fun buildManorArrivalCutscene(): CutsceneSequence = CutsceneSequence(
            id = "roswaal_manor_arrival",
            slides = listOf(
                CutsceneSlide(
                    title = "ROSWAAL ESTATE COURTYARD",
                    speaker = "REM & RAM",
                    caption = "Welcome to Margrave Roswaal's Domain, honored guest. Sister, observe his atrocious posture—still, Lord Roswaal expects you inside.",
                    visualKind = CutsceneVisualKind.MANOR_ARRIVAL,
                    isComicPage = true,
                    sfxBurst = "WELCOME!",
                    portraitNpc = NpcId.REM,
                    comicPanels = listOf(
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.MANOR_ARRIVAL,
                            sfxBurst = "MANOR!",
                            borderHex = 0xFFFF82B2,
                            portraitNpc = NpcId.RAM
                        ),
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.MANOR_ARRIVAL,
                            sfxBurst = "TEA?",
                            borderHex = 0xFF5FA8FF,
                            portraitNpc = NpcId.REM
                        )
                    )
                )
            ),
            onFinishToast = "Arrived at Roswaal Manor Courtyard! Speak to Rem, Ram & Beatrice."
        )

        fun buildNameRevealCutscene(): CutsceneSequence = CutsceneSequence(
            id = "emilia_name_reveal",
            slides = listOf(
                CutsceneSlide(
                    title = "TRUE NAME REVEALED",
                    speaker = "EMILIA",
                    caption = "I owe you everything, Subaru. Calling myself 'Satella' was unfair—my true name is Emilia. Let's walk together toward Roswaal Manor!",
                    visualKind = CutsceneVisualKind.NAME_REVEAL,
                    portraitNpc = NpcId.EMILIA
                )
            ),
            onFinishMemoryFlag = "emilia_name_known",
            onFinishToast = "Emilia's true name revealed! Travel east to Roswaal Manor."
        )
    }
}
