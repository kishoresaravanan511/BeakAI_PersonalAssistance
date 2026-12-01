package com.example.taskschedulerapp.ui

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.taskschedulerapp.R
import androidx.core.content.ContextCompat
import com.example.taskschedulerapp.data.AdminConfig
import com.example.taskschedulerapp.ui.theme.PostmanOrange
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    viewModel: TaskViewModel,
    onLoginSuccess: (String) -> Unit,
    onBiometricAuth: () -> Unit = {}
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isSignUp by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var showForgotPassword by remember { mutableStateOf(false) }
    
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var backArmed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(1200)
        backArmed = true
    }
    BackHandler(enabled = backArmed) {
        showExitConfirm = true
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("Exit BeakAI", color = PostmanOrange) },
            text = { Text("Do you want to close BeakAI?") },
            confirmButton = { 
                Button(onClick = {
                    showExitConfirm = false
                    (context as? Activity)?.moveTaskToBack(true)
                }, colors = ButtonDefaults.buttonColors(containerColor = PostmanOrange)) { Text("Exit") } 
            },
            dismissButton = { 
                TextButton(onClick = { showExitConfirm = false }) { Text("Cancel") } 
            }
        )
    }

    val isAdminEmail = AdminConfig.isAdminEmail(email)
    val isBiometricEnabled = isAdminEmail && !isSignUp

    if (showForgotPassword) {
        ForgotPasswordDialog(
            viewModel = viewModel,
            initialEmail = email,
            onDismiss = { showForgotPassword = false },
            onLoginSuccess = { restored ->
                showForgotPassword = false
                onLoginSuccess(restored)
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.login_bg),
                    contentDescription = null,
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color.White.copy(alpha = 0.72f))
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
            Image(
                painter = painterResource(id = R.drawable.applogo),
                contentDescription = "App Logo",
                modifier = Modifier.size(160.dp),
                contentScale = ContentScale.Fit
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Welcome to BeakAI assistance",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = PostmanOrange,
                fontSize = 20.sp
            )

            Text(
                text = if (isSignUp) "Create your account" else "Sign in to continue",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(32.dp))

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email ID", color = Color.Gray) },
                placeholder = { Text("name@beakai.app") },
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Default.Email, null, tint = PostmanOrange) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.Black,
                    unfocusedTextColor = Color.Black,
                    focusedBorderColor = PostmanOrange,
                    unfocusedBorderColor = Color.LightGray,
                    cursorColor = PostmanOrange,
                    focusedLabelColor = PostmanOrange
                )
            )

            Text(
                text = if (isAdminEmail) "Admin sign-in · fingerprint and Face ID are enabled"
                else "Regular accounts use @beakai.app",
                color = if (isAdminEmail) PostmanOrange else Color.Gray,
                fontSize = 12.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
            )

            if (isSignUp && !isAdminEmail) {
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(13) },
                    label = { Text("Indian mobile number", color = Color.Gray) },
                    placeholder = { Text("10-digit number") },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Default.Phone, null, tint = PostmanOrange) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.Black,
                        unfocusedTextColor = Color.Black,
                        focusedBorderColor = PostmanOrange,
                        unfocusedBorderColor = Color.LightGray,
                        cursorColor = PostmanOrange,
                        focusedLabelColor = PostmanOrange
                    )
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password", color = Color.Gray) },
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Default.Lock, null, tint = PostmanOrange) },
                trailingIcon = {
                    val image = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(imageVector = image, contentDescription = null, tint = PostmanOrange)
                    }
                },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.Black,
                    unfocusedTextColor = Color.Black,
                    focusedBorderColor = PostmanOrange,
                    unfocusedBorderColor = Color.LightGray,
                    cursorColor = PostmanOrange,
                    focusedLabelColor = PostmanOrange
                )
            )

            Text(
                "Password: 8+ characters with uppercase, lowercase, number, and special character",
                color = Color.Gray,
                fontSize = 11.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
            )

            if (!isSignUp) {
                TextButton(
                    onClick = { showForgotPassword = true; errorMessage = null },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Forgot password?", color = PostmanOrange, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    color = Color.Red,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    if (email.isBlank() || password.isBlank()) {
                        errorMessage = "Please enter credentials"
                        return@Button
                    }

                    AdminConfig.emailError(email)?.let {
                        errorMessage = it
                        return@Button
                    }

                    AdminConfig.passwordError(password)?.let {
                        errorMessage = it
                        return@Button
                    }

                    if (isSignUp && !AdminConfig.isAdminEmail(email)) {
                        AdminConfig.indianPhoneError(phone)?.let {
                            errorMessage = it
                            return@Button
                        }
                    }

                    isLoading = true
                    errorMessage = null

                    scope.launch {
                        if (AdminConfig.isAdminEmail(email)) {
                            if (password == AdminConfig.getAdminPassword()) {
                                // Important: Authenticate admin with Firebase Auth to enable sync
                                val authResult = viewModel.authenticateUser(email.lowercase(), password)
                                isLoading = false
                                if (authResult.isSuccess) {
                                    onLoginSuccess(email.lowercase())
                                } else {
                                    // If owner account isn't in Auth yet, try to register it once
                                    val regResult = viewModel.registerUser(email.lowercase(), password, phone)
                                    if (regResult.isSuccess) {
                                        onLoginSuccess(email.lowercase())
                                    } else {
                                        errorMessage = "Admin Sync Auth Failed. Check Firebase permissions."
                                    }
                                }
                            } else {
                                errorMessage = "Invalid Password"
                                isLoading = false
                            }
                            return@launch
                        }

                        if (isSignUp) {
                            val result = viewModel.registerUser(email.lowercase(), password, phone)
                            isLoading = false
                            if (result.isSuccess) {
                                onLoginSuccess(email.lowercase())
                            } else {
                                errorMessage = result.exceptionOrNull()?.message ?: "Registration failed"
                            }
                        } else {
                            val result = viewModel.authenticateUser(email.lowercase(), password)
                            isLoading = false
                            if (result.isSuccess) {
                                onLoginSuccess(email.lowercase())
                            } else {
                                errorMessage = result.exceptionOrNull()?.message ?: "Login failed"
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                enabled = !isLoading,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PostmanOrange)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White)
                } else {
                    Text(if (isSignUp) "REGISTER" else "LOGIN", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
                }
            }

            if (isBiometricEnabled) {
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedButton(
                    onClick = onBiometricAuth,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PostmanOrange),
                    border = BorderStroke(1.dp, PostmanOrange)
                ) {
                    Icon(Icons.Default.Fingerprint, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Default.Face, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Fingerprint / Face ID", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            TextButton(onClick = { isSignUp = !isSignUp; errorMessage = null; phone = "" }) {
                Text(
                    if (isSignUp) "Already have an account? Login" else "Don't have an account? Sign Up",
                    color = PostmanOrange
                )
            }
                }
            }
        }
    }
}

@Composable
private fun ForgotPasswordDialog(
    viewModel: TaskViewModel,
    initialEmail: String,
    onDismiss: () -> Unit,
    onLoginSuccess: (String) -> Unit
) {
    var email by remember { mutableStateOf(initialEmail) }
    var mobile by remember { mutableStateOf("") }
    var otp by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var otpSent by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var newVisible by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val smsPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    AlertDialog(
        onDismissRequest = { if (!loading) onDismiss() },
        containerColor = Color.White,
        title = { Text("Forgot password", color = PostmanOrange, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Enter your email and India-registered mobile. We send an SMS and WhatsApp OTP. Then set New password and Confirm password.",
                    color = Color.Gray,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !loading
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it.filter { ch -> ch.isDigit() || ch == '+' }.take(13) },
                    label = { Text("Indian mobile number") },
                    placeholder = { Text("10-digit number") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    enabled = !loading
                )
                if (otpSent) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = otp,
                        onValueChange = { otp = it.filter { ch -> ch.isDigit() }.take(6) },
                        label = { Text("OTP") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        enabled = !loading
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = { Text("New password") },
                        modifier = Modifier.fillMaxWidth(),
                        visualTransformation = if (newVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { newVisible = !newVisible }) {
                                Icon(if (newVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff, null, tint = PostmanOrange)
                            }
                        },
                        singleLine = true,
                        enabled = !loading
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = { Text("Confirm password") },
                        modifier = Modifier.fillMaxWidth(),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        enabled = !loading
                    )
                }
                info?.let { Text(it, color = PostmanOrange, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp)) }
                error?.let { Text(it, color = Color.Red, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp)) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    error = null
                    info = null
                    if (!otpSent) {
                        AdminConfig.emailError(email)?.let { error = it; return@Button }
                        AdminConfig.indianPhoneError(mobile)?.let { error = it; return@Button }
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
                            smsPermission.launch(Manifest.permission.SEND_SMS)
                        }
                        loading = true
                        scope.launch {
                            val result = viewModel.startPasswordReset(context, email, mobile)
                            loading = false
                            if (result.isSuccess) {
                                otpSent = true
                                info = "OTP sent by SMS and WhatsApp. Enter OTP, new password, and confirm password."
                            } else {
                                error = result.exceptionOrNull()?.message
                            }
                        }
                    } else {
                        if (otp.length != 6) {
                            error = "Enter the 6-digit OTP"
                            return@Button
                        }
                        loading = true
                        scope.launch {
                            val result = viewModel.completePasswordReset(email, mobile, otp, newPassword, confirmPassword)
                            loading = false
                            if (result.isSuccess) {
                                onLoginSuccess(email.lowercase().trim())
                            } else {
                                error = result.exceptionOrNull()?.message
                            }
                        }
                    }
                },
                enabled = !loading,
                colors = ButtonDefaults.buttonColors(containerColor = PostmanOrange)
            ) {
                if (loading) CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                else Text(if (!otpSent) "SEND SMS / WHATSAPP" else "CHANGE PASSWORD")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !loading) { Text("Cancel", color = Color.Gray) }
        }
    )
}
