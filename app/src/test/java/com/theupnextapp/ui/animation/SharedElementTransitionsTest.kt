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
 */

package com.theupnextapp.ui.animation

import android.app.Application
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.theupnextapp.core.designsystem.ui.theme.LocalReducedMotion
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@OptIn(ExperimentalSharedTransitionApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [33], application = Application::class)
class SharedElementTransitionsTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun sharedElementIfAvailable_withoutScope_rendersGracefully() {
        composeTestRule.setContent {
            Box(
                modifier =
                    Modifier
                        .size(100.dp)
                        .sharedElementIfAvailable(key = "test_key")
                        .testTag("unscoped_box"),
            ) {
                Text(text = "Unscoped Content")
            }
        }

        composeTestRule
            .onNodeWithTag("unscoped_box")
            .assertIsDisplayed()
    }

    @Test
    fun sharedBoundsIfAvailable_withoutScope_rendersGracefully() {
        composeTestRule.setContent {
            Box(
                modifier =
                    Modifier
                        .size(100.dp)
                        .sharedBoundsIfAvailable(key = "test_bounds_key")
                        .testTag("unscoped_bounds_box"),
            ) {
                Text(text = "Unscoped Bounds Content")
            }
        }

        composeTestRule
            .onNodeWithTag("unscoped_bounds_box")
            .assertIsDisplayed()
    }

    @Test
    fun sharedElementIfAvailable_underReducedMotion_bypassesTransition() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalReducedMotion provides true) {
                SharedTransitionLayout {
                    CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                        Box(
                            modifier =
                                Modifier
                                    .size(100.dp)
                                    .sharedElementIfAvailable(key = "reduced_motion_key")
                                    .testTag("calm_motion_box"),
                        ) {
                            Text(text = "Calm Motion Content")
                        }
                    }
                }
            }
        }

        composeTestRule
            .onNodeWithTag("calm_motion_box")
            .assertIsDisplayed()
    }

    @Test
    fun sharedBoundsIfAvailable_underReducedMotion_bypassesTransition() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalReducedMotion provides true) {
                SharedTransitionLayout {
                    CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                        Box(
                            modifier =
                                Modifier
                                    .size(100.dp)
                                    .sharedBoundsIfAvailable(key = "reduced_bounds_key")
                                    .testTag("calm_bounds_box"),
                        ) {
                            Text(text = "Calm Bounds Content")
                        }
                    }
                }
            }
        }

        composeTestRule
            .onNodeWithTag("calm_bounds_box")
            .assertIsDisplayed()
    }

    @Test
    fun sharedTransitionScope_propagatesThroughCompositionLocal() {
        composeTestRule.setContent {
            SharedTransitionLayout {
                CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                    Box(
                        modifier =
                            Modifier
                                .size(120.dp)
                                .sharedElementIfAvailable(key = "scoped_key")
                                .testTag("scoped_box"),
                    ) {
                        Text(text = "Scoped Shared Content")
                    }
                }
            }
        }

        composeTestRule
            .onNodeWithTag("scoped_box")
            .assertIsDisplayed()
    }

    @Test
    fun sharedElementIfAvailable_withLocalAnimatedVisibilityScope_rendersSuccessfully() {
        composeTestRule.setContent {
            SharedTransitionLayout {
                CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                    AnimatedVisibility(visible = true) {
                        CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                            Box(
                                modifier =
                                    Modifier
                                        .size(100.dp)
                                        .sharedElementIfAvailable(key = "pane_shared_element_key")
                                        .testTag("pane_element_box"),
                            ) {
                                Text(text = "Pane Element Content")
                            }
                        }
                    }
                }
            }
        }

        composeTestRule
            .onNodeWithTag("pane_element_box")
            .assertIsDisplayed()
    }

    @Test
    fun sharedBoundsIfAvailable_withLocalAnimatedVisibilityScope_rendersSuccessfully() {
        composeTestRule.setContent {
            SharedTransitionLayout {
                CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                    AnimatedVisibility(visible = true) {
                        CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                            Box(
                                modifier =
                                    Modifier
                                        .size(100.dp)
                                        .sharedBoundsIfAvailable(key = "pane_shared_bounds_key")
                                        .testTag("pane_bounds_box"),
                            ) {
                                Text(text = "Pane Bounds Content")
                            }
                        }
                    }
                }
            }
        }

        composeTestRule
            .onNodeWithTag("pane_bounds_box")
            .assertIsDisplayed()
    }
}
