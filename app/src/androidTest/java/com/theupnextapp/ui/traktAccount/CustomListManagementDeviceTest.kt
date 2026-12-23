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

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.theupnextapp.core.designsystem.ui.theme.UpnextTheme
import com.theupnextapp.domain.Theme
import com.theupnextapp.domain.TraktAuthState
import com.theupnextapp.domain.TraktUserList
import com.theupnextapp.ui.components.CreateCustomListDialog
import com.theupnextapp.ui.showDetail.ShowDetailButtons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CustomListManagementDeviceTest {
    @get:Rule
    val composeRule = createComposeRule()

    @OptIn(
        ExperimentalMaterial3Api::class,
        ExperimentalMaterial3WindowSizeClassApi::class,
        ExperimentalFoundationApi::class,
    )
    @Test
    fun accountContent_displaysNewListChipEvenWithNoCustomLists() {
        var createClicked = false

        composeRule.setContent {
            UpnextTheme(themeState = Theme.DARK) {
                AccountContent(
                    traktAuthState = TraktAuthState.LoggedIn,
                    watchlistShowsList = emptyList(),
                    isWatchlistShowsEmpty = true,
                    isLoadingConnection = false,
                    isLoadingWatchlists = false,
                    isDisconnecting = false,
                    watchlistSearchQuery = "",
                    watchlistSortOption = WatchlistSortOption.ADDED,
                    watchlistLazyListState = rememberLazyListState(),
                    userCustomLists = emptyList(),
                    onCreateCustomListClick = { createClicked = true },
                    onSearchQueryChange = {},
                    onSortOptionChange = {},
                    onRefreshWatchlist = {},
                    onConnectToTraktClick = {},
                    onWatchlistClick = {},
                    onRemoveItem = {},
                    onLogoutClick = {},
                )
            }
        }

        composeRule.onNodeWithTag("create_custom_list_chip").assertIsDisplayed().performClick()
        assertTrue(createClicked)
    }

    @Test
    fun showDetailButtons_showsListsButtonWithCountWhenAuthorized() {
        var manageListsClicked = false

        composeRule.setContent {
            UpnextTheme(themeState = Theme.DARK) {
                ShowDetailButtons(
                    isAuthorizedOnTrakt = true,
                    isWatchlist = false,
                    isLoading = false,
                    customListCount = 2,
                    onSeasonsClick = {},
                    onWatchlistClick = {},
                    onManageListsClick = { manageListsClicked = true },
                    widthSizeClass = WindowWidthSizeClass.Expanded,
                )
            }
        }

        composeRule.onNodeWithText("Lists (2)").assertIsDisplayed()
        composeRule.onNodeWithTag("manage_custom_lists_button").assertIsDisplayed().performClick()
        assertTrue(manageListsClicked)
    }

    @Test
    fun createCustomListDialog_submitsNameAndPrivacyOnDevice() {
        var submittedName: String? = null
        var submittedPrivacy: String? = null

        composeRule.setContent {
            UpnextTheme(themeState = Theme.DARK) {
                CreateCustomListDialog(
                    onDismiss = {},
                    onCreate = { name, _, privacy ->
                        submittedName = name
                        submittedPrivacy = privacy
                    },
                )
            }
        }

        composeRule.onNodeWithTag("create_list_name_input").performTextInput("Cozy Mysteries")
        composeRule.onNodeWithTag("create_list_privacy_public").performClick()
        composeRule.onNodeWithTag("create_list_confirm_button").performClick()

        assertEquals("Cozy Mysteries", submittedName)
        assertEquals("public", submittedPrivacy)
    }

    @Test
    fun showDetailButtonsCompact_showsAllActionButtonsWithoutHorizontalScrolling() {
        var manageListsClicked = false

        composeRule.setContent {
            UpnextTheme(themeState = Theme.DARK) {
                ShowDetailButtons(
                    isAuthorizedOnTrakt = true,
                    isWatchlist = false,
                    isLoading = false,
                    customListCount = 1,
                    onSeasonsClick = {},
                    onWatchlistClick = {},
                    onManageListsClick = { manageListsClicked = true },
                    widthSizeClass = WindowWidthSizeClass.Compact,
                )
            }
        }

        composeRule.onNodeWithTag("rate_show_button").assertIsDisplayed()
        composeRule.onNodeWithTag("manage_custom_lists_button").assertIsDisplayed().performClick()
        assertTrue(manageListsClicked)
    }

    @OptIn(
        ExperimentalMaterial3Api::class,
        ExperimentalMaterial3WindowSizeClassApi::class,
        ExperimentalFoundationApi::class,
    )
    @Test
    fun accountContent_emptyCustomList_displaysDeleteActions() {
        var deletedList: TraktUserList? = null
        val emptyList = TraktUserList(traktId = 99, name = "Weekend Binge", itemCount = 0)

        composeRule.setContent {
            UpnextTheme(themeState = Theme.DARK) {
                AccountContent(
                    traktAuthState = TraktAuthState.LoggedIn,
                    watchlistShowsList = emptyList(),
                    isWatchlistShowsEmpty = true,
                    isLoadingConnection = false,
                    isLoadingWatchlists = false,
                    isDisconnecting = false,
                    watchlistSearchQuery = "",
                    watchlistSortOption = WatchlistSortOption.ADDED,
                    watchlistLazyListState = rememberLazyListState(),
                    userCustomLists = listOf(emptyList),
                    selectedListTraktId = 99,
                    onCreateCustomListClick = {},
                    onDeleteCustomListClick = { deletedList = it },
                    onSearchQueryChange = {},
                    onSortOptionChange = {},
                    onRefreshWatchlist = {},
                    onConnectToTraktClick = {},
                    onWatchlistClick = {},
                    onRemoveItem = {},
                    onLogoutClick = {},
                )
            }
        }

        composeRule.onNodeWithTag("delete_custom_list_button").assertIsDisplayed()
        composeRule.onNodeWithTag("empty_custom_list_delete_button").assertIsDisplayed().performClick()
        assertEquals(emptyList, deletedList)
    }
}
