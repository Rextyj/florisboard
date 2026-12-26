/*
 * Copyright (C) 2026 The FlorisBoard Contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package dev.patrickgold.florisboard.ime.catpet

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Draws the peeking kitten's head, ears, expressive tracking eyes, whiskers, and heart particles.
 *
 * The head is anchored so its chin rests along [baselineY] (the top lip of the keyboard window).
 */
internal fun DrawScope.drawPeekingKittenHead(
    centerX: Float,
    baselineY: Float,
    unitPx: Float,
    palette: CatPalette,
    lookX: Float,
    lookY: Float,
    blinkProgress: Float,
    happyAmount: Float,
    sleepyAmount: Float,
    breathePhase: Float,
    earTwitchLeft: Float,
    earTwitchRight: Float,
    headSquish: Float,
    excitedAmount: Float,
    heartProgress: Float,
) {
    val headW = unitPx * 2.15f
    val headH = unitPx * 1.52f
    val breatheOffset = sin(breathePhase * 2f * PI.toFloat()) * unitPx * 0.045f
    val headCenterY = baselineY - headH * 0.30f + breatheOffset + headSquish * unitPx * 0.14f
    val headTiltDeg = (lookX * 7.5f).coerceIn(-9f, 9f)
    val scaleX = 1f + headSquish * 0.10f
    val scaleY = 1f - headSquish * 0.10f
    val strokeW = (unitPx * 0.065f).coerceAtLeast(1.8f)

    // Soft ambient shadow behind chin/head
    drawOval(
        color = Color.Black.copy(alpha = 0.14f),
        topLeft = Offset(centerX - headW * 0.56f, baselineY - unitPx * 0.22f),
        size = Size(headW * 1.12f, unitPx * 0.34f),
    )

    withTransform({
        translate(left = centerX, top = headCenterY)
        rotate(degrees = headTiltDeg, pivot = Offset.Zero)
        scale(scaleX = scaleX, scaleY = scaleY, pivot = Offset(0f, headH * 0.35f))
    }) {
        // Left & right pointy kitten ears
        drawCatEar(
            isLeft = true,
            headW = headW,
            headH = headH,
            palette = palette,
            strokeW = strokeW,
            twitchDeg = earTwitchLeft * -14f,
        )
        drawCatEar(
            isLeft = false,
            headW = headW,
            headH = headH,
            palette = palette,
            strokeW = strokeW,
            twitchDeg = earTwitchRight * 14f,
        )

        // Main chubby head silhouette
        val headPath = Path().apply {
            val hw = headW * 0.5f
            val hh = headH * 0.5f
            moveTo(-hw * 0.88f, hh * 0.28f)
            cubicTo(
                -hw * 1.06f, -hh * 0.28f,
                -hw * 0.78f, -hh * 0.96f,
                0f, -hh * 0.96f,
            )
            cubicTo(
                hw * 0.78f, -hh * 0.96f,
                hw * 1.06f, -hh * 0.28f,
                hw * 0.88f, hh * 0.28f,
            )
            cubicTo(
                hw * 0.72f, hh * 0.82f,
                -hw * 0.72f, hh * 0.82f,
                -hw * 0.88f, hh * 0.28f,
            )
            close()
        }

        drawPath(
            path = headPath,
            brush = Brush.verticalGradient(
                colors = listOf(palette.furPrimary, palette.furPrimary, palette.furSecondary.copy(alpha = 0.25f).compositeOverSafe(palette.furPrimary)),
                startY = -headH * 0.5f,
                endY = headH * 0.5f,
            ),
        )

        // Optional coat markings
        if (palette.hasCalicoPatches) {
            drawOval(
                color = palette.furSecondary.copy(alpha = 0.92f),
                topLeft = Offset(-headW * 0.44f, -headH * 0.45f),
                size = Size(headW * 0.42f, headH * 0.48f),
            )
            drawOval(
                color = palette.furAccent.copy(alpha = 0.92f),
                topLeft = Offset(headW * 0.08f, -headH * 0.46f),
                size = Size(headW * 0.36f, headH * 0.38f),
            )
        }

        if (palette.hasStripes) {
            val stripeStroke = Stroke(width = strokeW * 1.15f, cap = StrokeCap.Round)
            // Classic forehead tabby stripes
            for (i in -1..1) {
                val sx = i * headW * 0.095f
                val topY = -headH * 0.42f + (if (i == 0) 0f else headH * 0.04f)
                val botY = -headH * 0.21f
                drawLine(
                    color = palette.furAccent.copy(alpha = 0.85f),
                    start = Offset(sx, topY),
                    end = Offset(sx * 0.75f, botY),
                    strokeWidth = stripeStroke.width,
                    cap = StrokeCap.Round,
                )
            }
            // Cheek stripes
            for (side in listOf(-1f, 1f)) {
                drawLine(
                    color = palette.furAccent.copy(alpha = 0.7f),
                    start = Offset(side * headW * 0.44f, -headH * 0.02f),
                    end = Offset(side * headW * 0.33f, headH * 0.02f),
                    strokeWidth = strokeW * 0.9f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = palette.furAccent.copy(alpha = 0.7f),
                    start = Offset(side * headW * 0.43f, headH * 0.11f),
                    end = Offset(side * headW * 0.32f, headH * 0.12f),
                    strokeWidth = strokeW * 0.9f,
                    cap = StrokeCap.Round,
                )
            }
        }

        if (palette.hasTuxedoMuzzle) {
            drawOval(
                color = palette.furSecondary,
                topLeft = Offset(-headW * 0.23f, -headH * 0.03f),
                size = Size(headW * 0.46f, headH * 0.40f),
            )
        }

        // Subtle glossy fur highlight on crown
        drawOval(
            color = Color.White.copy(alpha = 0.12f),
            topLeft = Offset(-headW * 0.20f, -headH * 0.42f),
            size = Size(headW * 0.40f, headH * 0.14f),
        )

        // Head outline
        drawPath(
            path = headPath,
            color = palette.outline,
            style = Stroke(width = strokeW, join = StrokeJoin.Round, cap = StrokeCap.Round),
        )

        // Rosy blush cheeks
        val blushAlpha = (0.28f + happyAmount * 0.38f + excitedAmount * 0.14f).coerceIn(0f, 0.72f)
        for (side in listOf(-1f, 1f)) {
            drawOval(
                color = palette.cheekBlush.copy(alpha = blushAlpha),
                topLeft = Offset(
                    x = side * headW * 0.27f - headW * 0.08f,
                    y = headH * 0.04f,
                ),
                size = Size(headW * 0.16f, headH * 0.10f),
            )
        }

        // Expressive eyes
        val eyeSpacingX = headW * 0.205f
        val eyeBaseY = -headH * 0.07f
        val eyeRadius = unitPx * 0.21f
        val pupilShiftX = lookX * eyeRadius * 0.34f
        val pupilShiftY = lookY * eyeRadius * 0.28f

        for (side in listOf(-1f, 1f)) {
            val ex = side * eyeSpacingX
            drawCatEye(
                center = Offset(ex, eyeBaseY),
                radius = eyeRadius,
                palette = palette,
                pupilShift = Offset(pupilShiftX, pupilShiftY),
                blinkProgress = blinkProgress,
                happyAmount = happyAmount,
                sleepyAmount = sleepyAmount,
                excitedAmount = excitedAmount,
                strokeW = strokeW,
            )
        }

        // Cute tiny pink nose
        val noseY = headH * 0.055f
        val noseW = unitPx * 0.13f
        val noseH = unitPx * 0.09f
        val nosePath = Path().apply {
            moveTo(-noseW * 0.5f, noseY - noseH * 0.35f)
            quadraticTo(0f, noseY - noseH * 0.55f, noseW * 0.5f, noseY - noseH * 0.35f)
            quadraticTo(noseW * 0.22f, noseY + noseH * 0.45f, 0f, noseY + noseH * 0.52f)
            quadraticTo(-noseW * 0.22f, noseY + noseH * 0.45f, -noseW * 0.5f, noseY - noseH * 0.35f)
            close()
        }
        drawPath(nosePath, color = palette.noseAndPads)

        // Little :3 mouth (opens slightly when happy/excited!)
        val mouthStroke = Stroke(width = strokeW * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val mouthY = noseY + noseH * 0.55f
        val mouthSpan = unitPx * 0.15f
        val mouthDip = unitPx * (0.09f + happyAmount * 0.04f)
        val mouthPath = Path().apply {
            moveTo(-mouthSpan, mouthY + mouthDip * 0.2f)
            quadraticTo(-mouthSpan * 0.5f, mouthY + mouthDip, 0f, mouthY)
            quadraticTo(mouthSpan * 0.5f, mouthY + mouthDip, mouthSpan, mouthY + mouthDip * 0.2f)
        }
        if (happyAmount > 0.35f || excitedAmount > 0.65f) {
            val openMouthAlpha = maxOf(happyAmount, excitedAmount * 0.6f).coerceIn(0f, 1f)
            drawOval(
                color = Color(0xFFFF7597).copy(alpha = openMouthAlpha * 0.85f),
                topLeft = Offset(-mouthSpan * 0.34f, mouthY + mouthDip * 0.25f),
                size = Size(mouthSpan * 0.68f, mouthDip * 0.85f),
            )
        }
        drawPath(mouthPath, color = palette.outline, style = mouthStroke)

        // Delicate whiskers (3 on each side)
        val whiskerColor = palette.outline.copy(alpha = 0.65f)
        val whiskerW = (strokeW * 0.58f).coerceAtLeast(1.2f)
        for (side in listOf(-1f, 1f)) {
            val baseX = side * headW * 0.35f
            val tipX = side * headW * 0.63f
            val offsets = listOf(-0.04f to -0.10f, 0.06f to 0.05f, 0.16f to 0.21f)
            for ((startDy, endDy) in offsets) {
                drawLine(
                    color = whiskerColor,
                    start = Offset(baseX, headH * startDy),
                    end = Offset(tipX, headH * endDy),
                    strokeWidth = whiskerW,
                    cap = StrokeCap.Round,
                )
            }
        }
    }

    // Floating heart particles when petted
    if (heartProgress in 0.01f..0.99f) {
        val alpha = (1f - heartProgress).coerceIn(0f, 1f)
        val rise = heartProgress * unitPx * 1.25f
        drawTinyHeart(
            center = Offset(centerX - headW * 0.36f, baselineY - headH * 0.72f - rise),
            radius = unitPx * 0.17f * (0.85f + heartProgress * 0.35f),
            color = Color(0xFFFF6B9D).copy(alpha = alpha),
        )
        drawTinyHeart(
            center = Offset(centerX + headW * 0.34f, baselineY - headH * 0.86f - rise * 1.15f),
            radius = unitPx * 0.13f * (0.85f + heartProgress * 0.35f),
            color = Color(0xFFFF9EBB).copy(alpha = alpha * 0.9f),
        )
    }

    // Floating sleepy Z dots when napping
    if (sleepyAmount > 0.5f) {
        val zAlpha = ((sleepyAmount - 0.5f) * 2f).coerceIn(0f, 0.85f)
        val phase = (breathePhase % 1f)
        for (idx in 0..2) {
            val p = (phase + idx * 0.33f) % 1f
            val zx = centerX + headW * (0.36f + p * 0.22f)
            val zy = baselineY - headH * (0.58f + p * 0.65f)
            val zSize = unitPx * (0.11f + p * 0.08f)
            drawMiniZ(
                center = Offset(zx, zy),
                size = zSize,
                color = Color(0xFF8E9AAF).copy(alpha = zAlpha * (1f - p)),
                strokeWidth = (strokeW * 0.6f).coerceAtLeast(1.4f),
            )
        }
    }
}

private fun DrawScope.drawCatEar(
    isLeft: Boolean,
    headW: Float,
    headH: Float,
    palette: CatPalette,
    strokeW: Float,
    twitchDeg: Float,
) {
    val side = if (isLeft) -1f else 1f
    val pivot = Offset(side * headW * 0.29f, -headH * 0.35f)
    val outerBase = Offset(side * headW * 0.43f, -headH * 0.18f)
    val innerBase = Offset(side * headW * 0.12f, -headH * 0.42f)
    val tip = Offset(side * headW * 0.39f, -headH * 0.78f)

    val earFill = when {
        palette.hasCalicoPatches && isLeft -> palette.furSecondary
        palette.hasCalicoPatches && !isLeft -> palette.furAccent
        else -> palette.furPrimary
    }

    rotate(degrees = twitchDeg, pivot = pivot) {
        val outerPath = Path().apply {
            moveTo(outerBase.x, outerBase.y)
            quadraticTo(side * headW * 0.49f, -headH * 0.52f, tip.x, tip.y)
            quadraticTo(side * headW * 0.22f, -headH * 0.66f, innerBase.x, innerBase.y)
            close()
        }
        drawPath(outerPath, color = earFill)

        val innerPath = Path().apply {
            moveTo(side * headW * 0.36f, -headH * 0.26f)
            quadraticTo(side * headW * 0.41f, -headH * 0.49f, side * headW * 0.35f, -headH * 0.64f)
            quadraticTo(side * headW * 0.23f, -headH * 0.55f, side * headW * 0.19f, -headH * 0.38f)
            close()
        }
        drawPath(innerPath, color = palette.earInner.copy(alpha = 0.88f))

        drawPath(
            path = outerPath,
            color = palette.outline,
            style = Stroke(width = strokeW, join = StrokeJoin.Round, cap = StrokeCap.Round),
        )
    }
}

private fun DrawScope.drawCatEye(
    center: Offset,
    radius: Float,
    palette: CatPalette,
    pupilShift: Offset,
    blinkProgress: Float,
    happyAmount: Float,
    sleepyAmount: Float,
    excitedAmount: Float,
    strokeW: Float,
) {
    if (happyAmount > 0.45f) {
        // Happy ^ ^ eye arc
        val arcPath = Path().apply {
            moveTo(center.x - radius * 0.92f, center.y + radius * 0.18f)
            quadraticTo(center.x, center.y - radius * 0.82f, center.x + radius * 0.92f, center.y + radius * 0.18f)
        }
        drawPath(
            path = arcPath,
            color = palette.outline,
            style = Stroke(width = strokeW * 1.15f, cap = StrokeCap.Round),
        )
        return
    }

    val closedAmount = maxOf(blinkProgress, sleepyAmount * 0.88f).coerceIn(0f, 1f)
    if (closedAmount > 0.82f) {
        // Gentle closed / sleeping curved eyelid
        val arcPath = Path().apply {
            moveTo(center.x - radius * 0.85f, center.y)
            quadraticTo(center.x, center.y + radius * 0.42f, center.x + radius * 0.85f, center.y)
        }
        drawPath(
            path = arcPath,
            color = palette.outline,
            style = Stroke(width = strokeW * 1.05f, cap = StrokeCap.Round),
        )
        return
    }

    val openScaleY = (1f - closedAmount * 0.85f).coerceIn(0.15f, 1f)
    val irisHeight = radius * 2f * openScaleY

    // Outer iris
    drawOval(
        color = palette.eyeIris,
        topLeft = Offset(center.x - radius, center.y - irisHeight * 0.5f),
        size = Size(radius * 2f, irisHeight),
    )

    // Dilated expressive pupil tracking finger
    val pupilRadius = radius * (0.62f + excitedAmount * 0.16f)
    val pupilCenter = Offset(center.x + pupilShift.x, center.y + pupilShift.y * openScaleY)
    drawOval(
        color = palette.eyePupil,
        topLeft = Offset(pupilCenter.x - pupilRadius, pupilCenter.y - pupilRadius * openScaleY),
        size = Size(pupilRadius * 2f, pupilRadius * 2f * openScaleY),
    )

    // Crisp glossy catchlights
    if (openScaleY > 0.35f) {
        drawCircle(
            color = Color.White,
            radius = radius * 0.28f,
            center = Offset(
                pupilCenter.x - radius * 0.25f,
                pupilCenter.y - radius * 0.24f * openScaleY,
            ),
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = radius * 0.12f,
            center = Offset(
                pupilCenter.x + radius * 0.26f,
                pupilCenter.y + radius * 0.20f * openScaleY,
            ),
        )
    }

    // Clean eye rim
    drawOval(
        color = palette.outline,
        topLeft = Offset(center.x - radius, center.y - irisHeight * 0.5f),
        size = Size(radius * 2f, irisHeight),
        style = Stroke(width = strokeW * 0.72f),
    )
}

/**
 * Draws either a resting paw gripping the top edge of the keyboard, or an extending arm + chubby paw
 * batting down onto a pressed key's exact `(x, y)` center.
 */
internal fun DrawScope.drawKittenPaw(
    shoulderOffset: Offset,
    pawCenter: Offset,
    unitPx: Float,
    palette: CatPalette,
    reachProgress: Float,
    impactAlpha: Float,
) {
    val strokeW = (unitPx * 0.062f).coerceAtLeast(1.7f)
    val pawRadius = unitPx * 0.36f
    val clampedReach = reachProgress.coerceIn(0f, 1f)

    // Soft impact ripple right around the key being batted
    if (impactAlpha > 0.02f) {
        drawCircle(
            color = palette.noseAndPads.copy(alpha = impactAlpha * 0.35f),
            radius = pawRadius * (1.25f + (1f - impactAlpha) * 0.9f),
            center = pawCenter,
            style = Stroke(width = strokeW * 1.1f),
        )
        for (i in 0..3) {
            val angle = (i * 90f + 45f) * PI.toFloat() / 180f
            val r0 = pawRadius * (1.05f + (1f - impactAlpha) * 0.45f)
            val r1 = r0 + unitPx * 0.16f
            drawLine(
                color = palette.yarnPrimary.copy(alpha = impactAlpha * 0.7f),
                start = Offset(pawCenter.x + cos(angle) * r0, pawCenter.y + sin(angle) * r0),
                end = Offset(pawCenter.x + cos(angle) * r1, pawCenter.y + sin(angle) * r1),
                strokeWidth = strokeW * 0.85f,
                cap = StrokeCap.Round,
            )
        }
    }

    val dx = pawCenter.x - shoulderOffset.x
    val dy = pawCenter.y - shoulderOffset.y
    val dist = hypot(dx, dy)
    val armAlpha = (0.96f - clampedReach * 0.10f).coerceIn(0.80f, 0.96f)
    val pawAlpha = (0.98f - clampedReach * 0.10f).coerceIn(0.84f, 1f)

    // Draw extending fuzzy arm + seamlessly joined paw when reaching downward onto the keys
    if (clampedReach > 0.06f && dist > pawRadius * 0.35f) {
        val angleDeg = atan2(dy, dx) * 180f / PI.toFloat() - 90f
        val shoulderHalfW = pawRadius * 0.68f
        val wristHalfW = pawRadius * 0.86f
        val armPath = Path().apply {
            moveTo(-shoulderHalfW, -pawRadius * 0.25f)
            lineTo(-wristHalfW, dist)
            cubicTo(
                -wristHalfW * 1.15f, dist + pawRadius * 0.92f,
                wristHalfW * 1.15f, dist + pawRadius * 0.92f,
                wristHalfW, dist,
            )
            lineTo(shoulderHalfW, -pawRadius * 0.25f)
            cubicTo(
                shoulderHalfW * 0.8f, -pawRadius * 0.85f,
                -shoulderHalfW * 0.8f, -pawRadius * 0.85f,
                -shoulderHalfW, -pawRadius * 0.25f,
            )
            close()
        }

        withTransform({
            translate(left = shoulderOffset.x, top = shoulderOffset.y)
            rotate(degrees = angleDeg, pivot = Offset.Zero)
        }) {
            // Soft drop shadow beneath whole limb
            withTransform({ translate(left = strokeW, top = strokeW * 1.2f) }) {
                drawPath(path = armPath, color = Color.Black.copy(alpha = 0.14f))
            }
            // Unified fur fill (no wrist seam!)
            drawPath(path = armPath, color = palette.furPrimary.copy(alpha = armAlpha))
            // Optional light paw-tip fur (e.g. Tuxedo / Tabby white socks)
            if (palette.pawTip != palette.furPrimary) {
                drawOval(
                    color = palette.pawTip.copy(alpha = pawAlpha),
                    topLeft = Offset(-wristHalfW * 0.96f, dist - pawRadius * 0.55f),
                    size = Size(wristHalfW * 1.92f, pawRadius * 1.25f),
                )
            }
            // Crisp single outer outline around arm + paw
            drawPath(
                path = armPath,
                color = palette.outline.copy(alpha = armAlpha),
                style = Stroke(width = strokeW, join = StrokeJoin.Round, cap = StrokeCap.Round),
            )
            // Cute pink toe beans right at the paw tip
            val beanAlpha = ((clampedReach - 0.18f) / 0.50f).coerceIn(0f, 0.94f)
            if (beanAlpha > 0.02f) {
                drawOval(
                    color = palette.noseAndPads.copy(alpha = beanAlpha),
                    topLeft = Offset(-pawRadius * 0.38f, dist - pawRadius * 0.22f),
                    size = Size(pawRadius * 0.76f, pawRadius * 0.54f),
                )
                val beanPositions = listOf(
                    Offset(-pawRadius * 0.44f, dist + pawRadius * 0.36f),
                    Offset(0f, dist + pawRadius * 0.48f),
                    Offset(pawRadius * 0.44f, dist + pawRadius * 0.36f),
                )
                for (bp in beanPositions) {
                    drawCircle(
                        color = palette.noseAndPads.copy(alpha = beanAlpha),
                        radius = pawRadius * 0.18f,
                        center = bp,
                    )
                }
            }
        }
        return
    }

    // Resting chubby paw gripping the top lip of the keyboard
    withTransform({
        translate(left = pawCenter.x, top = pawCenter.y)
    }) {
        drawOval(
            color = Color.Black.copy(alpha = 0.15f),
            topLeft = Offset(-pawRadius * 1.04f, -pawRadius * 0.62f + strokeW * 1.2f),
            size = Size(pawRadius * 2.08f, pawRadius * 1.56f),
        )
        drawOval(
            color = palette.pawTip.copy(alpha = pawAlpha),
            topLeft = Offset(-pawRadius, -pawRadius * 0.78f),
            size = Size(pawRadius * 2f, pawRadius * 1.62f),
        )
        drawOval(
            color = palette.outline.copy(alpha = pawAlpha),
            topLeft = Offset(-pawRadius, -pawRadius * 0.78f),
            size = Size(pawRadius * 2f, pawRadius * 1.62f),
            style = Stroke(width = strokeW),
        )
        // Little resting paw finger creases gripping the keyboard lip
        val creaseW = (strokeW * 0.72f).coerceAtLeast(1.3f)
        for (side in listOf(-1f, 1f)) {
            drawLine(
                color = palette.outline.copy(alpha = 0.75f),
                start = Offset(side * pawRadius * 0.32f, pawRadius * 0.22f),
                end = Offset(side * pawRadius * 0.36f, pawRadius * 0.74f),
                strokeWidth = creaseW,
                cap = StrokeCap.Round,
            )
        }
    }
}

/**
 * Draws the cute interactive yarn ball toy sitting along the keyboard top edge.
 */
internal fun DrawScope.drawYarnBallToy(
    center: Offset,
    radius: Float,
    palette: CatPalette,
    rotationDeg: Float,
    baselineY: Float,
) {
    val strokeW = (radius * 0.13f).coerceAtLeast(1.6f)

    // Little curled loose yarn tail resting along the keyboard edge
    val tailPath = Path().apply {
        moveTo(center.x + radius * 0.75f, center.y + radius * 0.5f)
        cubicTo(
            center.x + radius * 1.45f, center.y + radius * 0.75f,
            center.x + radius * 1.30f, baselineY - radius * 0.1f,
            center.x + radius * 1.95f, baselineY - radius * 0.15f,
        )
    }
    drawPath(
        path = tailPath,
        color = palette.yarnPrimary,
        style = Stroke(width = strokeW * 1.15f, cap = StrokeCap.Round),
    )

    // Ground shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.16f),
        topLeft = Offset(center.x - radius * 0.9f, baselineY - radius * 0.22f),
        size = Size(radius * 1.8f, radius * 0.36f),
    )

    rotate(degrees = rotationDeg, pivot = center) {
        drawCircle(
            color = palette.yarnPrimary,
            radius = radius,
            center = center,
        )

        // Wrapped yarn strand arcs
        val strandStroke = Stroke(width = strokeW * 0.85f, cap = StrokeCap.Round)
        val arc1 = Path().apply {
            moveTo(center.x - radius * 0.78f, center.y - radius * 0.28f)
            quadraticTo(center.x, center.y - radius * 0.65f, center.x + radius * 0.78f, center.y - radius * 0.12f)
        }
        val arc2 = Path().apply {
            moveTo(center.x - radius * 0.62f, center.y + radius * 0.45f)
            quadraticTo(center.x + radius * 0.05f, center.y - radius * 0.08f, center.x + radius * 0.62f, center.y - radius * 0.56f)
        }
        val arc3 = Path().apply {
            moveTo(center.x - radius * 0.35f, center.y - radius * 0.78f)
            quadraticTo(center.x - radius * 0.12f, center.y + radius * 0.12f, center.x + radius * 0.52f, center.y + radius * 0.65f)
        }
        drawPath(arc1, color = palette.yarnHighlight, style = strandStroke)
        drawPath(arc2, color = palette.yarnHighlight.copy(alpha = 0.8f), style = strandStroke)
        drawPath(arc3, color = palette.outline.copy(alpha = 0.28f), style = strandStroke)

        drawCircle(
            color = palette.outline,
            radius = radius,
            center = center,
            style = Stroke(width = strokeW),
        )
    }
}

private fun DrawScope.drawTinyHeart(
    center: Offset,
    radius: Float,
    color: Color,
) {
    val path = Path().apply {
        moveTo(center.x, center.y + radius * 0.9f)
        cubicTo(
            center.x - radius * 1.35f, center.y + radius * 0.1f,
            center.x - radius * 1.05f, center.y - radius * 1.05f,
            center.x, center.y - radius * 0.32f,
        )
        cubicTo(
            center.x + radius * 1.05f, center.y - radius * 1.05f,
            center.x + radius * 1.35f, center.y + radius * 0.1f,
            center.x, center.y + radius * 0.9f,
        )
        close()
    }
    drawPath(path, color = color)
}

private fun DrawScope.drawMiniZ(
    center: Offset,
    size: Float,
    color: Color,
    strokeWidth: Float,
) {
    val half = size * 0.5f
    val path = Path().apply {
        moveTo(center.x - half, center.y - half)
        lineTo(center.x + half, center.y - half)
        lineTo(center.x - half, center.y + half)
        lineTo(center.x + half, center.y + half)
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

private fun Color.compositeOverSafe(background: Color): Color {
    val a = this.alpha
    val inv = 1f - a
    return Color(
        red = this.red * a + background.red * inv,
        green = this.green * a + background.green * inv,
        blue = this.blue * a + background.blue * inv,
        alpha = 1f,
    )
}
