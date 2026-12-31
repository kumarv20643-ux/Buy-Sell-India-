package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppPreferencesStore
import com.example.data.SecureSessionStore
import com.example.data.SupabaseAuthClient
import com.example.data.SupabaseConfig
import com.example.model.AppLanguage
import com.example.model.AuthSession
import com.example.model.ThemeMode
import com.example.model.UserSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isInitializing: Boolean = true,
    val isSubmitting: Boolean = false,
    val session: AuthSession? = null,
    val errorMessage: String? = null,
    val isSupabaseConfigured: Boolean = SupabaseConfig.isConfigured,
    val appSettings: UserSettings = UserSettings(),
)

class AuthViewModel(application: Application) : AndroidViewModel(application) {
    val authClient = SupabaseAuthClient()
    val sessionStore = SecureSessionStore(application.applicationContext)
    val preferencesStore = AppPreferencesStore(application.applicationContext)

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        // Observe persisted language/theme/preferences immediately so even AuthScreen obeys them
        viewModelScope.launch {
            try {
                preferencesStore.settingsFlow.collect { loaded ->
                    _uiState.update { it.copy(appSettings = loaded) }
                }
            } catch (_: Throwable) {
                // Keep defaults safely if local storage throws
            }
        }
        viewModelScope.launch {
            val activeSession = try {
                val saved = sessionStore.load()
                if (saved != null && SupabaseConfig.isConfigured) {
                    if (saved.isExpiredOrNearExpiry) {
                        val refreshed = authClient.refreshSession(saved)
                        refreshed.getOrNull()?.also { sessionStore.save(it) } ?: run {
                            sessionStore.clear()
                            null
                        }
                    } else {
                        saved
                    }
                } else {
                    null
                }
            } catch (_: Throwable) {
                null
            }
            _uiState.update {
                it.copy(
                    isInitializing = false,
                    session = activeSession,
                    isSupabaseConfigured = SupabaseConfig.isConfigured,
                )
            }
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            val updated = _uiState.value.appSettings.copy(language = language)
            _uiState.update { it.copy(appSettings = updated) }
            preferencesStore.saveSettings(updated)
        }
    }

    fun setThemeMode(themeMode: ThemeMode) {
        viewModelScope.launch {
            val updated = _uiState.value.appSettings.copy(themeMode = themeMode)
            _uiState.update { it.copy(appSettings = updated) }
            preferencesStore.saveSettings(updated)
        }
    }

    fun updateSessionLocally(updated: AuthSession) {
        viewModelScope.launch {
            sessionStore.save(updated)
            _uiState.update { it.copy(session = updated) }
        }
    }

    fun signIn(mobile: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            val result = authClient.signIn(mobile, password)
            result
                .onSuccess { session ->
                    sessionStore.save(session)
                    _uiState.update { it.copy(isSubmitting = false, session = session, errorMessage = null) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = err.localizedMessage ?: "Login failed. Please check your credentials.",
                        )
                    }
                }
        }
    }

    fun signUp(fullName: String, mobile: String, password: String, city: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            val result = authClient.signUp(fullName, mobile, password, city)
            result
                .onSuccess { session ->
                    sessionStore.save(session)
                    _uiState.update { it.copy(isSubmitting = false, session = session, errorMessage = null) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = err.localizedMessage ?: "Sign up failed. Please try again.",
                        )
                    }
                }
        }
    }

    fun signOut() {
        val currentToken = _uiState.value.session?.accessToken.orEmpty()
        viewModelScope.launch {
            authClient.signOut(currentToken)
            sessionStore.clear()
            // Note: preferencesStore is intentionally preserved across logout/login!
            _uiState.update { it.copy(session = null, errorMessage = null) }
        }
    }

    fun clearSessionAfterAccountDeletion() {
        viewModelScope.launch {
            sessionStore.clear()
            preferencesStore.saveSearchHistory(emptyList())
            preferencesStore.saveRecentlyViewedIds(emptyList())
            _uiState.update { it.copy(session = null, errorMessage = null) }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
