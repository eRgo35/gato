package com.c2yz.gato.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.c2yz.gato.Settings
import com.c2yz.gato.cat.Act
import com.c2yz.gato.cat.Home
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Screenshots of every screen (to look at, in build/shots) and a few taps through them. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xhdpi")
class ScreensTest {
    @get:Rule
    val compose = createComposeRule()

    private val named = Settings(name = "Miso", onboarded = true)

    private fun shot(name: String, content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        compose.setContent(content)
        compose.mainClock.advanceTimeBy(400)
        compose.onRoot().captureRoboImage("build/shots/$name.png")
    }

    private fun SemanticsNodeInteractionsProvider.sees(text: String) = onNodeWithText(text).assertExists()

    @Test fun home() = shot("home") { HomeScreen(named, {}) }

    @Test fun homeNight() = shot("home_night") { HomeScreen(named, {}, Home(night = true)) }

    @Test fun homePlay() = shot("home_play") { HomeScreen(named, {}, Home().press(Act.PLAY)) }

    @Test @Config(qualifiers = "pl-w390dp-h844dp-xhdpi")
    fun homePolish() = shot("home_pl") { HomeScreen(named.copy(name = "Łatka"), {}) }

    @Test @Config(fontScale = 1.3f)
    fun homeLargeText() = shot("home_font130") { HomeScreen(named, {}) }

    @Test @Config(qualifiers = "w320dp-h640dp-xhdpi")
    fun homeSmallPhone() = shot("home_small") { HomeScreen(named, {}) }

    @Test fun onboarding() = shot("onboarding") { OnboardingScreen(Settings(), {}, {}, {}) }

    @Test fun settings() = shot("settings") { SettingsScreen(named, {}, {}, {}) }

    @Test @Config(qualifiers = "pl-w360dp-h780dp-xhdpi", fontScale = 1.3f)
    fun onboardingPolishLargeText() = shot("onboarding_pl_font130") { OnboardingScreen(Settings(), {}, {}, {}) }

    @Test @Config(qualifiers = "pl-w320dp-h640dp-xhdpi")
    fun homeSmallPolish() = shot("home_small_pl") { HomeScreen(named, {}) }

    @Test fun feedShowsItsHint() {
        shot("home_feed") { HomeScreen(named, {}) }
        compose.onNodeWithText("FEED").performClick()
        compose.mainClock.advanceTimeBy(300)
        compose.sees("Fish today. It eats for a few seconds.")
        compose.onRoot().captureRoboImage("build/shots/home_feed.png")
    }
}
