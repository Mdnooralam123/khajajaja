package com.myra.ai.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.myra.ai.MyraViewModel
import com.myra.ai.settings.SettingsStore
import com.myra.ai.theme.MyraColors
import com.myra.ai.ui.components.OnResume
import com.myra.ai.ui.components.PageColumn
import com.myra.ai.ui.components.PageHeader
import com.myra.ai.ui.components.PrimaryButton
import com.myra.ai.ui.components.SecondaryButton
import com.myra.ai.ui.components.SectionCard
import com.myra.ai.ui.components.StatusPill
import com.myra.ai.ui.components.ToggleRow

@Composable
fun PermissionCenterScreen(vm: MyraViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val settings by vm.settings.collectAsState()

    // Bumped on every resume and after every permission prompt, so each status is read fresh.
    var tick by remember { mutableIntStateOf(0) }
    OnResume { tick++ }

    val micGranted = remember(tick) { vm.hasMicPermission() }
    val notifAccess = remember(tick) { vm.hasNotificationAccess() }
    val batteryExempt = remember(tick) {
        context.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(context.packageName) ?: false
    }
    val sttAvailable = remember(tick) { vm.isSpeechRecognitionAvailable() }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        tick++
    }

    val grantedCount = listOf(micGranted, notifAccess).count { it }

    PageColumn {
        TextButton(onClick = onBack) { Text("Back", color = MyraColors.TextMuted) }
        PageHeader(
            title = "Permission Center",
            subtitle = "$grantedCount of 2 required permissions allowed. Har permission sirf us feature ke liye maangi jati hai jise aap on karte hain.",
        )

        SectionCard(title = "Microphone", subtitle = "Enables: voice commands aur speech input.") {
            StatusRow(granted = micGranted)
            Text("Kyon: aapki awaaz sunne ke liye, sirf jab aap orb ya Start dabayein.", color = MyraColors.TextMuted, style = MaterialTheme.typography.bodySmall)
            Text("Limit: background me mic nahi sunta. Har baar tap karna hoga.", color = MyraColors.TextMuted, style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!micGranted) {
                    PrimaryButton("Grant", onClick = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) })
                }
                SecondaryButton("Open Settings", onClick = { openAppDetails(context) })
            }
        }

        SectionCard(title = "Notification access", subtitle = "Enables: notifications padhna aur bolna (aapki choice).") {
            StatusRow(granted = notifAccess)
            Text("Kyon: WhatsApp, Telegram, Gmail jaise apps ke notifications padhne ke liye. Android ye sirf system settings se deta hai.", color = MyraColors.TextMuted, style = MaterialTheme.typography.bodySmall)
            Text("Limit: Android sab notifications deta hai, lekin MYRA sirf wahi padhta hai jo aap allow karein. Har message padhne ki guarantee nahi.", color = MyraColors.TextMuted, style = MaterialTheme.typography.bodySmall)
            SecondaryButton("Open Notification access", onClick = {
                openSystemAction(context, Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            })
            ToggleRow(
                title = "Read notifications",
                description = "Access on hone ke baad bhi ye off ho to kuch nahi padha jayega.",
                checked = settings.readNotifications,
                onCheckedChange = { vm.setFlag(SettingsStore.Keys.READ_NOTIFICATIONS, it) },
            )
        }

        SectionCard(title = "Speech recognition", subtitle = "Enables: speech-to-text. Device ki speech service par depend karta hai.") {
            StatusRow(granted = sttAvailable, grantedText = "Available", deniedText = "Unavailable")
            if (!sttAvailable) {
                Text("Google speech service install/enable karein, phir dobara kholen.", color = MyraColors.TextMuted, style = MaterialTheme.typography.bodySmall)
            }
        }

        SectionCard(title = "Battery optimization (optional)", subtitle = "Enables: background me stable rehna. Zaroori nahi hai.") {
            StatusRow(granted = batteryExempt, grantedText = "Exempt", deniedText = "Restricted")
            Text("Consequence: exemption se battery zyada use ho sakti hai. Aap decide karein.", color = MyraColors.TextMuted, style = MaterialTheme.typography.bodySmall)
            SecondaryButton("Open battery settings", onClick = {
                openSystemAction(context, Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            })
        }

        SectionCard(title = "Not in this build", subtitle = "Ye permissions maangi hi nahi jati, kyunki ye features shamil nahi hain.") {
            listOf(
                "Accessibility automation",
                "Contacts, calls, SMS",
                "Calendar, location, camera, Bluetooth",
                "Exact alarms and reminders",
                "Display over other apps",
            ).forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(item, color = MyraColors.TextPrimary, style = MaterialTheme.typography.bodyMedium)
                    StatusPill("Not requested", MyraColors.TextMuted)
                }
            }
        }

        Text(
            "Android permission deny kar sakta hai. Special access (notification, battery) sirf system settings se milta hai.",
            color = MyraColors.TextMuted,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun StatusRow(
    granted: Boolean,
    grantedText: String = "Allowed",
    deniedText: String = "Not allowed",
) {
    StatusPill(
        text = if (granted) grantedText else deniedText,
        color = if (granted) MyraColors.Turquoise else MyraColors.Warning,
    )
}

private fun openAppDetails(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

private fun openSystemAction(context: Context, action: String) {
    val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}
