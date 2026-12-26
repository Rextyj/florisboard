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
import androidx.compose.ui.geometry.Rect
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class CatPetControllerTest : FunSpec({
    test("maps normalized key coordinates to exact root pixel center") {
        val controller = CatPetController()
        controller.updateKeyboardBoundsInRoot(Rect(left = 40f, top = 1200f, right = 1040f, bottom = 1800f))

        controller.onKeyDown(normalizedX = 0.25f, normalizedY = 0.5f, timestampMs = 1000L)

        val tap = controller.lastKeyTap.value!!
        tap.seq shouldBe 1L
        tap.targetRootOffset shouldBe Offset(290f, 1500f)
        tap.pawSide shouldBe CatPawSide.LEFT
    }

    test("selects closer paw for edges and alternates during rapid center typing") {
        val controller = CatPetController()
        controller.updateKeyboardBoundsInRoot(Rect(0f, 1000f, 1000f, 1500f))

        controller.onKeyDown(normalizedX = 0.85f, normalizedY = 0.2f, timestampMs = 1000L)
        controller.lastKeyTap.value!!.pawSide shouldBe CatPawSide.RIGHT

        controller.onKeyDown(normalizedX = 0.50f, normalizedY = 0.5f, timestampMs = 1120L)
        controller.lastKeyTap.value!!.pawSide shouldBe CatPawSide.LEFT

        controller.onKeyDown(normalizedX = 0.50f, normalizedY = 0.5f, timestampMs = 1240L)
        controller.lastKeyTap.value!!.pawSide shouldBe CatPawSide.RIGHT
    }

    test("petting and yarn interactions update state cleanly") {
        val controller = CatPetController()

        controller.onPetKitten()
        controller.interaction.value.petSeq shouldBe 1L

        controller.onToggleToy()
        controller.interaction.value.toyDeployed shouldBe false

        controller.onPlayWithYarn()
        controller.interaction.value.toyDeployed shouldBe true
        controller.interaction.value.yarnBatSeq shouldBe 1L
        controller.interaction.value.yarnTargetNormalizedX shouldBe 0.24f

        controller.onPlayWithYarn()
        controller.interaction.value.yarnTargetNormalizedX shouldBe 0.78f
    }
})
