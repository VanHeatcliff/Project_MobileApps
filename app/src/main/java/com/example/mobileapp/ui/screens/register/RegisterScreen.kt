package com.example.mobileapp.ui.screens.register

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mobileapp.R
import com.example.mobileapp.ui.components.AuthOrDivider
import com.example.mobileapp.ui.components.GoogleAuthButton
import com.example.mobileapp.ui.components.RindawnAuthHeader
import com.example.mobileapp.ui.components.RindawnLoadingOverlay
import com.example.mobileapp.ui.components.RindawnPrimaryAuthButton
import com.example.mobileapp.ui.components.StatusBarScrim
import com.example.mobileapp.ui.components.rindawnTextFieldColors
import com.example.mobileapp.ui.theme.GardenPlannerTheme
import com.example.mobileapp.ui.theme.Poppins
import com.example.mobileapp.ui.theme.RindawnCream
import com.example.mobileapp.ui.theme.RindawnGreen
import com.example.mobileapp.ui.theme.RindawnInk
import com.example.mobileapp.ui.theme.RindawnInkSecondary

@Composable
fun RegisterRoute(
    onRegistered: () -> Unit,
    onSignInClick: () -> Unit,
    viewModel: RegisterViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    RegisterScreen(
        state = state,
        onNameChange = viewModel::onNameChange,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onConfirmPasswordChange = viewModel::onConfirmPasswordChange,
        onTogglePasswordVisibility = viewModel::onTogglePasswordVisibility,
        onSubmit = { viewModel.submit(onRegistered) },
        onGoogleSignIn = { viewModel.submitGoogleSignIn(context, onRegistered) },
        onSignInClick = onSignInClick,
    )
}

@Composable
fun RegisterScreen(
    state: RegisterUiState,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onSubmit: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onSignInClick: () -> Unit,
) {
    val focusManager = LocalFocusManager.current

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(RindawnCream)
                .imePadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
        RindawnAuthHeader(
            eyebrow = stringResource(R.string.register_eyebrow),
            title = stringResource(R.string.register_title),
            subtitle = stringResource(R.string.register_subtitle),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.register_name_label),
                    color = RindawnInk,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                )
                OutlinedTextField(
                    value = state.fullName,
                    onValueChange = onNameChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.register_name_placeholder),
                            color = RindawnInkSecondary.copy(alpha = 0.6f),
                            fontFamily = Poppins,
                            fontSize = 14.sp,
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                    shape = RoundedCornerShape(16.dp),
                    colors = rindawnTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.sign_in_email_label),
                    color = RindawnInk,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                )
                OutlinedTextField(
                    value = state.email,
                    onValueChange = onEmailChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.sign_in_email_placeholder),
                            color = RindawnInkSecondary.copy(alpha = 0.6f),
                            fontFamily = Poppins,
                            fontSize = 14.sp,
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next,
                    ),
                    shape = RoundedCornerShape(16.dp),
                    colors = rindawnTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.sign_in_password_label),
                    color = RindawnInk,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                )
                OutlinedTextField(
                    value = state.password,
                    onValueChange = onPasswordChange,
                    singleLine = true,
                    visualTransformation = if (state.isPasswordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        TextButton(onClick = onTogglePasswordVisibility) {
                            Text(
                                text = stringResource(
                                    if (state.isPasswordVisible) R.string.sign_in_password_hide else R.string.sign_in_password_show,
                                ),
                                color = RindawnGreen,
                                fontFamily = Poppins,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Next,
                    ),
                    shape = RoundedCornerShape(16.dp),
                    colors = rindawnTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.register_confirm_password_label),
                    color = RindawnInk,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                )
                OutlinedTextField(
                    value = state.confirmPassword,
                    onValueChange = onConfirmPasswordChange,
                    singleLine = true,
                    visualTransformation = if (state.isPasswordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus()
                            onSubmit()
                        },
                    ),
                    shape = RoundedCornerShape(16.dp),
                    colors = rindawnTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            val errorText = state.errorMessage?.let { stringResource(it) } ?: state.serverError
            if (errorText != null) {
                Text(
                    text = errorText,
                    color = MaterialTheme.colorScheme.error,
                    fontFamily = Poppins,
                    fontSize = 12.sp,
                )
            }

            RindawnPrimaryAuthButton(
                text = stringResource(R.string.register_submit),
                isLoading = state.isLoading,
                onClick = {
                    focusManager.clearFocus()
                    onSubmit()
                },
            )

            AuthOrDivider()

            GoogleAuthButton(
                onClick = onGoogleSignIn,
                isLoading = state.isLoading,
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.register_has_account),
                    color = RindawnInkSecondary,
                    fontFamily = Poppins,
                    fontSize = 13.sp,
                )
                Text(
                    text = " " + stringResource(R.string.register_sign_in),
                    color = RindawnGreen,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier
                        .clickable(onClick = onSignInClick)
                        .padding(vertical = 4.dp),
                )
            }
        }
        }

        StatusBarScrim()

        if (state.isLoading) {
            RindawnLoadingOverlay(message = "Membuat akun...")
        }
    }
}

@Preview(name = "Standard Phone", widthDp = 390, heightDp = 920, showBackground = true)
@Preview(name = "Tablet", widthDp = 800, heightDp = 1000, showBackground = true)
@Composable
private fun RegisterScreenPreview() {
    GardenPlannerTheme {
        RegisterScreen(
            state = RegisterUiState(),
            onNameChange = {},
            onEmailChange = {},
            onPasswordChange = {},
            onConfirmPasswordChange = {},
            onTogglePasswordVisibility = {},
            onSubmit = {},
            onGoogleSignIn = {},
            onSignInClick = {},
        )
    }
}
