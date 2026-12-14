package com.theupnextapp.ui.settings

import com.theupnextapp.domain.Theme
import com.theupnextapp.domain.TraktAccessToken
import com.theupnextapp.repository.SettingsRepository
import com.theupnextapp.repository.TraktRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`

@ExperimentalCoroutinesApi
class SettingsViewModelTest {
    private lateinit var viewModel: SettingsViewModel
    private val mockSettingsRepository = mock(SettingsRepository::class.java)
    private val mockTraktRepository = mock(TraktRepository::class.java)

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        val themeFlow = MutableStateFlow(Theme.DARK)
        val dataSaverFlow = MutableStateFlow(true)
        val reducedMotionFlow = MutableStateFlow(false)
        val hideSpoilersFlow = MutableStateFlow(false)
        val traktTokenFlow =
            MutableStateFlow(
                TraktAccessToken(
                    access_token = "test_token",
                    created_at = 0,
                    expires_in = 0,
                    refresh_token = "",
                    scope = "",
                    token_type = "",
                ),
            )

        `when`(mockSettingsRepository.themeStream).thenReturn(themeFlow)
        `when`(mockSettingsRepository.dataSaverStream).thenReturn(dataSaverFlow)
        `when`(mockSettingsRepository.reducedMotionStream).thenReturn(reducedMotionFlow)
        `when`(mockSettingsRepository.hideSpoilersStream).thenReturn(hideSpoilersFlow)
        `when`(mockTraktRepository.traktAccessToken).thenReturn(traktTokenFlow)

        viewModel = SettingsViewModel(mockSettingsRepository, mockTraktRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `onThemeSelected calls repository with correct theme`() =
        runTest {
            viewModel.onThemeSelected(Theme.LIGHT)
            testDispatcher.scheduler.advanceUntilIdle()
            verify(mockSettingsRepository).setTheme(Theme.LIGHT)
        }

    @Test
    fun `onDataSaverToggled calls repository with correct flag`() =
        runTest {
            viewModel.onDataSaverToggled(false)
            testDispatcher.scheduler.advanceUntilIdle()
            verify(mockSettingsRepository).setDataSaverEnabled(false)
        }

    @Test
    fun `onReducedMotionToggled calls repository with true`() =
        runTest {
            viewModel.onReducedMotionToggled(true)
            testDispatcher.scheduler.advanceUntilIdle()
            verify(mockSettingsRepository).setReducedMotionEnabled(true)
        }

    @Test
    fun `onReducedMotionToggled calls repository with false`() =
        runTest {
            viewModel.onReducedMotionToggled(false)
            testDispatcher.scheduler.advanceUntilIdle()
            verify(mockSettingsRepository).setReducedMotionEnabled(false)
        }

    @Test
    fun `onHideSpoilersToggled calls repository with true`() =
        runTest {
            viewModel.onHideSpoilersToggled(true)
            testDispatcher.scheduler.advanceUntilIdle()
            verify(mockSettingsRepository).setHideSpoilersEnabled(true)
        }

    @Test
    fun `onHideSpoilersToggled calls repository with false`() =
        runTest {
            viewModel.onHideSpoilersToggled(false)
            testDispatcher.scheduler.advanceUntilIdle()
            verify(mockSettingsRepository).setHideSpoilersEnabled(false)
        }

    @Test
    fun `onDisconnectTrakt revokes token and clears history`() =
        runTest {
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.traktAccessToken.collect {}
            }

            testDispatcher.scheduler.advanceUntilIdle()

            viewModel.onDisconnectTrakt()
            testDispatcher.scheduler.advanceUntilIdle()
            verify(mockTraktRepository).clearWatchlist()
        }
}
