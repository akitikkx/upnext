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

package com.theupnextapp.datasource

import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.gson.Gson
import com.jakewharton.retrofit2.adapter.kotlin.coroutines.CoroutineCallAdapterFactory
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import com.theupnextapp.database.DatabaseCustomList
import com.theupnextapp.database.TraktDao
import com.theupnextapp.database.UpnextDao
import com.theupnextapp.network.TraktService
import com.theupnextapp.network.TvMazeService
import com.theupnextapp.network.models.trakt.NetworkTraktAddShowToListRequest
import com.theupnextapp.network.models.trakt.NetworkTraktAddShowToListRequestShow
import com.theupnextapp.network.models.trakt.NetworkTraktAddShowToListRequestShowIds
import com.theupnextapp.network.models.trakt.NetworkTraktAddShowToListResponse
import com.theupnextapp.network.models.trakt.NetworkTraktCreateCustomListRequest
import com.theupnextapp.network.models.trakt.NetworkTraktCreateCustomListResponse
import com.theupnextapp.network.models.trakt.NetworkTraktRemoveShowFromListRequest
import com.theupnextapp.network.models.trakt.NetworkTraktRemoveShowFromListRequestShow
import com.theupnextapp.network.models.trakt.NetworkTraktRemoveShowFromListRequestShowIds
import com.theupnextapp.network.models.trakt.NetworkTraktRemoveShowFromListResponse
import com.theupnextapp.network.models.trakt.NetworkTraktUserListsResponse
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class TraktCustomListsDataSourceTest {
    private val traktDao: TraktDao = mock()
    private val upnextDao: UpnextDao = mock()
    private val tvMazeService: TvMazeService = mock()
    private val firebaseCrashlytics: FirebaseCrashlytics = mock()
    private val traktService: TraktService = mock()
    private val moshi: Moshi =
        Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()
    private val gson = Gson()

    private lateinit var dataSource: TraktAccountDataSource

    @Before
    fun setup() {
        dataSource =
            TraktAccountDataSource(
                traktDao = traktDao,
                traktService = traktService,
                moshi = moshi,
                upnextDao = upnextDao,
                tvMazeService = tvMazeService,
                firebaseCrashlytics = firebaseCrashlytics,
            )
    }

    @Test
    fun `Gson deserializes live Trakt custom list create add and remove JSON payloads`() {
        val createJson =
            """
            {
              "name": "Sci-Fi Gems",
              "description": "Best sci-fi TV",
              "privacy": "private",
              "display_numbers": false,
              "allow_comments": false,
              "sort_by": "rank",
              "sort_how": "asc",
              "created_at": "2026-12-14T15:00:00.000Z",
              "updated_at": "2026-12-14T15:00:00.000Z",
              "item_count": 0,
              "comment_count": 0,
              "likes": 0,
              "ids": {"trakt": 55501, "slug": "sci-fi-gems"}
            }
            """.trimIndent()
        val addJson =
            """
            {
              "added": {"movies": 0, "shows": 1, "seasons": 0, "episodes": 0, "people": 0},
              "existing": {"movies": 0, "shows": 0, "seasons": 0, "episodes": 0, "people": 0},
              "not_found": {"movies": [], "shows": [], "seasons": [], "episodes": [], "people": []},
              "list": {"updated_at": "2026-12-14T15:01:00.000Z", "item_count": 1}
            }
            """.trimIndent()
        val removeJson =
            """
            {
              "deleted": {"movies": 0, "shows": 1, "seasons": 0, "episodes": 0, "people": 0},
              "not_found": {"movies": [], "shows": [], "seasons": [], "episodes": [], "people": []},
              "list": {"updated_at": "2026-12-14T15:02:00.000Z", "item_count": 0}
            }
            """.trimIndent()
        val listCollectionJson = "[$createJson]"

        val created = gson.fromJson(createJson, NetworkTraktCreateCustomListResponse::class.java)
        val added = gson.fromJson(addJson, NetworkTraktAddShowToListResponse::class.java)
        val removed = gson.fromJson(removeJson, NetworkTraktRemoveShowFromListResponse::class.java)
        val lists = gson.fromJson(listCollectionJson, NetworkTraktUserListsResponse::class.java)

        assertEquals(55501, created.ids?.trakt)
        assertEquals("Sci-Fi Gems", created.name)
        assertEquals(1, added.added.shows)
        assertEquals(1, removed.deleted.shows)
        assertEquals(1, lists.size)
        assertEquals(55501, lists.first().ids?.trakt)
    }

    @Test
    fun `createCustomList persists created list into Room and returns domain model`() =
        runBlocking {
            val createJson =
                """
                {
                  "name": "Weekend Binge",
                  "description": "Short miniseries",
                  "privacy": "private",
                  "item_count": 0,
                  "likes": 0,
                  "ids": {"trakt": 777, "slug": "weekend-binge"}
                }
                """.trimIndent()
            val response = gson.fromJson(createJson, NetworkTraktCreateCustomListResponse::class.java)
            whenever(traktService.createCustomListAsync(eq("Bearer token"), eq("me"), any()))
                .thenReturn(CompletableDeferred(response))

            val result = dataSource.createCustomList("token", "Weekend Binge", "Short miniseries", "private")

            assertTrue(result.isSuccess)
            val created = result.getOrThrow()
            assertEquals(777, created.traktId)
            assertEquals("Weekend Binge", created.name)
            verify(traktDao).insertCustomList(any<DatabaseCustomList>())
        }

    @Test
    fun `createCustomList fails when list name is blank`() =
        runBlocking {
            val result = dataSource.createCustomList("token", "   ", null, "private")
            assertTrue(result.isFailure)
        }

    @Test
    fun `addShowToCustomList and removeShowFromCustomList succeed on valid Trakt responses`() =
        runBlocking {
            val addResponse =
                gson.fromJson(
                    """{"added":{"shows":1},"existing":{"shows":0},"not_found":{"shows":[]}}""",
                    NetworkTraktAddShowToListResponse::class.java,
                )
            val removeResponse =
                gson.fromJson(
                    """{"deleted":{"shows":1},"not_found":{"shows":[]}}""",
                    NetworkTraktRemoveShowFromListResponse::class.java,
                )

            whenever(traktService.addShowToCustomListAsync(eq("Bearer token"), eq("me"), eq("777"), any()))
                .thenReturn(CompletableDeferred(addResponse))
            whenever(traktService.removeShowFromCustomListAsync(eq("Bearer token"), eq("me"), eq("777"), any()))
                .thenReturn(CompletableDeferred(removeResponse))

            val addResult = dataSource.addShowToCustomList("token", 777, 100)
            val removeResult = dataSource.removeShowFromCustomList("token", 777, 100)

            assertTrue(addResult.isSuccess)
            assertTrue(removeResult.isSuccess)
        }

    @Test
    fun `Retrofit TraktService custom list create add and remove endpoints serialize and parse over POST`() =
        runBlocking {
            val recordedMethodsAndPaths = mutableListOf<String>()
            val client =
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        val req = chain.request()
                        val key = "${req.method} ${req.url.encodedPath}"
                        recordedMethodsAndPaths.add(key)
                        val statusCode = if (req.method == "DELETE") 204 else 200
                        val bodyJson =
                            when {
                                req.method == "DELETE" -> ""
                                req.url.encodedPath.endsWith("/items/remove") ->
                                    """{"deleted":{"shows":1},"not_found":{"shows":[]}}"""
                                req.url.encodedPath.endsWith("/items") ->
                                    """{"added":{"shows":1},"existing":{"shows":0},"not_found":{"shows":[]}}"""
                                else ->
                                    """{"name":"Retro Sci-Fi","privacy":"private","item_count":0,"likes":0,"ids":{"trakt":9001,"slug":"retro-sci-fi"}}"""
                            }
                        Response.Builder()
                            .request(req)
                            .protocol(Protocol.HTTP_1_1)
                            .code(statusCode)
                            .message(if (statusCode == 204) "No Content" else "OK")
                            .body(bodyJson.toResponseBody("application/json".toMediaType()))
                            .build()
                    }
                    .build()

            val realService =
                Retrofit.Builder()
                    .baseUrl("https://api.trakt.tv/")
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .addCallAdapterFactory(CoroutineCallAdapterFactory())
                    .build()
                    .create(TraktService::class.java)

            val created =
                realService.createCustomListAsync(
                    token = "Bearer abc",
                    userSlug = "me",
                    createCustomListRequest = NetworkTraktCreateCustomListRequest(name = "Retro Sci-Fi"),
                ).await()
            val added =
                realService.addShowToCustomListAsync(
                    token = "Bearer abc",
                    userSlug = "me",
                    traktId = "9001",
                    networkTraktAddShowToListRequest =
                        NetworkTraktAddShowToListRequest(
                            shows = listOf(NetworkTraktAddShowToListRequestShow(NetworkTraktAddShowToListRequestShowIds(trakt = 42))),
                        ),
                ).await()
            val removed =
                realService.removeShowFromCustomListAsync(
                    token = "Bearer abc",
                    userSlug = "me",
                    traktId = "9001",
                    networkTraktRemoveShowFromListRequest =
                        NetworkTraktRemoveShowFromListRequest(
                            shows = listOf(NetworkTraktRemoveShowFromListRequestShow(NetworkTraktRemoveShowFromListRequestShowIds(trakt = 42))),
                        ),
                ).await()
            val deleted =
                realService.deleteCustomListAsync(
                    token = "Bearer abc",
                    userSlug = "me",
                    traktId = "9001",
                ).await()

            assertEquals(9001, created.ids?.trakt)
            assertEquals(1, added.added.shows)
            assertEquals(1, removed.deleted.shows)
            assertEquals(204, deleted.code())
            assertEquals(
                listOf(
                    "POST /users/me/lists",
                    "POST /users/me/lists/9001/items",
                    "POST /users/me/lists/9001/items/remove",
                    "DELETE /users/me/lists/9001",
                ),
                recordedMethodsAndPaths,
            )
        }
}
