package com.example.game.engine.cinematic

import kotlin.math.sin
import kotlin.math.cos
import kotlin.math.sqrt

class CinematicCameraDirector {
    var x: Float = 0f
    var y: Float = 0f
    var zoom: Float = 1.0f
    var offsetX: Float = 0f
    var offsetY: Float = 0f

    var targetX: Float = 0f
    var targetY: Float = 0f
    var targetZoom: Float = 1.0f
    var targetOffsetX: Float = 0f
    var targetOffsetY: Float = 0f

    var durationSec: Float = 0.5f
    var elapsedSec: Float = 0f
    var easing: CameraEasing = CameraEasing.EASE_IN_OUT
    var isMoving: Boolean = false

    var followTarget: ActorTarget? = null
    var shakeTimer: Float = 0f
    var shakeMagnitude: Float = 0f

    var releaseBlendTimer: Float = 0f
    var releaseBlendDuration: Float = 0.6f
    var startBlendX: Float = 0f
    var startBlendY: Float = 0f
    var startBlendZoom: Float = 1.0f

    fun moveTo(x: Float, y: Float, zoom: Float, offsetX: Float, offsetY: Float, duration: Float, easing: CameraEasing) {
        this.startBlendX = this.x
        this.startBlendY = this.y
        this.startBlendZoom = this.zoom
        this.targetX = x
        this.targetY = y
        this.targetZoom = zoom
        this.targetOffsetX = offsetX
        this.targetOffsetY = offsetY
        this.durationSec = maxOf(0.01f, duration)
        this.elapsedSec = 0f
        this.easing = easing
        this.isMoving = true
        this.followTarget = null
    }

    fun follow(target: ActorTarget, zoom: Float, offsetX: Float, offsetY: Float, duration: Float, easing: CameraEasing) {
        this.targetZoom = zoom
        this.targetOffsetX = offsetX
        this.targetOffsetY = offsetY
        this.durationSec = maxOf(0.01f, duration)
        this.elapsedSec = 0f
        this.easing = easing
        this.isMoving = true
        this.followTarget = target
    }

    fun shake(duration: Float, magnitude: Float) {
        this.shakeTimer = duration
        this.shakeMagnitude = magnitude
    }

    fun release(duration: Float) {
        this.releaseBlendTimer = duration
        this.releaseBlendDuration = maxOf(0.01f, duration)
        this.startBlendX = this.x
        this.startBlendY = this.y
        this.startBlendZoom = this.zoom
        this.isMoving = false
        this.followTarget = null
    }

    fun tick(dt: Float, getActorPos: (ActorTarget) -> Pair<Float, Float>?) {
        if (shakeTimer > 0f) {
            shakeTimer -= dt
        }

        if (followTarget != null) {
            val pos = getActorPos(followTarget!!)
            if (pos != null) {
                targetX = pos.first
                targetY = pos.second
            }
        }

        if (isMoving) {
            elapsedSec += dt
            val rawProg = (elapsedSec / durationSec).coerceIn(0f, 1f)
            val prog = applyEasing(rawProg, easing)
            x = startBlendX + (targetX - startBlendX) * prog
            y = startBlendY + (targetY - startBlendY) * prog
            zoom = startBlendZoom + (targetZoom - startBlendZoom) * prog
            offsetX = targetOffsetX
            offsetY = targetOffsetY
            if (rawProg >= 1f) {
                isMoving = false
            }
        } else if (followTarget != null) {
            val pos = getActorPos(followTarget!!)
            if (pos != null) {
                x += (pos.first - x) * 10f * dt
                y += (pos.second - y) * 10f * dt
                zoom += (targetZoom - zoom) * 8f * dt
                offsetX = targetOffsetX
                offsetY = targetOffsetY
            }
        }

        if (releaseBlendTimer > 0f) {
            releaseBlendTimer -= dt
            val rProg = (1f - (releaseBlendTimer / releaseBlendDuration)).coerceIn(0f, 1f)
            // Blend back smoothly to player/default camera
        }
    }

    fun getShakeOffset(): Pair<Float, Float> {
        if (shakeTimer <= 0f || shakeMagnitude <= 0f) return 0f to 0f
        val angle = (shakeTimer * 45f) % (2f * Math.PI.toFloat())
        val currentMag = shakeMagnitude * (shakeTimer / 0.5f).coerceIn(0.1f, 1f)
        return (cos(angle) * currentMag) to (sin(angle * 1.3f) * currentMag)
    }

    private fun applyEasing(t: Float, easing: CameraEasing): Float {
        return when (easing) {
            CameraEasing.LINEAR -> t
            CameraEasing.EASE_IN -> t * t
            CameraEasing.EASE_OUT -> t * (2f - t)
            CameraEasing.EASE_IN_OUT -> if (t < 0.5f) 2f * t * t else -1f + (4f - 2f * t) * t
            CameraEasing.OVERSHOOT -> {
                val s = 1.70158f
                val t2 = t - 1f
                t2 * t2 * ((s + 1f) * t2 + s) + 1f
            }
        }
    }
}
