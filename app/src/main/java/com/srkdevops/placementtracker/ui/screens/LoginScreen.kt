package com.srkdevops.placementtracker.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.srkdevops.placementtracker.ui.components.CloudInfinityLogo
import com.srkdevops.placementtracker.ui.model.UserRole
import com.srkdevops.placementtracker.ui.theme.CardBorder
import com.srkdevops.placementtracker.ui.theme.CardWhite
import com.srkdevops.placementtracker.ui.theme.HeaderSubtitle
import com.srkdevops.placementtracker.ui.theme.IndigoPrimary
import com.srkdevops.placementtracker.ui.theme.InputBackground
import com.srkdevops.placementtracker.ui.theme.InputBorder
import com.srkdevops.placementtracker.ui.theme.NavyDeep
import com.srkdevops.placementtracker.ui.theme.NavyHeader
import com.srkdevops.placementtracker.ui.theme.NavySurface
import com.srkdevops.placementtracker.ui.theme.PurpleSoft
import com.srkdevops.placementtracker.ui.theme.RedAccent
import com.srkdevops.placementtracker.ui.theme.RedSoft
import com.srkdevops.placementtracker.ui.theme.TextMuted
import com.srkdevops.placementtracker.ui.theme.TextPrimary
import com.srkdevops.placementtracker.ui.theme.TextSecondary

/**
 * Screen 1: Team Login with JWT authentication, role selector, validation, server config, and Register link.
 */
@Composable
fun LoginScreen(
    serverUrl: String,
    isLoading: Boolean,
    errorMessage: String?,
    onServerUrlChange: (String) -> Unit,
    onLoginClick: (email: String, password: String, role: UserRole) -> Unit,
    onGoToRegister: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var selectedRole by remember { mutableStateOf(UserRole.COORDINATOR) }
    var localError by remember { mutableStateOf<String?>(null) }
    var showServerDialog by remember { mutableStateOf(false) }

    val displayedError = localError ?: errorMessage

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(NavyDeep, NavyHeader, NavySurface)
                )
            )
            .statusBarsPadding()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            IconButton(
                onClick = { showServerDialog = true },
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Server Settings",
                    tint = HeaderSubtitle
                )
            }
        }

        CloudInfinityLogo(modifier = Modifier.size(60.dp))

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "SRK DevOps Team",
            color = CardWhite,
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = "Placement Tracker",
            color = HeaderSubtitle,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Student Placement Operations",
            color = HeaderSubtitle.copy(alpha = 0.78f),
            fontSize = 12.sp
        )

        Spacer(modifier = Modifier.height(14.dp))

        LaptopDeskIllustration(
            modifier = Modifier
                .width(170.dp)
                .height(90.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = true),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = CardWhite,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 22.dp)
            ) {
                Text(
                    text = "Team Login",
                    color = TextPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UserRole.entries.forEach { role ->
                        val active = selectedRole == role
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    selectedRole = role
                                    localError = null
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) PurpleSoft else InputBackground,
                            border = BorderStroke(1.dp, if (active) IndigoPrimary else CardBorder)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = role.label,
                                    color = if (active) IndigoPrimary else TextSecondary,
                                    fontSize = 13.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        localError = null
                    },
                    placeholder = { Text("Email address", color = TextMuted, fontSize = 14.sp) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = null,
                            tint = TextSecondary
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CardWhite,
                        unfocusedContainerColor = InputBackground,
                        focusedBorderColor = IndigoPrimary,
                        unfocusedBorderColor = InputBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        localError = null
                    },
                    placeholder = { Text("Password", color = TextMuted, fontSize = 14.sp) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = TextSecondary
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = "Toggle password",
                                tint = TextSecondary
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CardWhite,
                        unfocusedContainerColor = InputBackground,
                        focusedBorderColor = IndigoPrimary,
                        unfocusedBorderColor = InputBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                if (!displayedError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = RedSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = displayedError,
                            color = RedAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = {
                        val trimmedEmail = email.trim()
                        when {
                            !android.util.Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches() -> {
                                localError = "Please enter a valid email address."
                            }
                            password.isBlank() -> {
                                localError = "Please enter your password."
                            }
                            else -> {
                                localError = null
                                onLoginClick(trimmedEmail, password, selectedRole)
                            }
                        }
                    },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = IndigoPrimary,
                        contentColor = CardWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = CardWhite,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text(
                            text = "Login as ${selectedRole.label}",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "New team member? ",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "Register here",
                        color = IndigoPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable(onClick = onGoToRegister)
                    )
                }
            }
        }
    }

    if (showServerDialog) {
        var editedUrl by remember { mutableStateOf(serverUrl) }
        AlertDialog(
            onDismissRequest = { showServerDialog = false },
            containerColor = CardWhite,
            title = { Text("Backend Server URL", fontWeight = FontWeight.Bold, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Use http://127.0.0.1:4000 for USB (adb reverse), http://10.0.2.2:4000 for Emulator, or your PC LAN IP for Wi-Fi.",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    OutlinedTextField(
                        value = editedUrl,
                        onValueChange = { editedUrl = it },
                        singleLine = true,
                        label = { Text("API Base URL") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onServerUrlChange(editedUrl)
                        showServerDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showServerDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun LaptopDeskIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawRoundRect(
            color = Color(0xFF0A0F33),
            topLeft = Offset(w * 0.08f, h * 0.84f),
            size = Size(w * 0.84f, h * 0.10f),
            cornerRadius = CornerRadius(12f, 12f)
        )
        drawRoundRect(
            color = Color(0xFF93C5FD),
            topLeft = Offset(w * 0.22f, h * 0.12f),
            size = Size(w * 0.46f, h * 0.54f),
            cornerRadius = CornerRadius(14f, 14f)
        )
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFF2563EB), Color(0xFF4F46E5))),
            topLeft = Offset(w * 0.245f, h * 0.16f),
            size = Size(w * 0.41f, h * 0.46f),
            cornerRadius = CornerRadius(10f, 10f)
        )

        val infPath = Path().apply {
            val cx = w * 0.45f
            val cy = h * 0.39f
            moveTo(cx - w * 0.06f, cy)
            cubicTo(cx - w * 0.09f, cy - h * 0.10f, cx - w * 0.02f, cy - h * 0.10f, cx, cy)
            cubicTo(cx + w * 0.02f, cy + h * 0.10f, cx + w * 0.09f, cy + h * 0.10f, cx + w * 0.06f, cy)
            cubicTo(cx + w * 0.04f, cy - h * 0.07f, cx + w * 0.01f, cy - h * 0.03f, cx, cy)
        }
        drawPath(
            path = infPath,
            color = Color.White.copy(alpha = 0.9f),
            style = Stroke(width = 4f, cap = StrokeCap.Round)
        )

        val basePath = Path().apply {
            moveTo(w * 0.22f, h * 0.67f)
            lineTo(w * 0.68f, h * 0.67f)
            lineTo(w * 0.77f, h * 0.84f)
            lineTo(w * 0.13f, h * 0.84f)
            close()
        }
        drawPath(path = basePath, color = Color(0xFFCBD5E1))

        drawRoundRect(
            color = Color(0xFF38BDF8),
            topLeft = Offset(w * 0.79f, h * 0.67f),
            size = Size(w * 0.09f, h * 0.17f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawOval(
            color = Color(0xFF22C55E),
            topLeft = Offset(w * 0.77f, h * 0.48f),
            size = Size(w * 0.065f, h * 0.20f)
        )
        drawOval(
            color = Color(0xFF4ADE80),
            topLeft = Offset(w * 0.825f, h * 0.51f),
            size = Size(w * 0.065f, h * 0.18f)
        )
    }
}
