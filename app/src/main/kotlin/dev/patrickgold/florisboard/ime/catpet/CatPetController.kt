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

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicLong

/**
 * Provides the [CatPetController] instance within the IME composition tree, if available.
 */
val LocalCatPetController = staticCompositionLocalOf<CatPetController?> { null }

enum class CatPawSide {
    LEFT,
    RIGHT,
}

/**
 * Describes a single key tap for the keyboard kitten to react to.
 *
 * @property seq Monotonically increasing identifier so repeated taps on the same key animate fresh bats.
 * @property normalizedX Horizontal key center in `[0f, 1f]` within the active key grid.
 * @property normalizedY Vertical key center in `[0f, 1f]` within the active key grid.
 * @property targetRootOffset Key center in root IME window pixel coordinates.
 * @property pawSide Which paw should reach down to bat this key.
 * @property timestampMs Monotonic timestamp in milliseconds.
 */
data class CatKeyTapEvent(
    val seq: Long,
    val normalizedX: Float,
    val normalizedY: Float,
    val targetRootOffset: Offset,
    val pawSide: CatPawSide,
    val timestampMs: Long,
)

/**
 * Describes an interactive event when the user pets the cat or plays with its yarn ball toy.
 */
data class CatInteractionState(
    val petSeq: Long = 0L,
    val yarnBatSeq: Long = 0L,
    val yarnTargetNormalizedX: Float = 0.78f,
    val toyDeployed: Boolean = true,
)

/**
 * Lightweight, pure state coordinator bridging FlorisBoard's touch input and the animated kitten overlay.
 */
class CatPetController {
    private val tapSeqGen = AtomicLong(0L)
    private var lastPawSide: CatPawSide = CatPawSide.RIGHT
    private var lastTapTimestampMs: Long = 0L

    private val _keyboardBoundsInRoot = MutableStateFlow(Rect.Zero)
    val keyboardBoundsInRoot: StateFlow<Rect> = _keyboardBoundsInRoot.asStateFlow()

    private val _lastKeyTap = MutableStateFlow<CatKeyTapEvent?>(null)
    val lastKeyTap: StateFlow<CatKeyTapEvent?> = _lastKeyTap.asStateFlow()

    private val _interaction = MutableStateFlow(CatInteractionState())
    val interaction: StateFlow<CatInteractionState> = _interaction.asStateFlow()

    fun updateKeyboardBoundsInRoot(bounds: Rect) {
        if (!bounds.isEmpty && bounds != _keyboardBoundsInRoot.value) {
            _keyboardBoundsInRoot.value = bounds
        }
    }

    /**
     * Records a key press at normalized coordinates `[0f, 1f]` inside the keyboard grid.
     */
    fun onKeyDown(
        normalizedX: Float,
        normalizedY: Float,
        timestampMs: Long = System.currentTimeMillis(),
    ) {
        val clampedX = normalizedX.coerceIn(0f, 1f)
        val clampedY = normalizedY.coerceIn(0f, 1f)
        val bounds = _keyboardBoundsInRoot.value
        val targetOffset = if (!bounds.isEmpty) {
            Offset(
                x = bounds.left + clampedX * bounds.width,
                y = bounds.top + clampedY * bounds.height,
            )
        } else {
            Offset.Zero
        }

        // Pick the paw closest to the key, alternating smoothly during fast typing near the center.
        val isRapidTap = (timestampMs - lastTapTimestampMs) in 1L..260L
        val pawSide = when {
            clampedX < 0.38f -> CatPawSide.LEFT
            clampedX > 0.62f -> CatPawSide.RIGHT
            isRapidTap -> if (lastPawSide == CatPawSide.LEFT) CatPawSide.RIGHT else CatPawSide.LEFT
            clampedX < 0.5f -> CatPawSide.LEFT
            else -> CatPawSide.RIGHT
        }
        lastPawSide = pawSide
        lastTapTimestampMs = timestampMs

        _lastKeyTap.value = CatKeyTapEvent(
            seq = tapSeqGen.incrementAndGet(),
            normalizedX = clampedX,
            normalizedY = clampedY,
            targetRootOffset = targetOffset,
            pawSide = pawSide,
            timestampMs = timestampMs,
        )
    }

    /**
     * Triggered when the user taps the peeking kitten's head.
     */
    fun onPetKitten() {
        _interaction.update { it.copy(petSeq = it.petSeq + 1L) }
    }

    /**
     * Triggered when the user pulls down on the kitten to deploy or tuck away the yarn ball toy.
     */
    fun onToggleToy() {
        _interaction.update { state ->
            val nextDeployed = !state.toyDeployed
            state.copy(
                toyDeployed = nextDeployed,
                petSeq = state.petSeq + 1L,
            )
        }
    }

    /**
     * Triggered when the user taps or flicks the yarn ball toy.
     */
    fun onPlayWithYarn(nextNormalizedX: Float? = null) {
        _interaction.update { state ->
            val targetX = nextNormalizedX?.coerceIn(0.16f, 0.86f) ?: run {
                // Bounce yarn playfully between left-ish and right-ish perch spots
                if (state.yarnTargetNormalizedX > 0.5f) 0.24f else 0.78f
            }
            state.copy(
                toyDeployed = true,
                yarnBatSeq = state.yarnBatSeq + 1L,
                yarnTargetNormalizedX = targetX,
            )
        }
    }
}
