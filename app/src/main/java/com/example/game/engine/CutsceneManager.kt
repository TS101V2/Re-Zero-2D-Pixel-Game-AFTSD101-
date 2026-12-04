package com.example.game.engine

import com.example.game.model.ComicPanelItem
import com.example.game.model.CutsceneSequence
import com.example.game.model.CutsceneSlide
import com.example.game.model.CutsceneVisualKind
import com.example.game.model.NpcId

/**
 * Image-based cutscene & multi-panel comic sequence controller for key Re:Zero story beats.
 * Drives the high-resolution 'Truck Hit' intro, comic-panel aftermath, alley rescue, manor
 * arrival, and Emilia true-name reveal sequences.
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
        fun buildIntroTruckCutscene(): CutsceneSequence = CutsceneSequence(
            id = "intro_isekai_truck",
            slides = listOf(
                CutsceneSlide(
                    title = "CONVENIENCE STORE NIGHT — EARTH",
                    speaker = "SUBARU NATSUKI",
                    caption = "Just a normal late-night convenience store run... Huh?! Why are those headlights coming straight onto the sidewalk—WAIT, STOP!!",
                    visualKind = CutsceneVisualKind.TRUCK_PANIC,
                    sfxBurst = "BEEP-BEEP!!",
                    isSubaru = true
                ),
                CutsceneSlide(
                    title = "SKRRT!! CRASH!!",
                    speaker = "DELIVERY TRUCK DIV677",
                    caption = "Tires screech across wet asphalt as crates burst from the skidding box truck in a blinding golden impact flash!",
                    visualKind = CutsceneVisualKind.TRUCK_IMPACT,
                    showFlashOnEnter = true,
                    sfxBurst = "CRASH!!"
                ),
                CutsceneSlide(
                    title = "COMIC AFTERMATH — MID-AIR PANIC",
                    speaker = "SUBARU NATSUKI",
                    caption = "My corn soup chips! My silver flip phone! Wait—why am I spinning in slow motion?! And what are these violet shadows pulling me under—?!",
                    visualKind = CutsceneVisualKind.COMIC_AFTER_HIT,
                    isComicPage = true,
                    sfxBurst = "WHOOSH!!",
                    isSubaru = true,
                    comicPanels = listOf(
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.TRUCK_IMPACT,
                            sfxBurst = "WHAM!!",
                            borderHex = 0xFFE0485A
                        ),
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.COMIC_AFTER_HIT,
                            sfxBurst = "NOOO!!",
                            borderHex = 0xFFF57C2A
                        ),
                        ComicPanelItem(
                            visualKind = CutsceneVisualKind.PLAZA_ARRIVAL,
                            sfxBurst = "FLASH!!",
                            borderHex = 0xFF7BE3FF
                        )
                    )
                ),
                CutsceneSlide(
                    title = "ROYAL CAPITAL OF LUGUNICA",
                    speaker = "SUBARU NATSUKI",
                    caption = "...Whoa! No hospital... cobblestone plazas... giant dragon-lizards?! Am I—did I actually get summoned to another world?! Let's ask around!",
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
