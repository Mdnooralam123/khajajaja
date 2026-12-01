package com.myra.ai.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.Modifier
import com.myra.ai.MyraViewModel
import com.myra.ai.theme.MyraColors
import com.myra.ai.ui.screens.ChatScreen
import com.myra.ai.ui.screens.DiscoverScreen
import com.myra.ai.ui.screens.HomeScreen
import com.myra.ai.ui.screens.PermissionCenterScreen
import com.myra.ai.ui.screens.SettingsScreen
import com.myra.ai.ui.screens.VoiceScreen

enum class MyraTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Filled.Home),
    CHAT("Chat", Icons.Filled.Email),
    VOICE("Voice", Icons.Filled.PlayArrow),
    DISCOVER("Discover", Icons.Filled.Search),
    SETTINGS("Settings", Icons.Filled.Settings),
}

@Composable
fun MyraApp(vm: MyraViewModel) {
    var tab by rememberSaveable { mutableStateOf(MyraTab.HOME) }
    var showPermissions by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        containerColor = MyraColors.Background,
        bottomBar = {
            NavigationBar(containerColor = MyraColors.Surface) {
                MyraTab.entries.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = {
                            tab = item
                            showPermissions = false
                        },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MyraColors.Crimson,
                            selectedTextColor = MyraColors.TextPrimary,
                            indicatorColor = MyraColors.Card,
                            unselectedIconColor = MyraColors.TextMuted,
                            unselectedTextColor = MyraColors.TextMuted,
                        ),
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MyraColors.Background),
        ) {
            if (showPermissions) {
                PermissionCenterScreen(vm = vm, onBack = { showPermissions = false })
            } else {
                when (tab) {
                    MyraTab.HOME -> HomeScreen(
                        vm = vm,
                        onOpenPermissions = { showPermissions = true },
                        onOpenVoice = { tab = MyraTab.VOICE },
                    )
                    MyraTab.CHAT -> ChatScreen(vm = vm)
                    MyraTab.VOICE -> VoiceScreen(vm = vm)
                    MyraTab.DISCOVER -> DiscoverScreen(vm = vm)
                    MyraTab.SETTINGS -> SettingsScreen(vm = vm, onOpenPermissions = { showPermissions = true })
                }
            }
        }
    }
}
