package com.example.game.engine

import com.example.game.model.CameraEase
import com.example.game.model.CameraTarget
import kotlin.math.pow

/**
 * Smooth cinematic camera state controller supporting easing curves, dynamic zoom,
 * actor tracking, dialogue framing offsets (keeping characters comfortably above the
 * bottom dialogue bar), camera shake, and seamless reset back to gameplay follow.
 */
class CinematicCameraController {

    var active: Boolean = false
        private set

    var focusX: Float = 0f
        private set
    var focusY: Float = 0f
        private set
    var zoomMultiplier: Float = 1f
        private set

    var shakeTimer: Float = 0f
        private set
    var shakeMag: Float = 0f
        private set

    private var moveActive: Boolean = false
    private var moveStartX: Float = 0f
    private var moveStartY: Float = 0f
    private var moveEndX: Float = 0f
    private var moveEndY: Float = 0f
    private var moveElapsed: Float = 0f
    private var moveDuration: Float = 0f
    private var moveEase: CameraEase = CameraEase.EASE_IN_OUT

    private var zoomActive: Boolean = false
    private var zoomStart: Float = 1f
    private var zoomEnd: Float = 1f
    private var zoomElapsed: Float = 0f
    private var zoomDuration: Float = 0f
    private var zoomEase: CameraEase = CameraEase.EASE_IN_OUT

    private var followTarget: CameraTarget? = null
    private var followSmoothness: Float = 6.5f
    private var focusTargetRef: CameraTarget? = null
    private var keepFollowingAfterFocus: Boolean = false
    private var returningToGameplay: Boolean = false

    fun beginAt(x: Float, y: Float, zoom: Float = 1f) {
        active = true
        focusX = x
        focusY = y
        zoomMultiplier = zoom.coerceIn(0.75f, 1.75f)
        moveActive = false
        zoomActive = false
        followTarget = null
        focusTargetRef = null
        keepFollowingAfterFocus = false
        returningToGameplay = false
        shakeTimer = 0f
        shakeMag = 0f
    }

    fun snapTo(x: Float, y: Float, zoom: Float? = null) {
        active = true
        focusX = x
        focusY = y
        moveActive = false
        followTarget = null
        focusTargetRef = null
        keepFollowingAfterFocus = false
        if (zoom != null) {
            zoomMultiplier = zoom.coerceIn(0.75f, 1.75f)
            zoomActive = false
        }
    }

    fun moveTo(x: Float, y: Float, durationSec: Float, ease: CameraEase = CameraEase.EASE_IN_OUT) {
        active = true
        followTarget = null
        focusTargetRef = null
        returningToGameplay = false
        if (durationSec <= 0.01f) {
            focusX = x
            focusY = y
            moveActive = false
            return
        }
        moveStartX = focusX
        moveStartY = focusY
        moveEndX = x
        moveEndY = y
        moveElapsed = 0f
        moveDuration = durationSec
        moveEase = ease
        moveActive = true
    }

    fun zoomTo(targetZoom: Float, durationSec: Float, ease: CameraEase = CameraEase.EASE_IN_OUT) {
        active = true
        val clamped = targetZoom.coerceIn(0.75f, 1.75f)
        if (durationSec <= 0.01f) {
            zoomMultiplier = clamped
            zoomActive = false
            return
        }
        zoomStart = zoomMultiplier
        zoomEnd = clamped
        zoomElapsed = 0f
        zoomDuration = durationSec
        zoomEase = ease
        zoomActive = true
    }

    fun focusOn(
        target: CameraTarget,
        resolvedX: Float,
        resolvedY: Float,
        zoom: Float,
        durationSec: Float,
        ease: CameraEase,
        keepFollowing: Boolean
    ) {
        active = true
        returningToGameplay = false
        focusTargetRef = target
        keepFollowingAfterFocus = keepFollowing
        if (durationSec <= 0.01f) {
            focusX = resolvedX
            focusY = resolvedY
            zoomMultiplier = zoom.coerceIn(0.75f, 1.75f)
            moveActive = false
            zoomActive = false
            if (keepFollowing) followTarget = target
        } else {
            moveStartX = focusX
            moveStartY = focusY
            moveEndX = resolvedX
            moveEndY = resolvedY
            moveElapsed = 0f
            moveDuration = durationSec
            moveEase = ease
            moveActive = true
            zoomTo(zoom, durationSec, ease)
        }
    }

    fun follow(target: CameraTarget, smoothness: Float = 6.5f) {
        active = true
        returningToGameplay = false
        moveActive = false
        followTarget = target
        followSmoothness = smoothness.coerceIn(1f, 20f)
    }

    fun shake(intensity: Float, durationSec: Float) {
        shakeMag = maxOf(shakeMag, intensity)
        shakeTimer = maxOf(shakeTimer, durationSec)
    }

    fun resetToGameplay(playerX: Float, playerY: Float, durationSec: Float) {
        followTarget = null
        focusTargetRef = null
        keepFollowingAfterFocus = false
        if (durationSec <= 0.01f) {
            stop()
            return
        }
        returningToGameplay = true
        moveStartX = focusX
        moveStartY = focusY
        moveEndX = playerX
        moveEndY = playerY
        moveElapsed = 0f
        moveDuration = durationSec
        moveEase = CameraEase.EASE_IN_OUT
        moveActive = true
        zoomTo(1f, durationSec, CameraEase.EASE_IN_OUT)
    }

    fun stop() {
        active = false
        moveActive = false
        zoomActive = false
        followTarget = null
        focusTargetRef = null
        keepFollowingAfterFocus = false
        returningToGameplay = false
        zoomMultiplier = 1f
        shakeTimer = 0f
        shakeMag = 0f
    }

    val isMoving: Boolean get() = moveActive
    val isZooming: Boolean get() = zoomActive

    fun tick(
        dt: Float,
        dialogueOpen: Boolean,
        resolveTarget: (CameraTarget) -> Pair<Float, Float>?
    ) {
        if (!active) return

        if (shakeTimer > 0f) {
            shakeTimer = (shakeTimer - dt).coerceAtLeast(0f)
            if (shakeTimer <= 0f) shakeMag = 0f
        }

        // Subtle downward offset during dialogue shifts sprites slightly upward out of the dialogue box
        val dialogueYOffset = if (dialogueOpen && !returningToGameplay) 18f else 0f

        if (focusTargetRef != null && moveActive) {
            resolveTarget(focusTargetRef!!)?.let { (tx, ty) ->
                moveEndX = tx
                moveEndY = ty + dialogueYOffset
            }
        }

        if (moveActive) {
            moveElapsed += dt
            val rawT = (moveElapsed / moveDuration).coerceIn(0f, 1f)
            val eased = applyEase(rawT, moveEase)
            focusX = moveStartX + (moveEndX - moveStartX) * eased
            focusY = moveStartY + (moveEndY - moveStartY) * eased
            if (rawT >= 1f) {
                focusX = moveEndX
                focusY = moveEndY
                moveActive = false
                if (keepFollowingAfterFocus && focusTargetRef != null) {
                    followTarget = focusTargetRef
                }
            }
        } else if (followTarget != null) {
            resolveTarget(followTarget!!)?.let { (tx, ty) ->
                val alpha = (1f - kotlin.math.exp(-followSmoothness * dt)).coerceIn(0f, 1f)
                focusX += (tx - focusX) * alpha
                focusY += ((ty + dialogueYOffset) - focusY) * alpha
            }
        }

        if (zoomActive) {
            zoomElapsed += dt
            val rawT = (zoomElapsed / zoomDuration).coerceIn(0f, 1f)
            val eased = applyEase(rawT, zoomEase)
            zoomMultiplier = (zoomStart + (zoomEnd - zoomStart) * eased).coerceIn(0.75f, 1.75f)
            if (rawT >= 1f) {
                zoomMultiplier = zoomEnd
                zoomActive = false
            }
        }

        if (returningToGameplay && !moveActive && !zoomActive) {
            stop()
        }
    }

    private fun applyEase(t: Float, ease: CameraEase): Float = when (ease) {
        CameraEase.LINEAR -> t
        CameraEase.EASE_IN_OUT -> if (t < 0.5f) 4f * t * t * t else 1f - (-2f * t + 2f).pow(3) / 2f
        CameraEase.EASE_OUT_CUBIC -> 1f - (1f - t).pow(3)
        CameraEase.EASE_IN_CUBIC -> t.pow(3)
    }
}
