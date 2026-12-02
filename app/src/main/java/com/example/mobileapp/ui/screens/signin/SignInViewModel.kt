package com.example.mobileapp.ui.screens.signin

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import com.example.mobileapp.R
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

data class SignInUiState(
    val email: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    @StringRes val errorMessage: Int? = null,
)

@HiltViewModel
class SignInViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(SignInUiState())
    val uiState: StateFlow<SignInUiState> = _uiState.asStateFlow()

    fun onEmailChange(value: String) = _uiState.update { it.copy(email = value.trim(), errorMessage = null) }

    fun onPasswordChange(value: String) = _uiState.update { it.copy(password = value, errorMessage = null) }

    fun onTogglePasswordVisibility() = _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }

    /**
     * Validates the form locally. Returns true when the user may continue.
     * TODO: replace with a real authentication call once the backend is defined.
     */
    fun submit(): Boolean {
        val state = _uiState.value
        val error = when {
            !EMAIL_REGEX.matches(state.email) -> R.string.sign_in_error_email
            state.password.isBlank() -> R.string.sign_in_error_password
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
