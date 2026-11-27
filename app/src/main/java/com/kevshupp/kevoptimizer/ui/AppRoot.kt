package com.kevshupp.kevoptimizer.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kevshupp.kevoptimizer.MainViewModel
import com.kevshupp.kevoptimizer.R
import kotlinx.coroutines.delay

private enum class Tab(val label: String, val vector: ImageVector? = null, @DrawableRes val res: Int = 0) {
    Home("Inicio", Icons.Default.Home),
    Clean("Limpieza", res = R.drawable.ic_nav_clean),
    Files("Archivos", res = R.drawable.ic_nav_files),
    Apps("Apps", res = R.drawable.ic_nav_apps),
    Settings("Ajustes", Icons.Default.Settings)
}

@Composable
fun AppRoot(vm: MainViewModel = viewModel()) {
    var tab by rememberSaveable { mutableStateOf(Tab.Home) }
    val cs = MaterialTheme.colorScheme
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refreshPerms() }
    LaunchedEffect(vm.message) { if (vm.message != null) { delay(4000); vm.message = null } }

    UpdateDialog(vm)

    // Sin esto, el texto fuera de un Surface sale negro sobre el fondo oscuro
    CompositionLocalProvider(LocalContentColor provides cs.onBackground) {
        Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(cs.primary.copy(alpha = 0.12f), cs.background, cs.background)))) {
            Box(Modifier.weight(1f)) {
                Crossfade(tab, animationSpec = tween(140), label = "tab") { t ->
                    when (t) {
                        Tab.Home -> HomeScreen(vm)
                        Tab.Clean -> CleanScreen(vm)
                        Tab.Files -> FilesScreen(vm)
                        Tab.Apps -> AppsScreen(vm)
                        Tab.Settings -> SettingsScreen(vm)
                    }
                }
                vm.message?.let {
                    Text(
                        it, color = cs.onPrimaryContainer,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
                            .background(cs.primaryContainer, RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
            NavigationBar(containerColor = cs.surface.copy(alpha = 0.7f)) {
                Tab.entries.forEach {
                    NavigationBarItem(
                        selected = tab == it, onClick = { tab = it },
                        icon = { if (it.vector != null) Icon(it.vector, it.label) else Icon(painterResource(it.res), it.label) },
                        label = { Text(it.label, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(indicatorColor = cs.primary.copy(alpha = 0.2f), selectedIconColor = cs.primary, selectedTextColor = cs.primary)
                    )
                }
            }
        }
    }
}
