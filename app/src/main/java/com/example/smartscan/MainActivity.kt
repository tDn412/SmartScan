package com.example.smartscan

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.amplifyframework.auth.cognito.AWSCognitoAuthPlugin
import com.amplifyframework.core.Amplify
import com.amplifyframework.storage.s3.AWSS3StoragePlugin
import com.example.smartscan.model.Note
import com.example.smartscan.ui.DashboardScreen
import com.example.smartscan.ui.LoginScreen
import com.example.smartscan.ui.NoteDetailScreen
import com.google.gson.Gson
import java.io.File
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)



        setContent {
            val navController = rememberNavController()
            var showUploadDialog by remember { mutableStateOf(false) }
            var capturedFile by remember { mutableStateOf<File?>(null) }
            var noteTitle by remember { mutableStateOf("") }
            var isUploading by remember { mutableStateOf(false) }
            var refreshTrigger by remember { mutableStateOf(0) }  // Add refresh trigger

            // Determine start destination
            var startDestination by remember { mutableStateOf<String?>(null) }

            LaunchedEffect(Unit) {
                Amplify.Auth.fetchAuthSession(
                    { result ->
                        if (result.isSignedIn) {
                            Amplify.Auth.getCurrentUser(
                                { user ->
                                    startDestination = "dashboard/${user.userId}"
                                },
                                { error ->
                                    Log.e("Auth", "Failed to get user", error)
                                    startDestination = "login"
                                }
                            )
                        } else {
                            startDestination = "login"
                        }
                    },
                    { error ->
                        Log.e("Auth", "Failed to fetch session", error)
                        startDestination = "login"
                    }
                )
            }

            if (startDestination == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                NavHost(navController = navController, startDestination = startDestination!!) {
                composable("login") {
                    LoginScreen(onLoginSuccess = { userId, _ ->
                        navController.navigate("dashboard/$userId") {
                            popUpTo("login") { inclusive = true }
                        }
                    })
                }

                composable(
                    "dashboard/{userId}",
                    arguments = listOf(navArgument("userId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val userId = backStackEntry.arguments?.getString("userId") ?: ""
                    DashboardScreen(
                        userId = userId,
                        onNavigateToCamera = { navController.navigate("camera") },
                        onNavigateToDetail = { note ->
                            val noteJson = Gson().toJson(note)
                            val encodedJson = URLEncoder.encode(noteJson, StandardCharsets.UTF_8.toString())
                            navController.navigate("detail/$encodedJson")
                        },
                        onLogout = {
                            navController.navigate("login") {
                                popUpTo("dashboard/$userId") { inclusive = true }
                            }
                        },
                        refreshTrigger = refreshTrigger  // Pass refresh trigger
                    )
                }

                composable("camera") {
                    CameraScreen(
                        onImageCaptured = { file ->
                            capturedFile = file
                            showUploadDialog = true
                        },
                        onError = { exc ->
                            Toast.makeText(this@MainActivity, "Camera Error: ${exc.message}", Toast.LENGTH_SHORT).show()
                        }
                    )
                }

                composable(
                    "detail/{noteJson}",
                    arguments = listOf(navArgument("noteJson") { type = NavType.StringType })
                ) { backStackEntry ->
                    val noteJson = backStackEntry.arguments?.getString("noteJson") ?: ""
                    val decodedJson = URLDecoder.decode(noteJson, StandardCharsets.UTF_8.toString())
                    val note = Gson().fromJson(decodedJson, Note::class.java)
                    NoteDetailScreen(note = note, onBack = { navController.popBackStack() })
                }
                }
            }

            // Upload Dialog
            if (showUploadDialog && capturedFile != null) {
                AlertDialog(
                    onDismissRequest = {
                        if (!isUploading) {
                            showUploadDialog = false
                            noteTitle = ""
                        }
                    },
                    title = { Text("Name Your Note") },
                    text = {
                        OutlinedTextField(
                            value = noteTitle,
                            onValueChange = { noteTitle = it },
                            label = { Text("Note Title") },
                            enabled = !isUploading,
                            singleLine = true
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                if (noteTitle.isNotBlank()) {
                                    isUploading = true
                                    uploadFile(capturedFile!!, noteTitle) {
                                        isUploading = false
                                        showUploadDialog = false
                                        noteTitle = ""
                                        capturedFile = null
                                        refreshTrigger++  // Increment to trigger refresh
                                        navController.popBackStack()
                                    }
                                }
                            },
                            enabled = !isUploading && noteTitle.isNotBlank()
                        ) {
                            if (isUploading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(if (isUploading) "Uploading..." else "Upload")
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                showUploadDialog = false
                                noteTitle = ""
                            },
                            enabled = !isUploading
                        ) {
                            Text("Cancel")
                        }
                    }
                )
            }

            if (isUploading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }
    }



    private fun uploadFile(file: File, title: String, onComplete: () -> Unit) {
        Log.d("MainActivity", "uploadFile called with title: $title")

        Amplify.Auth.getCurrentUser(
            { user ->
                val userId = user.userId
                Log.d("MainActivity", "Got user ID: $userId")

                // Metadata for Lambda to pick up
                val metadata = mapOf("title" to title, "user_id" to userId)
                Log.d("MainActivity", "Upload metadata: $metadata")

                val options = com.amplifyframework.storage.options.StorageUploadFileOptions.builder()
                    .metadata(metadata)
                    .build()

                // Upload to "uploads/" - Amplify will add "public/" prefix automatically
                val key = "uploads/${System.currentTimeMillis()}.jpg"
                Log.d("MainActivity", "Uploading to key: $key")

                Amplify.Storage.uploadFile(
                    key,
                    file,
                    options,
                    { result ->
                        Log.i("Amplify", "Successfully uploaded: ${result.key}")
                        runOnUiThread {
                            Toast.makeText(this, "Upload Successful!", Toast.LENGTH_SHORT).show()
                            onComplete()
                        }
                    },
                    { error ->
                        Log.e("Amplify", "Upload failed", error)
                        runOnUiThread {
                            Toast.makeText(this, "Upload Failed: ${error.message}", Toast.LENGTH_LONG).show()
                            onComplete()
                        }
                    }
                )
            },
            { error ->
                Log.e("MainActivity", "Failed to get user for upload", error)
                Log.e("MainActivity", "Error type: ${error.javaClass.simpleName}")
                Log.e("MainActivity", "Error message: ${error.message}")
                runOnUiThread {
                    Toast.makeText(this, "Failed to get user session: ${error.message}", Toast.LENGTH_LONG).show()
                    onComplete()
                }
            }
        )
    }
}