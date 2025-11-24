package com.example.smartscan.ui

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amplifyframework.auth.AuthUserAttributeKey
import com.amplifyframework.auth.options.AuthSignUpOptions
import com.amplifyframework.core.Amplify

enum class AuthState {
    LOGIN, SIGNUP, CONFIRM
}

@Composable
fun LoginScreen(onLoginSuccess: (String, String) -> Unit) {
    var authState by remember { mutableStateOf(AuthState.LOGIN) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmCode by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }
    
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Logo / Header
        Surface(
            modifier = Modifier.size(64.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primary,
            shadowElevation = 8.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("SS", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 24.sp)
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Text(
            text = when (authState) {
                AuthState.LOGIN -> "Welcome Back"
                AuthState.SIGNUP -> "Create Account"
                AuthState.CONFIRM -> "Verify Email"
            },
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF212121)
        )
        
        Spacer(modifier = Modifier.height(32.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (authState != AuthState.CONFIRM) {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                    contentDescription = "Toggle password visibility"
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp)
                    )
                } else {
                    Text("We sent a code to $email", color = Color.Gray)
                    OutlinedTextField(
                        value = confirmCode,
                        onValueChange = { confirmCode = it },
                        label = { Text("Verification Code") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                Button(
                    onClick = {
                        isLoading = true
                        when (authState) {
                            AuthState.LOGIN -> {
                                Amplify.Auth.signIn(email, password,
                                    { result ->
                                        isLoading = false
                                        // Sign in successful, get user info
                                        Amplify.Auth.getCurrentUser(
                                            { user ->
                                                (context as? android.app.Activity)?.runOnUiThread {
                                                    onLoginSuccess(user.userId, email)
                                                }
                                            },
                                            { error ->
                                                Log.e("Auth", "Get user failed", error)
                                                (context as? android.app.Activity)?.runOnUiThread {
                                                    Toast.makeText(context, "Failed to get user info", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        )
                                    },
                                    { error ->
                                        isLoading = false
                                        Log.e("Auth", "Sign in failed", error)
                                        // Show toast on main thread
                                        (context as? android.app.Activity)?.runOnUiThread {
                                            Toast.makeText(context, "Login failed: ${error.message}", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                )
                            }
                            AuthState.SIGNUP -> {
                                val options = AuthSignUpOptions.builder()
                                    .userAttribute(AuthUserAttributeKey.email(), email)
                                    .build()
                                Amplify.Auth.signUp(email, password, options,
                                    {
                                        isLoading = false
                                        authState = AuthState.CONFIRM
                                    },
                                    { error ->
                                        isLoading = false
                                        Log.e("Auth", "Sign up failed", error)
                                        (context as? android.app.Activity)?.runOnUiThread {
                                            Toast.makeText(context, "Sign up failed: ${error.message}", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                )
                            }
                            AuthState.CONFIRM -> {
                                Amplify.Auth.confirmSignUp(email, confirmCode,
                                    { result ->
                                        isLoading = false
                                        // Confirmation successful
                                        authState = AuthState.LOGIN
                                        (context as? android.app.Activity)?.runOnUiThread {
                                            Toast.makeText(context, "Verified! Please sign in.", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    { error ->
                                        isLoading = false
                                        Log.e("Auth", "Confirm failed", error)
                                        (context as? android.app.Activity)?.runOnUiThread {
                                            Toast.makeText(context, "Verification failed: ${error.message}", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    enabled = !isLoading
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                    } else {
                        Text(when (authState) {
                            AuthState.LOGIN -> "Sign In"
                            AuthState.SIGNUP -> "Sign Up"
                            AuthState.CONFIRM -> "Verify"
                        })
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (authState != AuthState.CONFIRM) {
            TextButton(onClick = {
                authState = if (authState == AuthState.LOGIN) AuthState.SIGNUP else AuthState.LOGIN
            }) {
                Text(
                    text = if (authState == AuthState.LOGIN) "Don't have an account? Sign Up" else "Already have an account? Sign In",
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
