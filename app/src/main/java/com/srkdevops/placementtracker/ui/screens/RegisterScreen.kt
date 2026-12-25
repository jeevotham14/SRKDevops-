package com.srkdevops.placementtracker.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.srkdevops.placementtracker.ui.components.LabeledFormField
import com.srkdevops.placementtracker.ui.components.PageHeader
import com.srkdevops.placementtracker.ui.model.UserRole
import com.srkdevops.placementtracker.ui.theme.AppBackground
import com.srkdevops.placementtracker.ui.theme.CardBorder
import com.srkdevops.placementtracker.ui.theme.CardWhite
import com.srkdevops.placementtracker.ui.theme.IndigoPrimary
import com.srkdevops.placementtracker.ui.theme.InputBackground
import com.srkdevops.placementtracker.ui.theme.InputBorder
import com.srkdevops.placementtracker.ui.theme.LavenderInfoBg
import com.srkdevops.placementtracker.ui.theme.PurpleSoft
import com.srkdevops.placementtracker.ui.theme.RedAccent
import com.srkdevops.placementtracker.ui.theme.RedSoft
import com.srkdevops.placementtracker.ui.theme.TextMuted
import com.srkdevops.placementtracker.ui.theme.TextPrimary
import com.srkdevops.placementtracker.ui.theme.TextSecondary

/**
 * Registration page: Name, Mail, Phone Number, Role (Admin / Coordinator), Admin Email/Code (for Coordinator),
 * Create Password, Confirm Password, with strict client + server validation.
 */
@Composable
fun RegisterScreen(
    isLoading: Boolean,
    errorMessage: String?,
    onBackToLogin: () -> Unit,
    onRegisterSubmit: (
        name: String,
        email: String,
        phone: String,
        password: String,
        confirmPassword: String,
        role: UserRole,
        adminIdentifier: String
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(UserRole.COORDINATOR) }
    var adminIdentifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val displayedError = localError ?: errorMessage

    Scaffold(
        containerColor = AppBackground,
        topBar = {
            PageHeader(
                title = "Create Account",
                onBackClick = onBackToLogin
            )
        },
        bottomBar = {
            Surface(color = CardWhite, shadowElevation = 8.dp) {
                Column(modifier = Modifier.navigationBarsPadding().imePadding()) {
                    HorizontalDivider(color = CardBorder)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Button(
                            onClick = {
                                val err = validateRegistration(
                                    name = name,
                                    email = email,
                                    phone = phone,
                                    password = password,
                                    confirmPassword = confirmPassword,
                                    role = role,
                                    adminIdentifier = adminIdentifier
                                )
                                if (err != null) {
                                    localError = err
                                } else {
                                    localError = null
                                    onRegisterSubmit(
                                        name,
                                        email,
                                        phone,
                                        password,
                                        confirmPassword,
                                        role,
                                        adminIdentifier
                                    )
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
                                .height(48.dp)
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = CardWhite,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Text(
                                    text = "Register as ${role.label}",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CardWhite,
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    Text(
                        text = "Register Role",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UserRole.entries.forEach { option ->
                            val selected = role == option
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        role = option
                                        localError = null
                                    },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) PurpleSoft else InputBackground,
                                border = BorderStroke(1.dp, if (selected) IndigoPrimary else CardBorder)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = option.label,
                                        color = if (selected) IndigoPrimary else TextSecondary,
                                        fontSize = 13.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    LabeledFormField(
                        label = "Full Name",
                        required = true,
                        value = name,
                        onValueChange = {
                            name = it
                            localError = null
                        },
                        placeholder = "Enter your full name"
                    )

                    LabeledFormField(
                        label = "Email",
                        required = true,
                        value = email,
                        onValueChange = {
                            email = it
                            localError = null
                        },
                        placeholder = "name@company.com",
                        keyboardType = KeyboardType.Email
                    )

                    LabeledFormField(
                        label = "Phone Number",
                        required = true,
                        value = phone,
                        onValueChange = {
                            phone = it
                            localError = null
                        },
                        placeholder = "10-digit mobile number",
                        keyboardType = KeyboardType.Phone
                    )

                    if (role == UserRole.COORDINATOR) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = LavenderInfoBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Enter your Admin's registered Email or Admin Code (e.g. SRK-A1B2C3) to link your Coordinator account.",
                                color = IndigoPrimary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(12.dp)
                            )
                        }

                        LabeledFormField(
                            label = "Admin Email or Admin Code",
                            required = true,
                            value = adminIdentifier,
                            onValueChange = {
                                adminIdentifier = it
                                localError = null
                            },
                            placeholder = "admin@team.com or SRK-XXXXXX"
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = LavenderInfoBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Registering as Admin generates a unique Admin Code you can share with your Coordinators.",
                                color = IndigoPrimary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    PasswordLabeledField(
                        label = "Create Password",
                        value = password,
                        onValueChange = {
                            password = it
                            localError = null
                        },
                        visible = showPassword,
                        onToggleVisible = { showPassword = !showPassword },
                        placeholder = "Min 8 chars, upper, lower, digit & symbol"
                    )

                    PasswordLabeledField(
                        label = "Confirm Password",
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = it
                            localError = null
                        },
                        visible = showConfirm,
                        onToggleVisible = { showConfirm = !showConfirm },
                        placeholder = "Re-enter password"
                    )

                    if (!displayedError.isNullOrBlank()) {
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
                }
            }
        }
    }
}

@Composable
private fun PasswordLabeledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    visible: Boolean,
    onToggleVisible: () -> Unit,
    placeholder: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = buildAnnotatedString {
                append(label)
                append(" ")
                withStyle(SpanStyle(color = RedAccent)) { append("*") }
            },
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, color = TextMuted, fontSize = 13.sp) },
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = onToggleVisible) {
                    Icon(
                        imageVector = if (visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = "Toggle password",
                        tint = TextSecondary
                    )
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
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
    }
}

private fun validateRegistration(
    name: String,
    email: String,
    phone: String,
    password: String,
    confirmPassword: String,
    role: UserRole,
    adminIdentifier: String
): String? {
    if (name.trim().length < 2) return "Name must be at least 2 characters."
    if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
        return "Please enter a valid email address."
    }
    val digits = phone.replace(Regex("[\\s\\-()]"), "")
    if (!Regex("^\\+?[0-9]{10,15}$").matches(digits)) {
        return "Phone number must contain 10 to 15 digits."
    }
    if (role == UserRole.COORDINATOR && adminIdentifier.trim().isEmpty()) {
        return "Coordinators must enter their Admin Email or Admin Code."
    }
    if (password.length < 8) return "Password must be at least 8 characters."
    if (!password.any { it.isUpperCase() }) return "Password must include an uppercase letter."
    if (!password.any { it.isLowerCase() }) return "Password must include a lowercase letter."
    if (!password.any { it.isDigit() }) return "Password must include a number."
    if (password.all { it.isLetterOrDigit() }) return "Password must include a special character."
    if (password != confirmPassword) return "Passwords do not match."
    return null
}
