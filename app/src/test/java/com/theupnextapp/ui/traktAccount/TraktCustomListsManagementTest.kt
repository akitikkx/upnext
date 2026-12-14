/*
 * MIT License
 *
 * Copyright (c) 2026 Ahmed Tikiwa
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and
 * associated documentation files (the "Software"), to deal in the Software without restriction,
 * including without limitation the rights to use, copy, modify, merge, publish, distribute,
 * sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or
 * substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING
 * BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND
 * NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM,
 * DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package com.theupnextapp.ui.traktAccount

import androidx.work.WorkManager
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.theupnextapp.CoroutineTestRule
import com.theupnextapp.common.utils.TraktAuthManager
import com.theupnextapp.domain.ShowDetailArg
import com.theupnextapp.domain.TraktAccessToken
import com.theupnextapp.domain.TraktUserList
import com.theupnextapp.repository.ShowDetailRepository
import com.theupnextapp.repository.fakes.FakeTraktRepository
import com.theupnextapp.ui.showDetail.ShowDetailViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

@ExperimentalCoroutinesApi
class TraktCustomListsManagementTest {
    @get:Rule
    val coroutineTestRule = CoroutineTestRule()

    private fun validToken(): TraktAccessToken {
        val nowSeconds = System.currentTimeMillis() / 1000L
        return TraktAccessToken(
            access_token = "valid_token",
            created_at = nowSeconds,
            expires_in = 86_400L,
            refresh_token = "refresh",
            scope = "public",
            token_type = "bearer",
        )
    }

    @Test
    fun `TraktAccountViewModel creates custom list selects it and removes items from selected list`() =
        runTest {
            val fakeTraktRepo = FakeTraktRepository()
            fakeTraktRepo.setAccessToken(validToken())
            fakeTraktRepo.createCustomListResult =
                Result.success(TraktUserList(traktId = 501, name = "Sci-Fi", itemCount = 0))

            val workManager: WorkManager = mock()
            val authManager: TraktAuthManager = mock()
            val viewModel = TraktAccountViewModel(fakeTraktRepo, workManager, authManager)
            advanceUntilIdle()

            viewModel.onCreateCustomList(name = "Sci-Fi", description = "Favorites", privacy = "private")
            advanceUntilIdle()

            assertEquals(501, viewModel.selectedListTraktId.value)
            assertFalse(viewModel.isCreatingCustomList.value)

            viewModel.onRemoveFromWatchlistClick(traktId = 88)
            advanceUntilIdle()

            assertEquals(listOf(501 to 88), fakeTraktRepo.removedCustomListCalls)
            assertEquals(0, fakeTraktRepo.removeFromWatchlistCallCount)

            viewModel.onSelectList(null)
            viewModel.onRemoveFromWatchlistClick(traktId = 99)
            advanceUntilIdle()

            assertEquals(1, fakeTraktRepo.removeFromWatchlistCallCount)
            assertEquals(99, fakeTraktRepo.lastRemovedTraktId)
        }

    @Test
    fun `ShowDetailViewModel toggles custom list membership and creates list with current show`() =
        runTest {
            val fakeTraktRepo = FakeTraktRepository()
            fakeTraktRepo.setAccessToken(validToken())
            fakeTraktRepo.setUserCustomLists(listOf(TraktUserList(traktId = 301, name = "Sci-Fi", itemCount = 1)))
            fakeTraktRepo.createCustomListResult =
                Result.success(TraktUserList(traktId = 302, name = "Top Picks", itemCount = 0))

            val showDetailRepo: ShowDetailRepository = mock()
            whenever(showDetailRepo.getShowSummary(any())).thenReturn(flowOf())
            val workManager: WorkManager = mock()
            whenever(workManager.getWorkInfosByTagFlow(any())).thenReturn(flowOf(emptyList()))
            val crashlytics: FirebaseCrashlytics = mock()
            val analytics: FirebaseAnalytics = mock()
            val authManager: TraktAuthManager = mock()

            val viewModel =
                ShowDetailViewModel(
                    showDetailRepository = showDetailRepo,
                    workManager = workManager,
                    traktRepository = fakeTraktRepo,
                    firebaseCrashlytics = crashlytics,
                    firebaseAnalytics = analytics,
                    traktAuthManager = authManager,
                )

            val collectJob =
                launch(UnconfinedTestDispatcher(testScheduler)) {
                    viewModel.customListIdsContainingShow.collect {}
                }

            viewModel.selectedShow(
                ShowDetailArg(
                    showId = "10",
                    showTitle = "Severance",
                    showImageUrl = null,
                    showBackgroundUrl = null,
                    imdbID = "tt11280740",
                    isAuthorizedOnTrakt = true,
                    showTraktId = 42,
                ),
            )
            advanceUntilIdle()

            // Toggle ON -> adds show 42 to list 301
            viewModel.onToggleShowInCustomList(listTraktId = 301, listName = "Sci-Fi")
            advanceUntilIdle()
            assertTrue(fakeTraktRepo.addedCustomListCalls.contains(301 to 42))
            assertTrue(viewModel.customListIdsContainingShow.value.contains(301))

            // Toggle OFF -> removes show 42 from list 301
            viewModel.onToggleShowInCustomList(listTraktId = 301, listName = "Sci-Fi")
            advanceUntilIdle()
            assertTrue(fakeTraktRepo.removedCustomListCalls.contains(301 to 42))
            assertFalse(viewModel.customListIdsContainingShow.value.contains(301))

            // Create new list and immediately add show 42
            viewModel.onCreateCustomListAndAddShow(name = "Top Picks", description = null, privacy = "public")
            advanceUntilIdle()
            assertTrue(fakeTraktRepo.addedCustomListCalls.contains(302 to 42))
            assertTrue(viewModel.customListIdsContainingShow.value.contains(302))

            collectJob.cancel()
        }
}
