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

package com.theupnextapp.ui.main

import com.theupnextapp.navigation.Destinations
import com.theupnextapp.ui.personDetail.resolvePersonImageUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MainScreenBackStackTest {
    @Test
    fun pushUnique_skipsConsecutiveDuplicateDestination() {
        val backStack = mutableListOf<Any>(Destinations.EmptyDetail)
        val showA =
            Destinations.ShowDetail(
                source = "explore_trending_bento",
                showId = "100",
                showTitle = "Dexter: Resurrection",
                showImageUrl = null,
                showBackgroundUrl = null,
            )
        val showB =
            Destinations.ShowDetail(
                source = "explore_trending_bento",
                showId = "200",
                showTitle = "Tulsa King",
                showImageUrl = null,
                showBackgroundUrl = null,
            )

        backStack.pushUnique(showA)
        backStack.pushUnique(showA)
        assertEquals(2, backStack.size)

        backStack.pushUnique(showB)
        assertEquals(3, backStack.size)

        backStack.pushUnique(Destinations.Settings)
        backStack.pushUnique(Destinations.Settings)
        assertEquals(4, backStack.size)
    }

    @Test
    fun resolvePersonImageUrl_handlesRelativeTmdbPathsAndFallbacks() {
        assertEquals(
            "https://image.tmdb.org/t/p/w500/abc123.jpg",
            resolvePersonImageUrl(primaryUrl = "/abc123.jpg", fallbackUrl = null),
        )
        assertEquals(
            "https://image.tmdb.org/t/p/w500/fallback.jpg",
            resolvePersonImageUrl(primaryUrl = null, fallbackUrl = "/fallback.jpg"),
        )
        assertEquals(
            "https://example.com/full.jpg",
            resolvePersonImageUrl(primaryUrl = "https://example.com/full.jpg", fallbackUrl = "/fallback.jpg"),
        )
        assertNull(resolvePersonImageUrl(primaryUrl = "  ", fallbackUrl = null))
    }
}
