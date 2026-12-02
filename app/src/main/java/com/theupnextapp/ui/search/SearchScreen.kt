/*
 * MIT License
 *
 * Copyright (c) 2022 Ahmed Tikiwa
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

package com.theupnextapp.ui.search

import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theupnextapp.R
import com.theupnextapp.core.designsystem.ui.modifiers.bounceClick
import com.theupnextapp.core.designsystem.ui.widgets.SearchListCard
import com.theupnextapp.domain.RecentSearch
import com.theupnextapp.domain.ShowSearch
import com.theupnextapp.navigation.Destinations
import com.theupnextapp.ui.animation.SharedTransitionKeys
import com.theupnextapp.ui.animation.sharedBoundsIfAvailable
import com.theupnextapp.ui.components.EmptyState

@ExperimentalMaterial3WindowSizeClassApi
@ExperimentalMaterial3Api
@ExperimentalComposeUiApi
@Composable
fun SearchScreen(
    viewModel: SearchViewModel = hiltViewModel(),
    onNavigate: (Destinations) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val searchResultsList = viewModel.searchResponse.collectAsStateWithLifecycle()

    val isLoading = viewModel.isLoading.collectAsStateWithLifecycle()

    val recentSearches = viewModel.recentSearches.collectAsStateWithLifecycle()

    val keyboardController = LocalSoftwareKeyboardController.current

    ReportDrawnWhen {
        !searchResultsList.value.isNullOrEmpty() ||
            !recentSearches.value.isNullOrEmpty() ||
            isLoading.value == false
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .padding(
                        top = contentPadding.calculateTopPadding(),
                        start = 8.dp,
                        end = 8.dp
                    ),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                SearchArea(
                    searchResultsList = searchResultsList.value,
                    recentSearches = recentSearches.value,
                    contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding()),
                    onResultClick = {
                        keyboardController?.hide()
                        it.name?.let { name ->
                            viewModel.onQuerySaved(name)
                        }
                        onNavigate(
                            Destinations.ShowDetail(
                                source = "search",
                                showId = it.id.toString(),
                                showTitle = it.name,
                                showImageUrl = it.originalImageUrl,
                                showBackgroundUrl = it.mediumImageUrl,
                                imdbID = null,
                                isAuthorizedOnTrakt = null,
                                showTraktId = null,
                            ),
                        )
                    },
                    onRecentSearchClick = {
                        keyboardController?.hide()
                        viewModel.onQueryTextSubmit(it)
                    },
                    onTextSubmit = {
                        viewModel.onQueryTextSubmit(it)
                    },
                    onClearRecentSearches = {
                        viewModel.onClearRecentSearches()
                    },
                )

                if (isLoading.value == true) {
                    LinearProgressIndicator(
                        modifier =
                            Modifier
                                .padding(8.dp)
                                .fillMaxWidth(),
                    )
                }
            }
        }
        }
    }
}

@ExperimentalComposeUiApi
@ExperimentalMaterial3Api
@Composable
fun SearchArea(
    searchResultsList: List<ShowSearch>?,
    recentSearches: List<RecentSearch>?,
    onTextSubmit: (query: String) -> Unit,
    onResultClick: (item: ShowSearch) -> Unit,
    onRecentSearchClick: (query: String) -> Unit,
    onClearRecentSearches: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val searchQueryState = rememberSaveable { mutableStateOf("") }

    Column(modifier = Modifier.padding(top = 8.dp).fillMaxWidth()) {
        SearchInputField(
            inputLabel = stringResource(id = R.string.search_input_hint),
            valueState = searchQueryState,
            onValueChange = {
                onTextSubmit(searchQueryState.value.trim())
            },
        )

        if (!searchResultsList.isNullOrEmpty()) {
            SearchResultsList(list = searchResultsList, contentPadding = contentPadding) {
                onResultClick(it)
            }
        } else if (!recentSearches.isNullOrEmpty() && searchQueryState.value.trim().isEmpty()) {
            RecentSearchesList(
                list = recentSearches,
                onRecentSearchClick = onRecentSearchClick,
                onClearRecentSearches = onClearRecentSearches,
                contentPadding = contentPadding,
            )
        } else if (searchResultsList?.isEmpty() == true && searchQueryState.value.trim().isNotEmpty()) {
            EmptyState(
                icon = Icons.Default.Search,
                title = stringResource(id = R.string.search_empty_title),
                message = stringResource(id = R.string.search_empty_message),
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

// Removed old SearchForm block as it was flattened into SearchArea

@ExperimentalMaterial3Api
@Composable
fun SearchInputField(
    modifier: Modifier = Modifier,
    inputLabel: String,
    valueState: MutableState<String>,
    onValueChange: (value: String) -> Unit,
) {
    val haptic = LocalHapticFeedback.current

    OutlinedTextField(
        value = valueState.value,
        onValueChange = {
            valueState.value = it
            onValueChange(valueState.value)
        },
        label = { Text(inputLabel) },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        trailingIcon = {
            if (valueState.value.isNotEmpty()) {
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        valueState.value = ""
                        onValueChange("")
                    },
                    modifier = Modifier.testTag("search_clear_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = stringResource(id = R.string.search_clear_query_description),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        singleLine = true,
        shape = CircleShape,
        modifier =
            modifier
                .padding(8.dp)
                .fillMaxWidth()
                .testTag("search_input"),
    )
}

@ExperimentalMaterial3Api
@Composable
fun SearchResultsList(
    list: List<ShowSearch>,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onClick: (item: ShowSearch) -> Unit,
) {
    LazyColumn(
        contentPadding = contentPadding,
        modifier = Modifier.imePadding(),
    ) {
        items(
            items = list,
            key = { it.id },
        ) { result ->
            SearchListCard(
                item = result,
                modifier =
                    Modifier
                        .animateItem()
                        .testTag("search_result_card"),
                imageModifier =
                    Modifier.sharedBoundsIfAvailable(
                        key = SharedTransitionKeys.showHero(
                            showId = result.id.toString(),
                            source = "search",
                        ),
                        clipShape = MaterialTheme.shapes.large,
                    ),
            ) {
                onClick(result)
            }
        }
    }
}

@ExperimentalMaterial3Api
@Composable
fun RecentSearchesList(
    list: List<RecentSearch>,
    onRecentSearchClick: (query: String) -> Unit,
    onClearRecentSearches: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val haptic = LocalHapticFeedback.current

    Column(modifier = Modifier.imePadding()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(id = R.string.search_recent_searches),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            TextButton(
                onClick = onClearRecentSearches,
                modifier =
                    Modifier
                        .bounceClick(onClick = onClearRecentSearches)
                        .testTag("search_clear_recent_button"),
            ) {
                Text(
                    text = stringResource(id = R.string.search_clear_recent),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
        LazyColumn(contentPadding = contentPadding) {
            items(
                items = list,
                key = { it.id },
            ) { recentSearch ->
                ListItem(
                    headlineContent = { Text(recentSearch.query) },
                    leadingContent = { Icon(Icons.Default.History, contentDescription = null) },
                    modifier =
                        Modifier
                            .animateItem()
                            .minimumInteractiveComponentSize()
                            .bounceClick {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onRecentSearchClick(recentSearch.query)
                            }
                            .testTag("recent_search_item"),
                )
            }
        }
    }
}
