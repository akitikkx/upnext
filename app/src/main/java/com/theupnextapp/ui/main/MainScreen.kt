/*
 * MIT License
 *
 * Copyright (c) 2022 Ahmed Tikiwa
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package com.theupnextapp.ui.main

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation.BackNavigationBehavior
import androidx.compose.material3.adaptive.navigation.NavigableListDetailPaneScaffold
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theupnextapp.R
import com.theupnextapp.core.designsystem.ui.theme.LocalReducedMotion
import com.theupnextapp.navigation.Destinations
import com.theupnextapp.navigation.DestinationsNavSaver
import com.theupnextapp.ui.animation.LocalAnimatedVisibilityScope
import com.theupnextapp.ui.animation.LocalSharedTransitionScope
import com.theupnextapp.ui.dashboard.DashboardScreen
import com.theupnextapp.ui.explore.ExploreScreen
import com.theupnextapp.ui.navigation.AppNavigation
import com.theupnextapp.ui.schedule.ScheduleScreen
import com.theupnextapp.ui.search.SearchScreen
import com.theupnextapp.ui.traktAccount.TraktAccountScreen
import com.theupnextapp.ui.traktAccount.TraktAccountViewModel
import com.theupnextapp.ui.watchHistory.WatchHistoryScreen
import kotlinx.coroutines.ExperimentalCoroutinesApi

@OptIn(
    ExperimentalMaterial3AdaptiveApi::class,
    ExperimentalAnimationApi::class,
    ExperimentalSharedTransitionApi::class,
    ExperimentalFoundationApi::class,
    ExperimentalComposeUiApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3WindowSizeClassApi::class,
    ExperimentalCoroutinesApi::class,
)
@Composable
fun MainScreen(
    valueState: MutableState<String?>,
    onTraktAuthCompleted: () -> Unit,
    traktAccountViewModel: TraktAccountViewModel = hiltViewModel(),
) {
    // val scope = rememberCoroutineScope() // Removed unused scope

    val isAuthorizedOnTrakt by traktAccountViewModel.isAuthorizedOnTrakt.collectAsStateWithLifecycle(initialValue = false)

    val activity = LocalActivity.current
    val windowSizeClass = activity?.let { calculateWindowSizeClass(it) }

    val backStack =
        rememberSaveable(saver = DestinationsNavSaver) {
            mutableStateListOf<Any>(Destinations.EmptyDetail)
        }

    // State to track the currently active top-level list section
    var currentListSection by rememberSaveable { mutableStateOf(NavigationDestination.Dashboard) }

    val visibleDestinations =
        remember(isAuthorizedOnTrakt) {
            if (isAuthorizedOnTrakt) {
                listOf(
                    NavigationDestination.Dashboard,
                    NavigationDestination.WatchHistory,
                    NavigationDestination.Schedule,
                    NavigationDestination.SearchScreen,
                    NavigationDestination.Explore,
                    NavigationDestination.TraktAccount,
                )
            } else {
                listOf(
                    NavigationDestination.Dashboard,
                    NavigationDestination.Schedule,
                    NavigationDestination.SearchScreen,
                    NavigationDestination.Explore,
                    NavigationDestination.TraktAccount,
                )
            }
        }

    LaunchedEffect(isAuthorizedOnTrakt) {
        if (!isAuthorizedOnTrakt && currentListSection == NavigationDestination.WatchHistory) {
            currentListSection = NavigationDestination.Dashboard
        }
    }

    val isDetailFlowActive =
        remember {
            derivedStateOf {
                backStack.lastOrNull() != Destinations.EmptyDetail
            }
        }.value

    // Let the Material 3 adaptive library calculate the correct directive based on actual
    // window dimensions. This dynamically handles pane proportions, spacer sizes, and
    // preferred widths for every form factor (compact, medium, expanded, expanded+).
    val defaultDirective = calculatePaneScaffoldDirective(currentWindowAdaptiveInfo())

    // Enforce single-pane mode when in portrait orientation (phones and tablets) or compact height
    // (phone in landscape). This ensures lists and detail screens have full, comfortable width
    // on portrait screens, while reserving dual-pane side-by-side layouts for landscape tablets.
    val configuration = LocalConfiguration.current
    val isPortrait = configuration.orientation == Configuration.ORIENTATION_PORTRAIT
    val isCompactHeight = windowSizeClass?.heightSizeClass == WindowHeightSizeClass.Compact
    val scaffoldDirective =
        if (isPortrait || isCompactHeight) {
            defaultDirective.copy(maxHorizontalPartitions = 1)
        } else {
            defaultDirective
        }

    // Use the correct navigator type for NavigableListDetailPaneScaffold
    val listDetailNavigator =
        rememberListDetailPaneScaffoldNavigator(
            scaffoldDirective = scaffoldDirective,
        )

    // Sync scaffold pane state with isDetailFlowActive and orientation
    LaunchedEffect(isDetailFlowActive, isPortrait, isCompactHeight) {
        if (isDetailFlowActive) {
            listDetailNavigator.navigateTo(ListDetailPaneScaffoldRole.Detail)
        } else {
            // When detail is inactive, drain the backstack back to the root list pane
            while (listDetailNavigator.canNavigateBack()) {
                listDetailNavigator.navigateBack(BackNavigationBehavior.PopUntilCurrentDestinationChange)
            }
            if (listDetailNavigator.currentDestination?.pane != ListDetailPaneScaffoldRole.List) {
                listDetailNavigator.navigateTo(ListDetailPaneScaffoldRole.List)
            }
        }
    }

    // Back handler for adaptive layouts and top-level navigation
    BackHandler(
        enabled = isDetailFlowActive || currentListSection != NavigationDestination.Dashboard,
    ) {
        if (isDetailFlowActive) {
            if (backStack.size > 1) {
                backStack.removeAt(backStack.lastIndex)
            } else {
                backStack.clear()
                backStack.add(Destinations.EmptyDetail)
            }
        } else if (currentListSection != NavigationDestination.Dashboard) {
            // If we are at a top-level section other than Dashboard, go back to Dashboard
            currentListSection = NavigationDestination.Dashboard
        }
    }

    NavigationSuiteScaffold(
        modifier = Modifier.testTag("navigation_suite_scaffold"),
        navigationSuiteItems = {
            visibleDestinations.forEach { item ->
                val isSelected = item == currentListSection
                item(
                    modifier = Modifier.testTag(item.name),
                    icon = { Icon(item.icon, contentDescription = stringResource(item.label)) },
                    label = { Text(stringResource(item.label)) },
                    selected = isSelected,
                    onClick = {
                        // This will change the content of listPane
                        currentListSection = item

                        // When a new top-level section is clicked,
                        // ensure the detail pane is reset to its empty state
                        // if it's currently showing actual details.
                        if (isDetailFlowActive) {
                            backStack.clear()
                            backStack.add(Destinations.EmptyDetail)
                        }
                        // isDetailFlowActive will become false if we navigated to EmptyDetailScreen,
                        // triggering listDetailNavigator to Secondary via the LaunchedEffect.
                    },
                )
            }
        },
    ) {
        val isReducedMotion = LocalReducedMotion.current
        val isSinglePane = scaffoldDirective.maxHorizontalPartitions == 1
        val listPaneStateHolder = rememberSaveableStateHolder()
        val paneEnterTransition = fadeIn(animationSpec = tween(durationMillis = if (isReducedMotion) 150 else 320))
        val paneExitTransition = fadeOut(animationSpec = tween(durationMillis = if (isReducedMotion) 150 else 260))

        SharedTransitionLayout(
            modifier = Modifier.fillMaxSize(),
        ) {
            CompositionLocalProvider(
                LocalSharedTransitionScope provides this,
            ) {
                NavigableListDetailPaneScaffold(
                    modifier = Modifier.fillMaxSize(),
                    navigator = listDetailNavigator,
                    listPane = {
                        AnimatedPane(
                            enterTransition = paneEnterTransition,
                            exitTransition = paneExitTransition,
                        ) {
                            CompositionLocalProvider(
                                LocalAnimatedVisibilityScope provides (if (isSinglePane) this else null),
                            ) {
                                ListPaneContent(
                                    currentListSection = currentListSection,
                                    saveableStateHolder = listPaneStateHolder,
                                    onNavigate = { backStack.pushUnique(it) },
                                    onSettingsClick = { backStack.pushUnique(Destinations.Settings) },
                                    onBackToDashboard = { currentListSection = NavigationDestination.Dashboard },
                                )
                            }
                        }
                    },
                    detailPane = {
                        AnimatedPane(
                            enterTransition = paneEnterTransition,
                            exitTransition = paneExitTransition,
                        ) {
                            CompositionLocalProvider(
                                LocalAnimatedVisibilityScope provides (if (isSinglePane) this else null),
                            ) {
                                windowSizeClass?.let {
                                    AppNavigation(
                                        backStack = backStack,
                                        onBack = {
                                            if (backStack.size > 1) {
                                                backStack.removeAt(backStack.lastIndex)
                                            } else {
                                                backStack.clear()
                                                backStack.add(Destinations.EmptyDetail)
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    },
                )
            }
        }
    }

    // Trakt OAuth handling
    LaunchedEffect(valueState.value) {
        if (!valueState.value.isNullOrEmpty()) {
            val codeArg = valueState.value
            valueState.value = null
            onTraktAuthCompleted()

            traktAccountViewModel.onCodeReceived(codeArg!!)

            currentListSection = NavigationDestination.Dashboard // Switch list pane

            backStack.clear()
            backStack.add(Destinations.EmptyDetail)
        }
    }
}

internal fun MutableList<Any>.pushUnique(destination: Destinations) {
    if (lastOrNull() != destination) {
        add(destination)
    }
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3WindowSizeClassApi::class,
    ExperimentalComposeUiApi::class,
    ExperimentalFoundationApi::class,
    ExperimentalAnimationApi::class,
    ExperimentalCoroutinesApi::class,
)
@Composable
private fun ListPaneContent(
    currentListSection: NavigationDestination,
    saveableStateHolder: SaveableStateHolder,
    onNavigate: (Destinations) -> Unit,
    onSettingsClick: () -> Unit,
    onBackToDashboard: () -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(currentListSection.label)) },
                actions = {
                    IconButton(
                        onClick = onSettingsClick,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.title_settings),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        val isReducedMotion = LocalReducedMotion.current
        AnimatedContent(
            targetState = currentListSection,
            transitionSpec = {
                val enterDuration = if (isReducedMotion) 120 else 220
                val exitDuration = if (isReducedMotion) 100 else 160
                fadeIn(animationSpec = tween(durationMillis = enterDuration)) togetherWith
                    fadeOut(animationSpec = tween(durationMillis = exitDuration))
            },
            label = "ListSectionTransition",
        ) { section ->
            saveableStateHolder.SaveableStateProvider(key = section) {
                when (section) {
                    NavigationDestination.Dashboard -> DashboardScreen(
                        onNavigate = onNavigate,
                        contentPadding = innerPadding,
                    )
                    NavigationDestination.WatchHistory -> WatchHistoryScreen(
                        onNavigate = onNavigate,
                        onBack = onBackToDashboard,
                        contentPadding = innerPadding,
                    )
                    NavigationDestination.Schedule -> ScheduleScreen(
                        onNavigate = onNavigate,
                        contentPadding = innerPadding,
                    )
                    NavigationDestination.SearchScreen -> SearchScreen(
                        onNavigate = onNavigate,
                        contentPadding = innerPadding,
                    )
                    NavigationDestination.Explore -> ExploreScreen(
                        onNavigate = onNavigate,
                        contentPadding = innerPadding,
                    )
                    NavigationDestination.TraktAccount -> TraktAccountScreen(
                        onNavigate = onNavigate,
                        code = null,
                        contentPadding = innerPadding,
                    )
                }
            }
        }
    }
}
