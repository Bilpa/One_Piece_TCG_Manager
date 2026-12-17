package com.billp.onepiecetcgmanager.app

import com.billp.onepiecetcgmanager.domain.fake.FakeUserPreferencesRepository
import com.billp.onepiecetcgmanager.domain.model.ThemeMode
import com.billp.onepiecetcgmanager.domain.model.UserPreferences
import com.billp.onepiecetcgmanager.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class MainActivityViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun followsTheStoredThemeMode() = runTest {
        val preferences = FakeUserPreferencesRepository(UserPreferences(themeMode = ThemeMode.SYSTEM))
        val viewModel = MainActivityViewModel(preferences)

        assertEquals(ThemeMode.SYSTEM, viewModel.themeMode.value)

        preferences.setThemeMode(ThemeMode.LIGHT)
        assertEquals(ThemeMode.LIGHT, viewModel.themeMode.value)
    }
}
