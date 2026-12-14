package com.theupnextapp.ui.showSeasonEpisodes

import android.app.Application
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.theupnextapp.core.designsystem.ui.theme.LocalHideSpoilers
import com.theupnextapp.domain.ShowSeasonEpisode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

@ExperimentalMaterial3Api
@RunWith(AndroidJUnit4::class)
@Config(sdk = [33], application = Application::class) // Bypass UpnextApplication to avoid Firebase init issues
class ShowSeasonEpisodesScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun showSeasonEpisodes_unauthorizedUser_checkmarkHidden() {
        ShadowLog.stream = System.out // Enable logging

        val episodes =
            listOf(
                ShowSeasonEpisode(
                    id = 1,
                    number = 1,
                    season = 1,
                    name = "Pilot",
                    isWatched = false,
                    originalImageUrl = "",
                    mediumImageUrl = "",
                    summary = "Summary",
                    airstamp = "2023-01-01T20:00:00.000Z",
                    runtime = 60,
                    type = "scripted",
                    airdate = "2023-01-01",
                    airtime = "20:00",
                    imdbID = "tt1234567",
                ),
            )

        composeTestRule.setContent {
            ShowSeasonEpisodes(
                seasonNumber = 1,
                list = episodes,
                isAuthorizedOnTrakt = false,
            )
        }

        // Checkmark for "Mark as watched" should NOT be displayed
        composeTestRule.onNodeWithContentDescription("Mark as watched").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Mark as unwatched").assertDoesNotExist()
    }

    @Test
    fun showSeasonEpisodes_authorizedUser_checkmarkVisible() {
        val episodes =
            listOf(
                ShowSeasonEpisode(
                    id = 1,
                    number = 1,
                    season = 1,
                    name = "Pilot",
                    isWatched = false,
                    originalImageUrl = "",
                    mediumImageUrl = "",
                    summary = "Summary",
                    airstamp = "2023-01-01T20:00:00.000Z",
                    runtime = 60,
                    type = "scripted",
                    airdate = "2023-01-01",
                    airtime = "20:00",
                    imdbID = "tt1234567",
                ),
            )

        composeTestRule.setContent {
            ShowSeasonEpisodes(
                seasonNumber = 1,
                list = episodes,
                isAuthorizedOnTrakt = true,
            )
        }

        // Checkmark for "Mark as watched" SHOULD be displayed (because isWatched is false)
        composeTestRule.onNodeWithContentDescription("Mark as watched").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun showSeasonEpisodes_authorizedUser_clickToggleWatched_callsCallback() {
        val episode =
            ShowSeasonEpisode(
                id = 1,
                number = 1,
                season = 1,
                name = "Pilot",
                isWatched = false,
                originalImageUrl = "",
                mediumImageUrl = "",
                summary = "Summary",
                airstamp = "2023-01-01T20:00:00.000Z",
                runtime = 60,
                type = "scripted",
                airdate = "2023-01-01",
                airtime = "20:00",
                imdbID = "tt1234567",
            )
        var toggledEpisode: ShowSeasonEpisode? = null

        composeTestRule.setContent {
            ShowSeasonEpisodes(
                seasonNumber = 1,
                list = listOf(episode),
                isAuthorizedOnTrakt = true,
                onToggleWatched = { toggledEpisode = it },
            )
        }

        composeTestRule.onNodeWithContentDescription("Mark as watched").performScrollTo().performClick()
        assertEquals(episode, toggledEpisode)
    }

    @Test
    fun showSeasonEpisodes_authorizedUser_clickWatchedEpisode_callsCallbackWithWatchedEpisode() {
        val watchedEpisode =
            ShowSeasonEpisode(
                id = 1,
                number = 1,
                season = 1,
                name = "Pilot",
                isWatched = true,
                originalImageUrl = "",
                mediumImageUrl = "",
                summary = "Summary",
                airstamp = "2023-01-01T20:00:00.000Z",
                runtime = 60,
                type = "scripted",
                airdate = "2023-01-01",
                airtime = "20:00",
                imdbID = "tt1234567",
            )
        var toggledEpisode: ShowSeasonEpisode? = null

        composeTestRule.setContent {
            ShowSeasonEpisodes(
                seasonNumber = 1,
                list = listOf(watchedEpisode),
                isAuthorizedOnTrakt = true,
                onToggleWatched = { toggledEpisode = it },
            )
        }

        composeTestRule.onNodeWithContentDescription("Mark as unwatched").performScrollTo().performClick()
        assertEquals(watchedEpisode, toggledEpisode)
    }

    @Test
    fun showSeasonEpisodes_authorizedUser_batchMarkSeasonWatched_callsCallback() {
        val episode =
            ShowSeasonEpisode(
                id = 1,
                number = 1,
                season = 1,
                name = "Pilot",
                isWatched = false,
                originalImageUrl = "",
                mediumImageUrl = "",
                summary = "Summary",
                airstamp = "2023-01-01T20:00:00.000Z",
                runtime = 60,
                type = "scripted",
                airdate = "2023-01-01",
                airtime = "20:00",
                imdbID = "tt1234567",
            )
        var markSeasonWatchedCalled = false

        composeTestRule.setContent {
            ShowSeasonEpisodes(
                seasonNumber = 1,
                list = listOf(episode),
                isAuthorizedOnTrakt = true,
                onMarkSeasonWatched = { markSeasonWatchedCalled = true },
            )
        }

        composeTestRule.onNodeWithText("Mark Season Watched").performScrollTo().performClick()
        assertTrue(markSeasonWatchedCalled)
    }

    @Test
    fun showSeasonEpisodes_authorizedUser_batchMarkSeasonUnwatched_callsCallback() {
        val episode =
            ShowSeasonEpisode(
                id = 1,
                number = 1,
                season = 1,
                name = "Pilot",
                isWatched = true,
                originalImageUrl = "",
                mediumImageUrl = "",
                summary = "Summary",
                airstamp = "2023-01-01T20:00:00.000Z",
                runtime = 60,
                type = "scripted",
                airdate = "2023-01-01",
                airtime = "20:00",
                imdbID = "tt1234567",
            )
        var markSeasonUnwatchedCalled = false

        composeTestRule.setContent {
            ShowSeasonEpisodes(
                seasonNumber = 1,
                list = listOf(episode),
                isAuthorizedOnTrakt = true,
                onMarkSeasonUnwatched = { markSeasonUnwatchedCalled = true },
            )
        }

        composeTestRule.onNodeWithText("Mark Season Unwatched").performScrollTo().performClick()
        assertTrue(markSeasonUnwatchedCalled)
    }

    @Test
    fun showSeasonEpisodes_hideSpoilersEnabled_guestUser_masksSummaryUntilTapped() {
        val episode =
            ShowSeasonEpisode(
                id = 1,
                number = 1,
                season = 1,
                name = "Pilot",
                isWatched = false,
                originalImageUrl = "",
                mediumImageUrl = "",
                summary = "Secret plot twist revealed",
                airstamp = "2023-01-01T20:00:00.000Z",
                runtime = 60,
                type = "scripted",
                airdate = "2023-01-01",
                airtime = "20:00",
                imdbID = "tt1234567",
            )

        composeTestRule.setContent {
            CompositionLocalProvider(LocalHideSpoilers provides true) {
                ShowSeasonEpisodes(
                    seasonNumber = 1,
                    list = listOf(episode),
                    isAuthorizedOnTrakt = false,
                )
            }
        }

        composeTestRule.onNodeWithText("Secret plot twist revealed").assertDoesNotExist()
        composeTestRule.onNodeWithTag("episode_spoiler_reveal_1").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.onNodeWithText("Secret plot twist revealed").assertIsDisplayed()
    }

    @Test
    fun showSeasonEpisodes_hideSpoilersEnabled_watchedEpisode_showsSummaryImmediately() {
        val watchedEpisode =
            ShowSeasonEpisode(
                id = 1,
                number = 1,
                season = 1,
                name = "Pilot",
                isWatched = true,
                originalImageUrl = "",
                mediumImageUrl = "",
                summary = "Already watched plot twist",
                airstamp = "2023-01-01T20:00:00.000Z",
                runtime = 60,
                type = "scripted",
                airdate = "2023-01-01",
                airtime = "20:00",
                imdbID = "tt1234567",
            )

        composeTestRule.setContent {
            CompositionLocalProvider(LocalHideSpoilers provides true) {
                ShowSeasonEpisodes(
                    seasonNumber = 1,
                    list = listOf(watchedEpisode),
                    isAuthorizedOnTrakt = true,
                )
            }
        }

        composeTestRule.onNodeWithTag("episode_spoiler_reveal_1").assertDoesNotExist()
        composeTestRule.onNodeWithText("Already watched plot twist").performScrollTo().assertIsDisplayed()
    }
}
