package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.security.ThemePreferences
import com.example.ui.screens.AdminShell
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.AdminViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initialMode = ThemePreferences(this).loadThemeMode()
        applySystemBarStyle(initialMode.isDark)

        setContent {
            val viewModel: AdminViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(state.themeMode) {
                applySystemBarStyle(state.themeMode.isDark)
            }

            MyApplicationTheme(themeMode = state.themeMode) {
                AdminShell(state = state, viewModel = viewModel)
            }
        }
    }

    private fun applySystemBarStyle(isDark: Boolean) {
        val barStyle = if (isDark) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
    }
}
