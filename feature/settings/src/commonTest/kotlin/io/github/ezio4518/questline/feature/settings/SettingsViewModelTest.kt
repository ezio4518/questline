package io.github.ezio4518.questline.feature.settings

import io.github.ezio4518.questline.core.model.AppSettings
import io.github.ezio4518.questline.core.model.ThemeMode
import io.github.ezio4518.questline.core.testing.InMemorySettingsRepository
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private val main = StandardTestDispatcher()

    @BeforeTest
    fun setMain() = Dispatchers.setMain(main)

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    @Test
    fun aLostChangeIsShownUntilTheNextOneIsSaved() = runTest(main) {
        val repository = InMemorySettingsRepository()
        val about = AboutApp("1.0", hasWallpaperColors = false)
        val viewModel = SettingsViewModel(repository, FakePermission(true), about, main)
        backgroundScope.launch { viewModel.state.collect() }
        fun choose(theme: ThemeMode) {
            viewModel.change { it.copy(theme = theme) }
            runCurrent()
        }

        repository.isFull = true
        choose(ThemeMode.LIGHT)
        assertEquals(SettingsState(AppSettings(), about, notSaved = true), viewModel.state.value)

        repository.isFull = false
        choose(ThemeMode.LIGHT)
        assertEquals(
            SettingsState(AppSettings(theme = ThemeMode.LIGHT), about),
            viewModel.state.value
        )
    }

    @Test
    fun thePermissionIsReadAgainOnReturn() = runTest(main) {
        val permission = FakePermission(false)
        val about = AboutApp("1.0", hasWallpaperColors = false)
        val viewModel =
            SettingsViewModel(InMemorySettingsRepository(), permission, about, main)
        backgroundScope.launch { viewModel.state.collect() }
        runCurrent()
        assertEquals(false, viewModel.state.value?.panelIsAllowed)

        permission.isGranted = true
        viewModel.checkPanel()
        runCurrent()
        assertEquals(true, viewModel.state.value?.panelIsAllowed)
    }

    private class FakePermission(override var isGranted: Boolean) : PanelPermission {
        override fun ask() = Unit
    }
}
