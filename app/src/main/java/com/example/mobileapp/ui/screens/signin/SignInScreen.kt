package com.example.mobileapp.ui.screens.signin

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
fun SignInRoute(
    onSignedIn: () -> Unit,
    onForgotPassword: () -> Unit,
    onCreateAccount: () -> Unit,
    viewModel: SignInViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    SignInScreen(
        state = state,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onTogglePasswordVisibility = viewModel::onTogglePasswordVisibility,
        onSubmit = { viewModel.submit(onSignedIn) },
        onGoogleSignIn = { viewModel.submitGoogleSignIn(context, onSignedIn) },
        onForgotPassword = onForgotPassword,
        onCreateAccount = onCreateAccount,
    )
}

@Composable
fun SignInScreen(
    state: SignInUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onSubmit: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onForgotPassword: () -> Unit,
    onCreateAccount: () -> Unit,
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
            eyebrow = stringResource(R.string.sign_in_eyebrow),
            title = stringResource(R.string.sign_in_title),
            subtitle = stringResource(R.string.sign_in_subtitle),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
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

                Box(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.sign_in_forgot_password),
                        color = RindawnGreen,
                        fontFamily = Poppins,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .clickable(onClick = onForgotPassword)
                            .padding(vertical = 4.dp),
                    )
                }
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
                text = stringResource(R.string.sign_in_submit),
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
                    text = stringResource(R.string.sign_in_no_account),
                    color = RindawnInkSecondary,
                    fontFamily = Poppins,
                    fontSize = 13.sp,
                )
                Text(
                    text = " " + stringResource(R.string.sign_in_create_account),
                    color = RindawnGreen,
                    fontFamily = Poppins,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier
                        .clickable(onClick = onCreateAccount)
                        .padding(vertical = 4.dp),
                )
            }
        }
        }

        StatusBarScrim()

        if (state.isLoading) {
            RindawnLoadingOverlay(message = "Sedang masuk...")
        }
    }
}

@Preview(name = "Standard Phone", widthDp = 390, heightDp = 780, showBackground = true)
@Preview(name = "Tablet", widthDp = 800, heightDp = 960, showBackground = true)
@Composable
private fun SignInScreenPreview() {
    GardenPlannerTheme {
        SignInScreen(
            state = SignInUiState(),
            onEmailChange = {},
            onPasswordChange = {},
            onTogglePasswordVisibility = {},
            onSubmit = {},
            onGoogleSignIn = {},
            onForgotPassword = {},
            onCreateAccount = {},
        )
    }
}
