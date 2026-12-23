package com.beakai.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.*
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.beakai.app.data.AdminConfig
import com.beakai.app.data.AppDatabase
import com.beakai.app.data.SessionManager
import com.beakai.app.data.TaskRepository
import android.app.NotificationManager
import android.content.Intent
import com.beakai.app.receiver.AlarmService
import com.beakai.app.receiver.DailyQuestionReceiver
import com.beakai.app.ui.LoginScreen
import com.beakai.app.ui.TaskScreen
import com.beakai.app.ui.TaskViewModel
import com.beakai.app.ui.TaskViewModelFactory
import com.beakai.app.ui.theme.TaskSchedulerAppTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.Executor

class MainActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_OPEN_NOTIFICATIONS = "open_notifications"
    }

    // Signals the Compose tree that a new intent arrived (e.g. notification tap)
    private val _pendingNavigate = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            enableEdgeToEdge()
        } catch (e: Exception) {
            Log.e("MainActivity", "enableEdgeToEdge skipped: ${e.message}")
        }
        handleAlarmIntent(intent)

        // Show UI first. Heavy init must not prevent the window from appearing.
        setContent {
            val sessionManager = remember { SessionManager(applicationContext) }
            val repository = remember { openRepository() }
            val factory = remember { TaskViewModelFactory(repository, sessionManager) }
            var isDarkTheme by remember { mutableStateOf(sessionManager.isDarkTheme()) }
            var currentUserEmail by remember { mutableStateOf(sessionManager.restoreSession()) }
            // Initial pane: set from launch intent; also updated when a notification is tapped
            // while the app is already running (onNewIntent → _pendingNavigate flow).
            var initialPane by remember {
                mutableStateOf(
                    if (intent?.getBooleanExtra(EXTRA_OPEN_NOTIFICATIONS, false) == true) "notifications" else null
                )
            }
            // Collect deep-link navigation signals emitted by onNewIntent
            LaunchedEffect(Unit) {
                _pendingNavigate.collect { target ->
                    if (target != null) {
                        initialPane = target
                        _pendingNavigate.value = null
                    }
                }
            }
            val scope = rememberCoroutineScope()

            LaunchedEffect(Unit) {
                delay(1500)
                try {
                    DailyQuestionReceiver.scheduleDailyNotification(applicationContext)
                } catch (e: Exception) {
                    Log.e("MainActivity", "Daily alarm skipped: ${e.message}")
                }
                if (Build.VERSION.SDK_INT >= 33) {
                    if (ContextCompat.checkSelfPermission(
                            this@MainActivity,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        ActivityCompat.requestPermissions(
                            this@MainActivity,
                            arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                            101
                        )
                    }
                }
            }

            TaskSchedulerAppTheme(darkTheme = isDarkTheme) {
                val viewModel: TaskViewModel = viewModel(factory = factory)

                if (currentUserEmail == null) {
                    LoginScreen(
                        viewModel = viewModel,
                        onLoginSuccess = { email ->
                            sessionManager.saveUserEmail(email)
                            currentUserEmail = email
                        },
                        onBiometricAuth = {
                            showBiometricPrompt(onSuccess = {
                                scope.launch {
                                    val email = AdminConfig.ADMIN_EMAIL
                                    val password = AdminConfig.getAdminPassword()
                                    val signedIn = viewModel.authenticateUser(email, password)
                                    if (signedIn.isFailure) {
                                        viewModel.registerUser(email, password)
                                    }
                                    sessionManager.saveUserEmail(email)
                                    currentUserEmail = email
                                }
                            })
                        }
                    )
                } else {
                    LaunchedEffect(currentUserEmail) {
                        try {
                            repository.setUserEmail(currentUserEmail!!)
                            viewModel.onUserSessionStarted(currentUserEmail!!)
                        } catch (e: Exception) {
                            Log.e("MainActivity", "Session bind skipped: ${e.message}")
                        }
                    }

                    TaskScreen(
                        viewModel = viewModel,
                        userEmail = currentUserEmail,
                        isDarkTheme = isDarkTheme,
                        onThemeToggle = {
                            isDarkTheme = !isDarkTheme
                            sessionManager.saveTheme(isDarkTheme)
                        },
                        onLogout = {
                            scope.launch {
                                try {
                                    repository.clearLocalData()
                                } catch (_: Exception) {
                                }
                                sessionManager.logout()
                                currentUserEmail = null
                            }
                        },
                        initialPane = initialPane
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleAlarmIntent(intent)
        // If the notification deep-link is tapped while the app is running, signal Compose
        if (intent.getBooleanExtra(EXTRA_OPEN_NOTIFICATIONS, false)) {
            _pendingNavigate.value = "notifications"
        }
    }

    private fun handleAlarmIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(AlarmService.EXTRA_STOP_ALARM, false) == true) {
            AlarmService.stop(this)
            try {
                getSystemService(NotificationManager::class.java)?.cancelAll()
            } catch (_: Exception) {
            }
        }
    }

    private fun openRepository(): TaskRepository {
        return try {
            val database = AppDatabase.getDatabase(applicationContext)
            TaskRepository(database.taskDao(), applicationContext)
        } catch (e: Exception) {
            Log.e("MainActivity", "Repository open failed, retry: ${e.message}", e)
            try {
                applicationContext.deleteDatabase("task_database")
            } catch (_: Exception) {
            }
            val database = AppDatabase.getDatabase(applicationContext)
            TaskRepository(database.taskDao(), applicationContext)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 101) {
            if (grantResults.isNotEmpty() && grantResults[0] != PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Notifications are disabled. Task alerts won't work.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showBiometricPrompt(onSuccess: () -> Unit) {
        val authenticators = androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG or
            androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
        val canAuth = androidx.biometric.BiometricManager.from(this).canAuthenticate(authenticators)
        if (canAuth != androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS) {
            Toast.makeText(
                applicationContext,
                "Set up fingerprint or Face ID on this device first.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val executor: Executor = ContextCompat.getMainExecutor(this)
        val biometricPrompt = BiometricPrompt(this, executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    Toast.makeText(applicationContext, "Auth Error: $errString", Toast.LENGTH_SHORT).show()
                }

                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                    Toast.makeText(applicationContext, "BeakAI Authenticated!", Toast.LENGTH_SHORT).show()
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    Toast.makeText(applicationContext, "Authentication failed", Toast.LENGTH_SHORT).show()
                }
            })

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("BeakAI Biometric Login")
            .setSubtitle("Use fingerprint or Face ID to access BeakAI assistance")
            .setAllowedAuthenticators(authenticators)
            .setNegativeButtonText("Cancel")
            .build()

        biometricPrompt.authenticate(promptInfo)
    }
}
