package com.myra.ai.ui.screens

import android.content.pm.PackageManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.myra.ai.MyraViewModel
import com.myra.ai.settings.SettingsStore
import com.myra.ai.smart.ModeId
import com.myra.ai.smart.ModePolicy
import com.myra.ai.theme.MyraColors
import com.myra.ai.ui.components.PageColumn
import com.myra.ai.ui.components.PageHeader
import com.myra.ai.ui.components.SecondaryButton
import com.myra.ai.ui.components.SectionCard
import com.myra.ai.ui.components.StatusPill
import com.myra.ai.ui.components.ToggleRow

private val languages = listOf(
    "en-IN" to "English (India)",
    "hi-IN" to "Hindi",
    "en-US" to "English (US)",
)

@Composable
fun SettingsScreen(vm: MyraViewModel, onOpenPermissions: () -> Unit) {
    val context = LocalContext.current
    val settings by vm.settings.collectAsState()
    var confirmClear by remember { mutableStateOf(false) }

    PageColumn {
        PageHeader(title = "Settings", subtitle = "Har setting turant save hoti hai aur asar karti hai.")

        SectionCard(title = "Language") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                languages.forEach { (tag, label) ->
                    FilterChip(
                        selected = settings.language == tag,
                        onClick = { vm.setLanguage(tag) },
                        label = { Text(label) },
                    )
                }
            }
        }

        SectionCard(title = "Notification reader", subtitle = "Notification access system me dena hota hai. Yahan chune ki kaun se apps padhe jayein.") {
            ToggleRow(
                title = "Read notifications",
                description = "Master switch. Off hone par koi notification nahi padha jayega.",
                checked = settings.readNotifications,
                onCheckedChange = { vm.setFlag(SettingsStore.Keys.READ_NOTIFICATIONS, it) },
            )
            ToggleRow(
                title = "Read WhatsApp",
                description = "WhatsApp aur WhatsApp Business.",
                checked = settings.readWhatsApp,
                onCheckedChange = { vm.setFlag(SettingsStore.Keys.READ_WHATSAPP, it) },
                enabled = settings.readNotifications,
            )
            ToggleRow(
                title = "Read Telegram",
                description = "Telegram ke notifications.",
                checked = settings.readTelegram,
                onCheckedChange = { vm.setFlag(SettingsStore.Keys.READ_TELEGRAM, it) },
                enabled = settings.readNotifications,
            )
            ToggleRow(
                title = "Read Gmail",
                description = "Gmail notifications. Email content ko MYRA reply nahi karta.",
                checked = settings.readGmail,
                onCheckedChange = { vm.setFlag(SettingsStore.Keys.READ_GMAIL, it) },
                enabled = settings.readNotifications,
            )
            ToggleRow(
                title = "Other supported apps",
                description = "Baaki apps ke notifications.",
                checked = settings.readOtherApps,
                onCheckedChange = { vm.setFlag(SettingsStore.Keys.READ_OTHER, it) },
                enabled = settings.readNotifications,
            )
            ToggleRow(
                title = "Private notification mode",
                description = "On: sirf app ka naam bolega, message ka content nahi.",
                checked = settings.privateNotificationMode,
                onCheckedChange = { vm.setFlag(SettingsStore.Keys.PRIVATE_MODE, it) },
            )
            SecondaryButton("Open Permission Center", onClick = onOpenPermissions)
        }

        SectionCard(title = "Smart modes", subtitle = "Ek waqt me sirf ek mode on ho sakta hai.") {
            ModeId.entries.forEach { mode ->
                val active = settings.activeMode == mode
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ToggleRow(
                        title = mode.label,
                        description = modeRules(mode),
                        checked = active,
                        onCheckedChange = { vm.setMode(mode, it) },
                    )
                    StatusPill(
                        if (active) "Active" else "Off",
                        if (active) MyraColors.Turquoise else MyraColors.TextMuted,
                    )
                }
            }
        }

        SectionCard(title = "Privacy & intelligence") {
            ToggleRow(
                title = "Read OTP automatically",
                description = "OTP sensitive hai. Is build me ye feature shamil nahi hai.",
                checked = false,
                onCheckedChange = {},
                enabled = false,
            )
            ToggleRow(
                title = "Auto reply",
                description = "Automatic replies is build me unavailable hain.",
                checked = false,
                onCheckedChange = {},
                enabled = false,
            )
            ToggleRow(
                title = "Disable AI cloud processing",
                description = "Abhi koi cloud AI provider configured nahi hai.",
                checked = true,
                onCheckedChange = {},
                enabled = false,
            )
            SecondaryButton("Clear local activity", onClick = { confirmClear = true })
        }

        SectionCard(title = "API & cloud") {
            StatusPill("Not configured", MyraColors.Warning)
            Text(
                "Cloud AI provider next build me. Abhi chat local commands chalata hai, koi fake AI jawab nahi deta.",
                color = MyraColors.TextMuted,
                style = MaterialTheme.typography.bodySmall,
            )
        }

        SectionCard(title = "Other features") {
            listOf(
                "Voice authentication",
                "Wake word",
                "Call assistant",
                "PC connect",
                "License activation & subscription",
                "Account & cloud sync",
            ).forEach { name ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(name, color = MyraColors.TextPrimary, style = MaterialTheme.typography.bodyLarge)
                    StatusPill("Unavailable in this build", MyraColors.TextMuted)
                }
            }
        }

        SectionCard(title = "About & update") {
            Text("Version ${appVersion(context.packageManager, context.packageName)}", color = MyraColors.TextPrimary, style = MaterialTheme.typography.bodyMedium)
            Text(
                "Update source configured nahi hai. Naya APK build karke install karein. MYRA kisi bhi file ko silently download ya install nahi karta.",
                color = MyraColors.TextMuted,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Local activity clear karein?") },
            text = { Text("Chat history aur notification history is device se mit jayegi. Settings nahi badlenge.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.clearLocalActivity()
                    confirmClear = false
                }) { Text("Clear", color = MyraColors.Crimson) }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } },
        )
    }
}

private fun modeRules(mode: ModeId): String = when (mode) {
    ModeId.DRIVING -> "WhatsApp/Telegram/Gmail aur urgent notifications bolega. Baaki chup rahega."
    ModeId.SLEEP -> "MYRA ki awaaz bilkul band. Notification bolna band."
    ModeId.WORK -> "Notifications normal bolega. Priority app-wise filter abhi nahi hai."
    ModeId.GAME -> "Sirf urgent notifications bolega. Game screen analysis unavailable hai."
}

private fun appVersion(pm: PackageManager, pkg: String): String =
    runCatching { pm.getPackageInfo(pkg, 0).versionName }.getOrNull() ?: "unknown"
