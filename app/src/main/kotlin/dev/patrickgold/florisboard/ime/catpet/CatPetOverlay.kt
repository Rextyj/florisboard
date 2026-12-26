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

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import dev.patrickgold.florisboard.app.FlorisPreferenceStore
import dev.patrickgold.florisboard.ime.keyboard3.interaction.InteractionKind
import dev.patrickgold.florisboard.ime.keyboard3.interaction.LocalInteractionController
import dev.patrickgold.florisboard.ime.window.LocalWindowController
import dev.patrickgold.jetpref.datastore.model.collectAsState
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Renders the kitten's head (peeking behind the top edge of the keyboard) and its interactive yarn toy.
 *
 * Mounted *before* [dev.patrickgold.florisboard.ime.window.ImeWindow] inside [dev.patrickgold.florisboard.ime.window.ImeRootWindow]
 * so the keyboard lip naturally overlaps the kitten's chin just like a cat peeking from behind the keys.
 */
@Composable
fun BoxScope.CatPetBackOverlay() {
    val prefs by FlorisPreferenceStore
    val enabled by prefs.catPet.enabled.collectAsState()
    val coatStyle by prefs.catPet.coatStyle.collectAsState()
    val scalePercent by prefs.catPet.sizePercent.collectAsState()
    val showToyPref by prefs.catPet.showYarnToy.collectAsState()

    val windowController = LocalWindowController.current
    val catController = LocalCatPetController.current ?: return
    val interactionController = LocalInteractionController.current
    val windowInsets by windowController.activeWindowInsets.collectAsState()
    val editorState by windowController.editor.state.collectAsState()

    DisposableEffect(enabled, editorState.isEnabled) {
        onDispose {
            windowController.updateExtraTouchableBounds(null)
        }
    }

    val windowBounds = windowInsets?.boundsPx
    if (!enabled || editorState.isEnabled || windowBounds == null || windowBounds.isEmpty) {
        LaunchedEffect(Unit) {
            windowController.updateExtraTouchableBounds(null)
        }
        return
    }

    val density = LocalDensity.current
    val palette = remember(coatStyle) { coatStyle.toPalette() }
    val scale = (scalePercent / 100f).coerceIn(0.7f, 1.4f)
    val unitPx = with(density) { 26.dp.toPx() * scale }
    val baselineY = windowBounds.top.toFloat()

    val lastKeyTap by catController.lastKeyTap.collectAsState()
    val interaction by catController.interaction.collectAsState()

    // Gentle horizontal follow along the top edge of the keyboard
    val targetCatCenterX = remember(windowBounds, lastKeyTap, interaction) {
        val center = windowBounds.left + windowBounds.width * 0.5f
        val driftRange = windowBounds.width * 0.14f
        val bias = ((lastKeyTap?.normalizedX ?: 0.5f) - 0.5f) * 2f
        (center + bias * driftRange).coerceIn(
            windowBounds.left + unitPx * 1.4f,
            windowBounds.right - unitPx * 1.4f,
        )
    }
    val catCenterX = remember { Animatable(targetCatCenterX) }
    LaunchedEffect(targetCatCenterX) {
        catCenterX.animateTo(
            targetValue = targetCatCenterX,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessLow,
            ),
        )
    }

    // Eye gaze tracking (follows pressed key or yarn ball)
    val lookX = remember { Animatable(0f) }
    val lookY = remember { Animatable(0f) }
    val excited = remember { Animatable(0f) }
    val sleepy = remember { Animatable(0f) }
    var lastActivityMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(lastKeyTap?.seq) {
        val tap = lastKeyTap ?: return@LaunchedEffect
        lastActivityMs = System.currentTimeMillis()
        coroutineScope {
            launch { sleepy.animateTo(0f, tween(180)) }
            launch {
                val tx = ((tap.normalizedX - 0.5f) * 2f).coerceIn(-1f, 1f)
                lookX.animateTo(tx, spring(stiffness = Spring.StiffnessMediumLow))
            }
            launch {
                val ty = (0.15f + tap.normalizedY * 0.85f).coerceIn(-0.4f, 1f)
                lookY.animateTo(ty, spring(stiffness = Spring.StiffnessMediumLow))
            }
            launch {
                excited.animateTo(1f, tween(90))
                delay(420)
                excited.animateTo(0f, tween(380))
            }
        }
    }

    // Idle sleepiness & gaze recenter loop
    LaunchedEffect(Unit) {
        while (isActive) {
            delay(500)
            val idleMs = System.currentTimeMillis() - lastActivityMs
            if (idleMs > 3000L && (lookX.value != 0f || lookY.value != 0f)) {
                launch { lookX.animateTo(0f, tween(600)) }
                launch { lookY.animateTo(0f, tween(600)) }
            }
            if (idleMs > 9000L && sleepy.value < 0.99f) {
                sleepy.animateTo(1f, tween(900))
            }
        }
    }

    // Natural random eye blinking & ear twitching
    val blink = remember { Animatable(0f) }
    val earTwitchLeft = remember { Animatable(0f) }
    val earTwitchRight = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        while (isActive) {
            delay(Random.nextLong(2400L, 5200L))
            if (sleepy.value < 0.5f) {
                blink.animateTo(1f, tween(80))
                blink.animateTo(0f, tween(110))
            }
            if (Random.nextFloat() < 0.45f) {
                val ear = if (Random.nextBoolean()) earTwitchLeft else earTwitchRight
                ear.animateTo(1f, tween(90))
                ear.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 450f))
            }
        }
    }

    // Petting squish + happy eyes + floating hearts
    val headSquish = remember { Animatable(0f) }
    val happy = remember { Animatable(0f) }
    val heartProgress = remember { Animatable(0f) }

    LaunchedEffect(interaction.petSeq) {
        if (interaction.petSeq == 0L) return@LaunchedEffect
        lastActivityMs = System.currentTimeMillis()
        coroutineScope {
            launch { sleepy.animateTo(0f, tween(150)) }
            launch {
                headSquish.animateTo(1f, tween(110))
                headSquish.animateTo(0f, spring(dampingRatio = 0.4f, stiffness = 420f))
            }
            launch {
                happy.animateTo(1f, tween(110))
                delay(950)
                happy.animateTo(0f, tween(350))
            }
            launch {
                heartProgress.snapTo(0.01f)
                heartProgress.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
                heartProgress.snapTo(0f)
            }
        }
    }

    // Yarn ball spring position & bounce
    val yarnVisible = showToyPref && interaction.toyDeployed
    val yarnRadius = unitPx * 0.44f
    val targetYarnX = remember(windowBounds, interaction.yarnTargetNormalizedX) {
        (windowBounds.left + windowBounds.width * interaction.yarnTargetNormalizedX).coerceIn(
            windowBounds.left + yarnRadius * 1.4f,
            windowBounds.right - yarnRadius * 2.2f,
        )
    }
    val yarnX = remember { Animatable(targetYarnX) }
    val yarnBounceY = remember { Animatable(0f) }
    val yarnRotation = remember { Animatable(0f) }

    LaunchedEffect(targetYarnX) {
        yarnX.animateTo(
            targetValue = targetYarnX,
            animationSpec = spring(dampingRatio = 0.55f, stiffness = 240f),
        )
    }

    LaunchedEffect(interaction.yarnBatSeq) {
        if (interaction.yarnBatSeq == 0L) return@LaunchedEffect
        lastActivityMs = System.currentTimeMillis()
        coroutineScope {
            launch { sleepy.animateTo(0f, tween(150)) }
            launch {
                val gazeDir = if (targetYarnX > catCenterX.value) 0.9f else -0.9f
                lookX.animateTo(gazeDir, spring(stiffness = Spring.StiffnessMedium))
                lookY.animateTo(0.15f, spring(stiffness = Spring.StiffnessMedium))
            }
            launch {
                yarnBounceY.animateTo(-unitPx * 0.85f, tween(130, easing = FastOutSlowInEasing))
                yarnBounceY.animateTo(0f, spring(dampingRatio = 0.38f, stiffness = 320f))
            }
            launch {
                yarnRotation.animateTo(
                    targetValue = yarnRotation.value + if (targetYarnX > catCenterX.value) 210f else -210f,
                    animationSpec = tween(520, easing = FastOutSlowInEasing),
                )
            }
        }
    }

    // Gentle continuous breathing cycle
    val infiniteTransition = rememberInfiniteTransition(label = "CatPetBreathing")
    val breathePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "breathePhase",
    )

    // Keep IME touchable region synced ONLY to the kitten head + yarn ball strip so touches
    // elsewhere above the keyboard pass through untouched to the underlying app.
    val headTouchW = (unitPx * 2.5f).roundToInt()
    val headTouchH = (unitPx * 2.15f).roundToInt()
    val touchRegionLeft = if (yarnVisible) {
        minOf((catCenterX.value - headTouchW * 0.5f).roundToInt(), (yarnX.value - yarnRadius * 1.5f).roundToInt())
    } else {
        (catCenterX.value - headTouchW * 0.5f).roundToInt()
    }
    val touchRegionRight = if (yarnVisible) {
        maxOf((catCenterX.value + headTouchW * 0.5f).roundToInt(), (yarnX.value + yarnRadius * 1.8f).roundToInt())
    } else {
        (catCenterX.value + headTouchW * 0.5f).roundToInt()
    }
    val touchRegionTop = (baselineY - headTouchH).roundToInt().coerceAtLeast(0)
    val touchRegionBottom = baselineY.roundToInt()

    LaunchedEffect(touchRegionLeft, touchRegionTop, touchRegionRight, touchRegionBottom) {
        windowController.updateExtraTouchableBounds(
            IntRect(
                left = touchRegionLeft,
                top = touchRegionTop,
                right = touchRegionRight,
                bottom = touchRegionBottom,
            ),
        )
    }

    // Visual canvas for the peeking head & yarn ball (no pointer interception on the full canvas)
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawPeekingKittenHead(
            centerX = catCenterX.value,
            baselineY = baselineY,
            unitPx = unitPx,
            palette = palette,
            lookX = lookX.value,
            lookY = lookY.value,
            blinkProgress = blink.value,
            happyAmount = happy.value,
            sleepyAmount = sleepy.value,
            breathePhase = breathePhase,
            earTwitchLeft = earTwitchLeft.value,
            earTwitchRight = earTwitchRight.value,
            headSquish = headSquish.value,
            excitedAmount = excited.value,
            heartProgress = heartProgress.value,
        )

        if (yarnVisible) {
            drawYarnBallToy(
                center = Offset(
                    x = yarnX.value,
                    y = baselineY - yarnRadius * 0.85f + yarnBounceY.value,
                ),
                radius = yarnRadius,
                palette = palette,
                rotationDeg = yarnRotation.value,
                baselineY = baselineY,
            )
        }
    }

    // Interactive hitbox over the kitten head: tap to pet, pull down to toggle yarn toy
    val headBoxW = with(density) { (unitPx * 2.4f).toDp() }
    val headBoxH = with(density) { (unitPx * 2.0f).toDp() }
    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    x = (catCenterX.value - unitPx * 1.2f).roundToInt(),
                    y = (baselineY - unitPx * 2.0f).roundToInt().coerceAtLeast(0),
                )
            }
            .size(headBoxW, headBoxH)
            .pointerInput(catController, interactionController) {
                detectTapGestures(
                    onTap = {
                        catController.onPetKitten()
                        interactionController.performFeedback(InteractionKind.KeyPress)
                    },
                    onDoubleTap = {
                        catController.onToggleToy()
                        interactionController.performFeedback(InteractionKind.KeyPress)
                    },
                )
            }
            .pointerInput(catController, interactionController) {
                var dragAccum = 0f
                var triggered = false
                detectVerticalDragGestures(
                    onDragStart = {
                        dragAccum = 0f
                        triggered = false
                    },
                    onVerticalDrag = { _, dragAmount ->
                        dragAccum += dragAmount
                        if (!triggered && dragAccum > unitPx * 0.65f) {
                            triggered = true
                            catController.onToggleToy()
                            interactionController.performFeedback(InteractionKind.KeyPress)
                        }
                    },
                )
            },
    )

    // Interactive hitbox over the yarn ball toy: tap to make it bounce & let the cat chase it
    if (yarnVisible) {
        val yarnHitSize = with(density) { (yarnRadius * 2.8f).toDp() }
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (yarnX.value - yarnRadius * 1.4f).roundToInt(),
                        y = (baselineY - yarnRadius * 2.4f).roundToInt().coerceAtLeast(0),
                    )
                }
                .size(yarnHitSize)
                .pointerInput(catController, interactionController) {
                    detectTapGestures {
                        catController.onPlayWithYarn()
                        interactionController.performFeedback(InteractionKind.KeyPress)
                    }
                },
        )
    }
}

/**
 * Renders the kitten's two paws *in front* of [dev.patrickgold.florisboard.ime.window.ImeWindow].
 *
 * Resting paws grip the top lip of the keyboard; whenever a key is pressed, the chosen paw springs
 * down to bat the exact `(x, y)` coordinates of that key before snapping back to rest.
 *
 * Intentionally installs zero pointer-input modifiers so it never blocks or delays typing.
 */
@Composable
fun BoxScope.CatPetFrontOverlay() {
    val prefs by FlorisPreferenceStore
    val enabled by prefs.catPet.enabled.collectAsState()
    val coatStyle by prefs.catPet.coatStyle.collectAsState()
    val scalePercent by prefs.catPet.sizePercent.collectAsState()
    val batKeysEnabled by prefs.catPet.batKeys.collectAsState()

    val windowController = LocalWindowController.current
    val catController = LocalCatPetController.current ?: return
    val windowInsets by windowController.activeWindowInsets.collectAsState()
    val editorState by windowController.editor.state.collectAsState()

    val windowBounds = windowInsets?.boundsPx
    if (!enabled || editorState.isEnabled || windowBounds == null || windowBounds.isEmpty) {
        return
    }

    val density = LocalDensity.current
    val palette = remember(coatStyle) { coatStyle.toPalette() }
    val scale = (scalePercent / 100f).coerceIn(0.7f, 1.4f)
    val unitPx = with(density) { 26.dp.toPx() * scale }
    val baselineY = windowBounds.top.toFloat()

    val lastKeyTap by catController.lastKeyTap.collectAsState()
    val interaction by catController.interaction.collectAsState()

    // Mirror the same horizontal anchor as the peeking head
    val targetCatCenterX = remember(windowBounds, lastKeyTap, interaction) {
        val center = windowBounds.left + windowBounds.width * 0.5f
        val driftRange = windowBounds.width * 0.14f
        val bias = ((lastKeyTap?.normalizedX ?: 0.5f) - 0.5f) * 2f
        (center + bias * driftRange).coerceIn(
            windowBounds.left + unitPx * 1.4f,
            windowBounds.right - unitPx * 1.4f,
        )
    }
    val catCenterX = remember { Animatable(targetCatCenterX) }
    LaunchedEffect(targetCatCenterX) {
        catCenterX.animateTo(
            targetValue = targetCatCenterX,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessLow,
            ),
        )
    }

    val leftShoulder = Offset(catCenterX.value - unitPx * 0.78f, baselineY + unitPx * 0.08f)
    val rightShoulder = Offset(catCenterX.value + unitPx * 0.78f, baselineY + unitPx * 0.08f)

    val isWindowShown by windowController.isWindowShown.collectAsState()
    val pawScope = rememberCoroutineScope()
    // Independent job slots (0 = left paw, 1 = right paw) so activating one paw never cancels the other's retraction
    val pawJobs = remember { arrayOfNulls<Job>(2) }

    // Independent animatable states for Left and Right paws so rapid typing alternates smoothly
    val leftReach = remember { Animatable(0f) }
    val leftTargetX = remember { Animatable(leftShoulder.x) }
    val leftTargetY = remember { Animatable(leftShoulder.y) }
    val leftImpact = remember { Animatable(0f) }

    val rightReach = remember { Animatable(0f) }
    val rightTargetX = remember { Animatable(rightShoulder.x) }
    val rightTargetY = remember { Animatable(rightShoulder.y) }
    val rightImpact = remember { Animatable(0f) }

    fun triggerPawBat(
        isLeft: Boolean,
        targetX: Float,
        targetY: Float,
        holdMs: Long,
        reachStiffness: Float,
        impactStartAlpha: Float,
    ) {
        val slot = if (isLeft) 0 else 1
        val reachAnim = if (isLeft) leftReach else rightReach
        val targetXAnim = if (isLeft) leftTargetX else rightTargetX
        val targetYAnim = if (isLeft) leftTargetY else rightTargetY
        val impactAnim = if (isLeft) leftImpact else rightImpact

        pawJobs[slot]?.cancel()
        pawJobs[slot] = pawScope.launch {
            targetXAnim.snapTo(targetX)
            targetYAnim.snapTo(targetY)
            coroutineScope {
                launch {
                    reachAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = 0.62f,
                            stiffness = reachStiffness,
                        ),
                    )
                    delay(holdMs)
                    reachAnim.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = 0.72f,
                            stiffness = 460f,
                        ),
                    )
                }
                launch {
                    impactAnim.snapTo(impactStartAlpha)
                    impactAnim.animateTo(0f, tween(210, easing = FastOutSlowInEasing))
                }
            }
        }
    }

    LaunchedEffect(lastKeyTap?.seq, batKeysEnabled) {
        if (!batKeysEnabled) return@LaunchedEffect
        val tap = lastKeyTap ?: return@LaunchedEffect
        if (tap.targetRootOffset == Offset.Zero) return@LaunchedEffect
        triggerPawBat(
            isLeft = tap.pawSide == CatPawSide.LEFT,
            targetX = tap.targetRootOffset.x,
            targetY = tap.targetRootOffset.y,
            holdMs = 55L,
            reachStiffness = 1400f,
            impactStartAlpha = 1f,
        )
    }

    // Playful paw swat toward the yarn ball when user taps it!
    LaunchedEffect(interaction.yarnBatSeq) {
        if (interaction.yarnBatSeq == 0L) return@LaunchedEffect
        val yarnPxX = windowBounds.left + windowBounds.width * interaction.yarnTargetNormalizedX
        val yarnPxY = baselineY - unitPx * 0.25f
        triggerPawBat(
            isLeft = yarnPxX < catCenterX.value,
            targetX = yarnPxX,
            targetY = yarnPxY,
            holdMs = 90L,
            reachStiffness = 900f,
            impactStartAlpha = 0.85f,
        )
    }

    // Always retract both paws cleanly when paw batting is disabled or the keyboard closes
    LaunchedEffect(batKeysEnabled, isWindowShown) {
        if (!batKeysEnabled || !isWindowShown) {
            pawJobs[0]?.cancel()
            pawJobs[1]?.cancel()
            coroutineScope {
                launch { leftReach.animateTo(0f, tween(140)) }
                launch { rightReach.animateTo(0f, tween(140)) }
                launch { leftImpact.snapTo(0f) }
                launch { rightImpact.snapTo(0f) }
            }
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val leftCurrent = Offset(
            x = leftShoulder.x + (leftTargetX.value - leftShoulder.x) * leftReach.value,
            y = leftShoulder.y + (leftTargetY.value - leftShoulder.y) * leftReach.value,
        )
        val rightCurrent = Offset(
            x = rightShoulder.x + (rightTargetX.value - rightShoulder.x) * rightReach.value,
            y = rightShoulder.y + (rightTargetY.value - rightShoulder.y) * rightReach.value,
        )

        drawKittenPaw(
            shoulderOffset = leftShoulder,
            pawCenter = leftCurrent,
            unitPx = unitPx,
            palette = palette,
            reachProgress = leftReach.value,
            impactAlpha = leftImpact.value,
        )
        drawKittenPaw(
            shoulderOffset = rightShoulder,
            pawCenter = rightCurrent,
            unitPx = unitPx,
            palette = palette,
            reachProgress = rightReach.value,
            impactAlpha = rightImpact.value,
        )
    }
}
