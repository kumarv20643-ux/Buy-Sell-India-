package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SecureSessionStore
import com.example.data.SupabaseAuthClient
import com.example.data.SupabaseConfig
import com.example.model.AuthSession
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
)

class AuthViewModel(application: Application) : AndroidViewModel(application) {
    val authClient = SupabaseAuthClient()
    val sessionStore = SecureSessionStore(application.applicationContext)

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = sessionStore.load()
            if (saved != null && SupabaseConfig.isConfigured) {
                val activeSession = if (saved.isExpiredOrNearExpiry) {
                    val refreshed = authClient.refreshSession(saved)
                    refreshed.getOrNull()?.also { sessionStore.save(it) } ?: run {
                        sessionStore.clear()
                        null
                    }
                } else {
                    saved
                }
                _uiState.update {
                    it.copy(
                        isInitializing = false,
                        session = activeSession,
                        isSupabaseConfigured = SupabaseConfig.isConfigured,
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isInitializing = false,
                        session = null,
                        isSupabaseConfigured = SupabaseConfig.isConfigured,
                    )
                }
            }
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
            _uiState.update { it.copy(session = null, errorMessage = null) }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
