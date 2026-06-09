package com.raw2gaze.android.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PointF
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.View
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.random.Random

class GazeOverlayView(context: Context) : View(context) {
    private val bubblePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val tuningStore = GazeTuningConfigStore(context)
    private val particles = mutableListOf<Particle>()
    private var targetPoint: PointF? = null
    private var paintPoint: PointF? = null
    private var velocityX = 0f
    private var velocityY = 0f
    private var accelerationX = 0f
    private var accelerationY = 0f
    private var squash = 1f
    private var stretch = 1f
    private var rotationRad = 0f
    private var emitCounter = 0
    private var animating = false
    private val animationRunnable = object : Runnable {
        override fun run() {
            updateAnimation()
            if (animating) {
                postDelayed(this, ANIMATION_INTERVAL_MS)
            }
        }
    }

    fun setPoint(point: OverlayGazePoint?) {
        if (point?.valid != true) {
            targetPoint = null
            paintPoint = null
            velocityX = 0f
            velocityY = 0f
            accelerationX = 0f
            accelerationY = 0f
            squash = 1f
            stretch = 1f
            rotationRad = 0f
            particles.clear()
            stopAnimation()
            invalidate()
            return
        }
        val nextTarget = PointF(point.xPx, point.yPx)
        targetPoint = nextTarget
        if (paintPoint == null) {
            paintPoint = PointF(nextTarget.x, nextTarget.y)
            velocityX = 0f
            velocityY = 0f
        }
        startAnimation()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (targetPoint != null) startAnimation()
    }

    override fun onDetachedFromWindow() {
        stopAnimation()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val tuning = tuningStore.load()
        val current = paintPoint ?: return
        val radius = tuning.trackingBaseRadiusPx
        val horizontalRadius = radius * stretch
        val verticalRadius = radius * squash
        val outerHorizontalRadius = horizontalRadius * tuning.trackingOuterRingScale
        val outerVerticalRadius = verticalRadius * tuning.trackingOuterRingScale
        val edgeColor = intArrayOf(100, 200, 255)

        particles.forEach { particle ->
            bubblePaint.shader = null
            bubblePaint.color = Color.argb(
                particle.alpha,
                PARTICLE_RED,
                PARTICLE_GREEN,
                PARTICLE_BLUE,
            )
            canvas.drawCircle(particle.x, particle.y, particle.size * 0.5f, bubblePaint)
        }

        canvas.save()
        canvas.translate(current.x, current.y)
        canvas.rotate(Math.toDegrees(rotationRad.toDouble()).toFloat())
        canvas.scale(
            if (outerHorizontalRadius == 0f) 1f else outerHorizontalRadius / (radius * tuning.trackingOuterRingScale),
            if (outerVerticalRadius == 0f) 1f else outerVerticalRadius / (radius * tuning.trackingOuterRingScale),
        )

        val outerRadius = radius * tuning.trackingOuterRingScale
        bubblePaint.shader = RadialGradient(
            0f,
            0f,
            outerRadius * 1.08f,
            intArrayOf(
                Color.argb(0, edgeColor[0], edgeColor[1], edgeColor[2]),
                Color.argb(0, edgeColor[0], edgeColor[1], edgeColor[2]),
                Color.argb(232, edgeColor[0], edgeColor[1], edgeColor[2]),
                Color.argb(156, edgeColor[0], edgeColor[1], edgeColor[2]),
                Color.argb(0, edgeColor[0], edgeColor[1], edgeColor[2]),
            ),
            floatArrayOf(0f, 0.87f, 0.965f, 0.985f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(0f, 0f, outerRadius, bubblePaint)

        canvas.restore()
        canvas.save()
        canvas.translate(current.x, current.y)
        canvas.rotate(Math.toDegrees(rotationRad.toDouble()).toFloat())
        canvas.scale(
            if (horizontalRadius == 0f) 1f else horizontalRadius / radius,
            if (verticalRadius == 0f) 1f else verticalRadius / radius,
        )
        bubblePaint.shader = RadialGradient(
            0f,
            0f,
            radius,
            intArrayOf(
                Color.argb(0, 100, 200, 255),
                Color.argb(0, 100, 200, 255),
                Color.argb(16, 100, 200, 255),
                Color.argb(52, 100, 200, 255),
                Color.argb(118, 100, 200, 255),
                Color.argb(170, 100, 200, 255),
            ),
            floatArrayOf(
                0f,
                tuning.trackingClearHoleRatio,
                minOf(tuning.trackingClearHoleRatio + 0.10f, 0.86f),
                0.86f,
                0.95f,
                1f,
            ),
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(0f, 0f, radius, bubblePaint)
        bubblePaint.shader = null
        canvas.restore()
    }

    private fun startAnimation() {
        if (animating || !isAttachedToWindow) return
        animating = true
        removeCallbacks(animationRunnable)
        post(animationRunnable)
    }

    private fun stopAnimation() {
        animating = false
        removeCallbacks(animationRunnable)
    }

    private fun updateAnimation() {
        val target = targetPoint ?: return
        val current = paintPoint ?: return
        val tuning = tuningStore.load()
        val directionX = target.x - current.x
        val directionY = target.y - current.y
        accelerationX = directionX * tuning.trackingSpringConstant
        accelerationY = directionY * tuning.trackingSpringConstant
        velocityX += accelerationX
        velocityY += accelerationY
        velocityX *= tuning.trackingDamping
        velocityY *= tuning.trackingDamping

        val speedBeforeClamp = hypot(velocityX.toDouble(), velocityY.toDouble()).toFloat()
        if (speedBeforeClamp > tuning.trackingMaxVelocityPx) {
            val scale = tuning.trackingMaxVelocityPx / speedBeforeClamp
            velocityX *= scale
            velocityY *= scale
        }

        val newX = current.x + velocityX
        val newY = current.y + velocityY
        current.x = tuning.trackingPositionSmoothingFactor * newX +
            (1f - tuning.trackingPositionSmoothingFactor) * current.x
        current.y = tuning.trackingPositionSmoothingFactor * newY +
            (1f - tuning.trackingPositionSmoothingFactor) * current.y

        val speed = hypot(velocityX.toDouble(), velocityY.toDouble()).toFloat()
        if (speed > MOTION_DEFORM_THRESHOLD_PX) {
            rotationRad = atan2(velocityY, velocityX)
            val deformFactor = (speed / tuning.trackingDeformReferenceSpeedPx).coerceAtMost(1f) * 0.25f
            squash = 1f - deformFactor
            stretch = 1f + deformFactor
        } else {
            squash += (1f - squash) * tuning.trackingSquashRecoveryRate
            stretch += (1f - stretch) * tuning.trackingSquashRecoveryRate
        }

        emitCounter += 1
        if (emitCounter >= EMIT_RATE && speed > PARTICLE_EMIT_SPEED_PX) {
            emitCounter = 0
            emitParticle(tuning)
        }
        updateParticles()
        invalidate()
    }

    private fun emitParticle(tuning: GazeTuningConfig) {
        if (particles.size >= MAX_PARTICLES) return
        val current = paintPoint ?: return
        val speed = hypot(velocityX.toDouble(), velocityY.toDouble()).toFloat()
        if (speed <= 1e-6f) return
        val tailDirX = -velocityX / speed
        val tailDirY = -velocityY / speed
        val sideDirX = -tailDirY
        val sideDirY = tailDirX
        val radius = tuning.trackingBaseRadiusPx
        val tailDistance = radius * Random.nextFloatRange(0.72f, 0.9f)
        val sideOffset = radius * Random.nextFloatRange(-0.16f, 0.16f)
        val backOffset = radius * Random.nextFloatRange(0f, 0.12f)
        val x = current.x + tailDirX * (tailDistance + backOffset) + sideDirX * sideOffset
        val y = current.y + tailDirY * (tailDistance + backOffset) + sideDirY * sideOffset
        val tailSpeed = Random.nextFloatRange(0.5f, 1.35f)
        val sideSpeed = Random.nextFloatRange(-0.2f, 0.2f)
        val life = Random.nextInt(10, 31)
        particles += Particle(
            x = x,
            y = y,
            vx = tailDirX * tailSpeed + sideDirX * sideSpeed,
            vy = tailDirY * tailSpeed + sideDirY * sideSpeed,
            size = Random.nextFloatRange(2f, 5f),
            life = life,
            maxLife = life,
            alpha = Random.nextInt(50, 151),
        )
    }

    private fun updateParticles() {
        val iterator = particles.iterator()
        while (iterator.hasNext()) {
            val particle = iterator.next()
            particle.x += particle.vx
            particle.y += particle.vy
            particle.life -= 1
            particle.size *= 0.95f
            particle.alpha = (255f * (particle.life.toFloat() / particle.maxLife.toFloat()))
                .toInt()
                .coerceIn(0, 255)
            if (particle.life <= 0) {
                iterator.remove()
            }
        }
    }

    private data class Particle(
        var x: Float,
        var y: Float,
        val vx: Float,
        val vy: Float,
        var size: Float,
        var life: Int,
        val maxLife: Int,
        var alpha: Int,
    )

    private companion object {
        const val ANIMATION_INTERVAL_MS = 10L
        const val MOTION_DEFORM_THRESHOLD_PX = 5f
        const val PARTICLE_EMIT_SPEED_PX = 10f
        const val MAX_PARTICLES = 15
        const val EMIT_RATE = 3
        const val PARTICLE_RED = 180
        const val PARTICLE_GREEN = 230
        const val PARTICLE_BLUE = 255

        fun Random.nextFloatRange(min: Float, max: Float): Float =
            min + nextFloat() * (max - min)
    }
}
