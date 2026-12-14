package com.king.mycompleterwandanfirebaseapp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest

@Composable
internal fun AuthScreen(
    auth: FirebaseAuth,
    route: AuthRoute,
    onRouteChange: (AuthRoute) -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var errorMessage by rememberSaveable(route) { mutableStateOf<String?>(null) }
    var statusMessage by rememberSaveable(route) { mutableStateOf<String?>(null) }
    var loading by rememberSaveable { mutableStateOf(false) }

    val title = when (route) {
        AuthRoute.SIGN_IN -> "Welcome back"
        AuthRoute.REGISTER -> "Create your account"
        AuthRoute.RESET_PASSWORD -> "Reset your password"
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "RWANDA  •  STUDENT RECORDS",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = when (route) {
                    AuthRoute.SIGN_IN -> "Sign in to manage your student records."
                    AuthRoute.REGISTER -> "Set up an account for your school."
                    AuthRoute.RESET_PASSWORD -> "We'll email you a secure password-reset link."
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(28.dp))

            if (route == AuthRoute.REGISTER) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMessage = null
                        statusMessage = null
                    },
                    label = { Text("Your name") },
                    singleLine = true,
                    enabled = !loading,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                )
                Spacer(Modifier.height(12.dp))
            }

            OutlinedTextField(
                value = email,
                onValueChange = {
                    email = it
                    errorMessage = null
                    statusMessage = null
                },
                label = { Text("Email address") },
                singleLine = true,
                enabled = !loading,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            )

            if (route != AuthRoute.RESET_PASSWORD) {
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        errorMessage = null
                        statusMessage = null
                    },
                    label = { Text("Password") },
                    singleLine = true,
                    enabled = !loading,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                )
            }

            if (route == AuthRoute.REGISTER) {
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = {
                        confirmPassword = it
                        errorMessage = null
                        statusMessage = null
                    },
                    label = { Text("Confirm password") },
                    singleLine = true,
                    enabled = !loading,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                )
            }

            (statusMessage ?: errorMessage)?.let { message ->
                Spacer(Modifier.height(12.dp))
                Text(
                    text = message,
                    color = if (errorMessage != null) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    errorMessage = when {
                        StudentRecordRules.emailValidationError(email) != null ->
                            StudentRecordRules.emailValidationError(email)
                        route == AuthRoute.REGISTER && name.trim().length < 2 ->
                            "Enter your name."
                        route != AuthRoute.RESET_PASSWORD && password.length < 6 ->
                            "Use a password with at least 6 characters."
                        route == AuthRoute.REGISTER && password != confirmPassword ->
                            "The passwords do not match."
                        else -> null
                    }
                    if (errorMessage != null) {
                        return@Button
                    }

                    statusMessage = null
                    val normalizedEmail = email.trim()
                    when (route) {
                        AuthRoute.SIGN_IN -> auth.signInWithEmailAndPassword(
                            normalizedEmail, password
                        ).addOnCompleteListener { task ->
                            loading = false
                            if (!task.isSuccessful) {
                                errorMessage = task.exception?.localizedMessage
                                    ?: "Sign in failed. Check your details and try again."
                            }
                        }

                        AuthRoute.REGISTER -> auth.createUserWithEmailAndPassword(
                            normalizedEmail, password
                        ).addOnCompleteListener { task ->
                            if (!task.isSuccessful) {
                                loading = false
                                errorMessage = task.exception?.localizedMessage
                                    ?: "Account creation failed. Please try again."
                            } else {
                                val profile = UserProfileChangeRequest.Builder()
                                    .setDisplayName(name.trim())
                                    .build()
                                task.result.user?.updateProfile(profile)
                                    ?.addOnCompleteListener { profileTask ->
                                        loading = false
                                        if (!profileTask.isSuccessful) {
                                            errorMessage = profileTask.exception?.localizedMessage
                                                ?: "The account was created, but the profile name could not be saved."
                                        }
                                    } ?: run {
                                    loading = false
                                }
                            }
                        }

                        AuthRoute.RESET_PASSWORD -> auth.sendPasswordResetEmail(
                            normalizedEmail
                        ).addOnCompleteListener { task ->
                            loading = false
                            if (task.isSuccessful) {
                                statusMessage = "Reset link sent. Check your email."
                            } else {
                                errorMessage = task.exception?.localizedMessage
                                    ?: "Could not send the reset email. Try again."
                            }
                        }
                    }
                },
                enabled = !loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.height(22.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(
                        when (route) {
                            AuthRoute.SIGN_IN -> "Sign in"
                            AuthRoute.REGISTER -> "Create account"
                            AuthRoute.RESET_PASSWORD -> "Send reset link"
                        },
                        fontSize = 16.sp
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            when (route) {
                AuthRoute.SIGN_IN -> {
                    TextButton(
                        onClick = {
                            errorMessage = null
                            onRouteChange(AuthRoute.RESET_PASSWORD)
                        },
                        enabled = !loading
                    ) { Text("Forgot password?") }
                    TextButton(
                        onClick = {
                            errorMessage = null
                            onRouteChange(AuthRoute.REGISTER)
                        },
                        enabled = !loading
                    ) { Text("New here? Create an account") }
                }

                else -> TextButton(
                    onClick = {
                        errorMessage = null
                        onRouteChange(AuthRoute.SIGN_IN)
                    },
                    enabled = !loading
                ) { Text("Back to sign in") }
            }
        }
    }
}
