package com.billp.onepiecetcgmanager.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.billp.onepiecetcgmanager.domain.model.ThemeMode
import com.billp.onepiecetcgmanager.domain.model.UserPreferences
import com.billp.onepiecetcgmanager.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** App-wide state for the activity: the theme the user chose. */
@HiltViewModel
class MainActivityViewModel @Inject constructor(
    preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    /**
     * The default theme until the preference has been read, matching the window shown at launch;
     * reading it takes a moment only on the first frame.
     */
    val themeMode: StateFlow<ThemeMode> = preferencesRepository.preferences
        .map { it.themeMode }
        .stateIn(viewModelScope, SharingStarted.Eagerly, initialValue = UserPreferences().themeMode)
}
