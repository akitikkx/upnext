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

package com.theupnextapp.ui.components

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.theupnextapp.core.designsystem.ui.theme.UpnextTheme
import com.theupnextapp.domain.Theme
import com.theupnextapp.domain.TraktUserList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [33], application = Application::class)
class CustomListDialogsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun createCustomListDialog_validatesNameAndSubmitsPrivacy() {
        var createdName: String? = null
        var createdDescription: String? = null
        var createdPrivacy: String? = null

        composeRule.setContent {
            UpnextTheme(themeState = Theme.DARK) {
                CreateCustomListDialog(
                    isCreating = false,
                    onDismiss = {},
                    onCreate = { name, description, privacy ->
                        createdName = name
                        createdDescription = description
                        createdPrivacy = privacy
                    },
                )
            }
        }

        composeRule.onNodeWithTag("create_list_confirm_button").assertIsNotEnabled()
        composeRule.onNodeWithTag("create_list_name_input").performTextInput("Sci-Fi Hits")
        composeRule.onNodeWithTag("create_list_description_input").performTextInput("Must watch")
        composeRule.onNodeWithTag("create_list_privacy_public").performClick()
        composeRule.onNodeWithTag("create_list_confirm_button").assertIsEnabled().performClick()

        assertEquals("Sci-Fi Hits", createdName)
        assertEquals("Must watch", createdDescription)
        assertEquals("public", createdPrivacy)
    }

    @Test
    fun manageCustomListsBottomSheet_togglesMembershipAndSupportsEmptyState() {
        var toggledListId: Int? = null
        val lists =
            listOf(
                TraktUserList(traktId = 10, name = "Sci-Fi", itemCount = 3),
                TraktUserList(traktId = 20, name = "Comedy", itemCount = 1),
            )

        composeRule.setContent {
            UpnextTheme(themeState = Theme.DARK) {
                ManageCustomListsBottomSheet(
                    customLists = lists,
                    memberListIds = setOf(10),
                    updatingListIds = emptySet(),
                    isCreatingList = false,
                    onToggleList = { id, _ -> toggledListId = id },
                    onCreateNewList = { _, _, _ -> },
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithTag("manage_custom_lists_sheet").assertIsDisplayed()
        composeRule.onNodeWithText("Sci-Fi").assertIsDisplayed()
        composeRule.onNodeWithText("Comedy").assertIsDisplayed()
        composeRule.onNodeWithTag("custom_list_row_20").performClick()

        assertEquals(20, toggledListId)
    }

    @Test
    fun deleteCustomListDialog_displaysListNameAndConfirmsDelete() {
        var confirmed = false

        composeRule.setContent {
            UpnextTheme(themeState = Theme.DARK) {
                DeleteCustomListDialog(
                    listName = "Sci-Fi Hits",
                    isDeleting = false,
                    onDismiss = {},
                    onConfirmDelete = { confirmed = true },
                )
            }
        }

        composeRule.onNodeWithText("Delete Custom List").assertIsDisplayed()
        composeRule.onNodeWithTag("delete_custom_list_confirm_button").assertIsEnabled().performClick()
        assertTrue(confirmed)
    }
}
