package com.techfix.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import com.techfix.app.core.designsystem.FixoraTheme
import com.techfix.app.core.designsystem.FixiBrand
import com.techfix.app.core.designsystem.FixiThemeMode
import com.techfix.app.core.designsystem.FixiAppearanceController
import com.techfix.app.core.designsystem.LocalFixiAppearance
import com.techfix.app.fixi.Fixi4VApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FixoraRoot()
        }
    }
}

@Composable
private fun FixoraRoot() {
    val context = LocalContext.current
    val preferences = remember(context) { context.getSharedPreferences("fixi_appearance", android.content.Context.MODE_PRIVATE) }
    var brand by remember { mutableStateOf(FixiBrand.fromPreference(preferences.getString("brand", null))) }
    var mode by remember { mutableStateOf(FixiThemeMode.fromPreference(preferences.getString("mode", null))) }
    val appearance = remember(brand, mode) {
        FixiAppearanceController(
            brand = brand,
            mode = mode,
            onBrandChange = { value -> brand = value; preferences.edit().putString("brand", value.name).apply() },
            onModeChange = { value -> mode = value; preferences.edit().putString("mode", value.name).apply() },
        )
    }
    val darkTheme = when (mode) {
        FixiThemeMode.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
        FixiThemeMode.LIGHT -> false
        FixiThemeMode.DARK -> true
    }
    var showSplash by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(280)
        showSplash = false
    }
    FixoraTheme(darkTheme = darkTheme, brand = brand, appearance = appearance) {
        // background, not the Surface default. Surface is the card/sheet
        // token; every Scaffold screen already sets background as its
        // container, and the auth screens have no Scaffold, so leaving the
        // default here put them on a different ground to the rest of the app.
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Crossfade(targetState = showSplash, animationSpec = tween(200), label = "splashToApp") { splash ->
                if (splash) {
                    SplashScreen()
                } else {
                    Fixi4VApp()
                }
            }
            // Chequeo de actualización al abrir (APK directa, fuera de Play Store).
            FixiUpdateDialog()
        }
    }
}

@Composable
private fun SplashScreen() {
    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(Icons.Rounded.Build, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        Text("FIXI", style = MaterialTheme.typography.headlineMedium, color = com.techfix.app.core.designsystem.FixoraTheme.primaryOnSurface)
        Text("Todas tus reparaciones, bajo control", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
    }
}
