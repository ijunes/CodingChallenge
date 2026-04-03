package com.example.codingchallenge.characters.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.example.codingchallenge.api.model.Character
import com.example.codingchallenge.api.model.Location
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class)
class CharacterCardTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val defaultCharacter = Character(
        id = 1,
        name = "Rick Sanchez",
        status = "Alive",
        species = "Human",
        type = "",
        gender = "Male",
        origin = Location("Earth (C-137)", ""),
        location = Location("Citadel of Ricks", ""),
        image = "",
        episode = emptyList(),
        url = "",
        created = "2017-11-04T18:48:46.250Z"
    )

    @Test
    fun characterCard_default() {
        composeTestRule.setContent {
            MaterialTheme {
                CharacterCard(
                    character = defaultCharacter,
                    onClick = {}
                )
            }
        }
        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun characterCard_longName() {
        val character = defaultCharacter.copy(
            id = 2,
            name = "Dr. Wong Interdimensional Therapist of the Galaxy"
        )
        composeTestRule.setContent {
            MaterialTheme {
                CharacterCard(
                    character = character,
                    onClick = {}
                )
            }
        }
        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun characterCard_imageError() {
        composeTestRule.setContent {
            MaterialTheme {
                CharacterCard(
                    character = defaultCharacter.copy(id = 3),
                    onClick = {}
                )
            }
        }
        // Advance past the initial error detection so the surfaceVariant overlay is visible
        composeTestRule.mainClock.advanceTimeBy(500)
        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun characterCard_darkTheme() {
        composeTestRule.setContent {
            MaterialTheme(colorScheme = androidx.compose.material3.darkColorScheme()) {
                CharacterCard(
                    character = defaultCharacter.copy(id = 4),
                    onClick = {}
                )
            }
        }
        composeTestRule.onRoot().captureRoboImage()
    }
}
