package com.example.mobileapp.ui.screens.register

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import com.example.mobileapp.R
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

data class RegisterUiState(
    val fullName: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isPasswordVisible: Boolean = false,
    @StringRes val errorMessage: Int? = null,
)

@HiltViewModel
class RegisterViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    fun onNameChange(value: String) = _uiState.update { it.copy(fullName = value, errorMessage = null) }

    fun onEmailChange(value: String) = _uiState.update { it.copy(email = value.trim(), errorMessage = null) }

    fun onPasswordChange(value: String) = _uiState.update { it.copy(password = value, errorMessage = null) }

    fun onConfirmPasswordChange(value: String) = _uiState.update { it.copy(confirmPassword = value, errorMessage = null) }

    fun onTogglePasswordVisibility() = _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }

    /**
     * Validates the registration form locally.
     * TODO: replace with POST /api/v1/auth/register once the backend is ready.
     */
    fun submit(): Boolean {
        val state = _uiState.value
        val error = when {
            state.fullName.isBlank() -> R.string.register_error_name
            !EMAIL_REGEX.matches(state.email) -> R.string.sign_in_error_email
            state.password.length < 6 -> R.string.register_error_password_length
            state.password != state.confirmPassword -> R.string.register_error_password_mismatch
            else -> null
        }
        _uiState.update { it.copy(errorMessage = error) }
        return error == null
    }

    fun submitGoogleSignIn(): Boolean {
        // TODO: launch Credential Manager / Google Sign-In and exchange idToken with POST /api/v1/auth/google.
        _uiState.update { it.copy(errorMessage = null) }
        return true
    }

    private companion object {
        val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    }
}
