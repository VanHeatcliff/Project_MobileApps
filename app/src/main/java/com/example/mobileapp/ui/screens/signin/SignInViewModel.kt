package com.example.mobileapp.ui.screens.signin

import android.content.Context
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mobileapp.R
import com.example.mobileapp.core.auth.GoogleSignInHelper
import com.example.mobileapp.data.repository.RindawnRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SignInUiState(
    val email: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    @StringRes val errorMessage: Int? = null,
    val serverError: String? = null,
)

@HiltViewModel
class SignInViewModel @Inject constructor(
    private val repository: RindawnRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SignInUiState())
    val uiState: StateFlow<SignInUiState> = _uiState.asStateFlow()

    fun onEmailChange(value: String) = _uiState.update { it.copy(email = value.trim(), errorMessage = null, serverError = null) }

    fun onPasswordChange(value: String) = _uiState.update { it.copy(password = value, errorMessage = null, serverError = null) }

    fun onTogglePasswordVisibility() = _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }

    fun submit(onSuccess: () -> Unit) {
        val state = _uiState.value
        val error = when {
            !EMAIL_REGEX.matches(state.email) -> R.string.sign_in_error_email
            state.password.isBlank() -> R.string.sign_in_error_password
            else -> null
        }
        if (error != null) {
            _uiState.update { it.copy(errorMessage = error, serverError = null) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, serverError = null) }
            repository.login(state.email, state.password)
                .onSuccess {
                    _uiState.update { it.copy(isLoading = false) }
                    onSuccess()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoading = false, serverError = err.message ?: "Gagal terhubung ke server.") }
                }
        }
    }

    fun submitGoogleSignIn(activityContext: Context, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, serverError = null) }
            when (val outcome = GoogleSignInHelper.requestIdToken(activityContext)) {
                is GoogleSignInHelper.Outcome.Success -> {
                    repository.loginWithGoogle(outcome.idToken)
                        .onSuccess {
                            _uiState.update { it.copy(isLoading = false) }
                            onSuccess()
                        }
                        .onFailure { err ->
                            _uiState.update { it.copy(isLoading = false, serverError = err.message ?: "Google Sign-In gagal.") }
                        }
                }
                GoogleSignInHelper.Outcome.Cancelled -> {
                    _uiState.update { it.copy(isLoading = false) }
                }
                is GoogleSignInHelper.Outcome.Error -> {
                    _uiState.update { it.copy(isLoading = false, serverError = outcome.message) }
                }
            }
        }
    }

    private companion object {
        val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    }
}
