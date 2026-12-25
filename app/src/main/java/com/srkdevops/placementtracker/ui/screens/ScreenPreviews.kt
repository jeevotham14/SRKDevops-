package com.srkdevops.placementtracker.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.srkdevops.placementtracker.ui.theme.PlacementTrackerTheme

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun LoginScreenPreview() {
    PlacementTrackerTheme {
        LoginScreen(
            serverUrl = "http://127.0.0.1:4000",
            isLoading = false,
            errorMessage = null,
            onServerUrlChange = {},
            onLoginClick = { _, _, _ -> },
            onGoToRegister = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun RegisterScreenPreview() {
    PlacementTrackerTheme {
        RegisterScreen(
            isLoading = false,
            errorMessage = null,
            onBackToLogin = {},
            onRegisterSubmit = { _, _, _, _, _, _, _ -> }
        )
    }
}
