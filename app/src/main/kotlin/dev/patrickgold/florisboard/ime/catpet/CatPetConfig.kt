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

import androidx.compose.ui.graphics.Color

/**
 * Available coat styles for the peeking keyboard kitten companion.
 */
enum class CatCoatStyle {
    SOOT,
    MOCHI,
    TABBY,
    TUXEDO,
    CALICO,
}

/**
 * Color palette used to draw a kitten coat and its accompanying yarn toy.
 */
data class CatPalette(
    val furPrimary: Color,
    val furSecondary: Color,
    val furAccent: Color,
    val outline: Color,
    val earInner: Color,
    val eyeIris: Color,
    val eyePupil: Color,
    val noseAndPads: Color,
    val cheekBlush: Color,
    val pawTip: Color,
    val yarnPrimary: Color,
    val yarnHighlight: Color,
    val hasStripes: Boolean = false,
    val hasCalicoPatches: Boolean = false,
    val hasTuxedoMuzzle: Boolean = false,
)

fun CatCoatStyle.toPalette(): CatPalette = when (this) {
    CatCoatStyle.SOOT -> CatPalette(
        furPrimary = Color(0xFF2B2A33),
        furSecondary = Color(0xFF3E3C49),
        furAccent = Color(0xFF1D1C24),
        outline = Color(0xFF14131A),
        earInner = Color(0xFFF39BB5),
        eyeIris = Color(0xFFF5B942),
        eyePupil = Color(0xFF1A1512),
        noseAndPads = Color(0xFFF48FB1),
        cheekBlush = Color(0xFFFF8BA7),
        pawTip = Color(0xFF2B2A33),
        yarnPrimary = Color(0xFFFF6B9D),
        yarnHighlight = Color(0xFFFFA5C3),
    )

    CatCoatStyle.MOCHI -> CatPalette(
        furPrimary = Color(0xFFFFF8F0),
        furSecondary = Color(0xFFF5E6D3),
        furAccent = Color(0xFFE7D3BC),
        outline = Color(0xFF6B5B50),
        earInner = Color(0xFFFFB3C6),
        eyeIris = Color(0xFF5CA4E6),
        eyePupil = Color(0xFF1E293B),
        noseAndPads = Color(0xFFFF9EB5),
        cheekBlush = Color(0xFFFF9EBB),
        pawTip = Color(0xFFFFF8F0),
        yarnPrimary = Color(0xFF7CC6FE),
        yarnHighlight = Color(0xFFB8E1FF),
    )

    CatCoatStyle.TABBY -> CatPalette(
        furPrimary = Color(0xFFF4A259),
        furSecondary = Color(0xFFFFE5C2),
        furAccent = Color(0xFFC86D2A),
        outline = Color(0xFF5E3316),
        earInner = Color(0xFFFFB5B5),
        eyeIris = Color(0xFF56B870),
        eyePupil = Color(0xFF1A241B),
        noseAndPads = Color(0xFFF28B95),
        cheekBlush = Color(0xFFFF8C8C),
        pawTip = Color(0xFFFFE5C2),
        yarnPrimary = Color(0xFF4ECDC4),
        yarnHighlight = Color(0xFF9CECE6),
        hasStripes = true,
    )

    CatCoatStyle.TUXEDO -> CatPalette(
        furPrimary = Color(0xFF242731),
        furSecondary = Color(0xFFFAF9F6),
        furAccent = Color(0xFF393E4F),
        outline = Color(0xFF111319),
        earInner = Color(0xFFF29BB3),
        eyeIris = Color(0xFF66D19E),
        eyePupil = Color(0xFF121C16),
        noseAndPads = Color(0xFFF48FB1),
        cheekBlush = Color(0xFFFF94B2),
        pawTip = Color(0xFFFAF9F6),
        yarnPrimary = Color(0xFFFFC857),
        yarnHighlight = Color(0xFFFFE3A3),
        hasTuxedoMuzzle = true,
    )

    CatCoatStyle.CALICO -> CatPalette(
        furPrimary = Color(0xFFFFFBF4),
        furSecondary = Color(0xFFF1994E),
        furAccent = Color(0xFF4B3832),
        outline = Color(0xFF3B2B26),
        earInner = Color(0xFFFFB2C4),
        eyeIris = Color(0xFFE9A83B),
        eyePupil = Color(0xFF1F1610),
        noseAndPads = Color(0xFFFF99B0),
        cheekBlush = Color(0xFFFF93AD),
        pawTip = Color(0xFFFFFBF4),
        yarnPrimary = Color(0xFFB388EB),
        yarnHighlight = Color(0xFFD8C2F8),
        hasCalicoPatches = true,
    )
}
