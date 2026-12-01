package com.myra.ai.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import com.myra.ai.MyraViewModel
import com.myra.ai.notifications.MyraNotificationListener
import com.myra.ai.theme.MyraColors
import com.myra.ai.ui.components.PageColumn
import com.myra.ai.ui.components.PageHeader
import com.myra.ai.ui.components.PrimaryButton
import com.myra.ai.ui.components.SecondaryButton
import com.myra.ai.ui.components.SectionCard
import com.myra.ai.ui.components.StatusPill
import com.myra.ai.ui.components.rememberResumeTick
import java.time.LocalTime

@Composable
fun HomeScreen(
    vm: MyraViewModel,
    onOpenPermissions: () -> Unit,
    onOpenVoice: () -> Unit,
) {
    val context = LocalContext.current
    val tick = rememberResumeTick()
    val settings by vm.settings.collectAsState()
    val log by vm.log.collectAsState()
    val listening by vm.listening.collectAsState()
    val speaking by vm.speaking.collectAsState()
    val notifications by vm.notifications.collectAsState()
    val installed by vm.installedApps.collectAsState()
    val voiceError by vm.voiceError.collectAsState()

    LaunchedEffect(Unit) { vm.refreshApps() }

    val micGranted = remember(tick) { vm.hasMicPermission() }
    val notifAccess = remember(tick) { vm.hasNotificationAccess() }
    val batteryExempt = remember(tick) {
        val pm = context.getSystemService(PowerManager::class.java)
        pm?.isIgnoringBatteryOptimizations(context.packageName) ?: false
    }
    val sttAvailable = remember { vm.isSpeechRecognitionAvailable() }

    val requiredDone = listOf(micGranted, notifAccess).count { it }

    val statusText = when {
        listening -> "Sun raha hoon..."
        speaking -> "Bol raha hoon..."
        else -> "Ready"
    }
    val recentUserMessages = log.filter { it.fromUser }.takeLast(3).reversed()
    val favoriteApps = installed.orEmpty().filter { it.packageName in settings.favorites }

    PageColumn {
        PageHeader(
            title = "MYRA AI ULTRA",
            subtitle = greeting(),
        )

        SectionCard(title = "Assistant status") {
            Text(statusText, style = MaterialTheme.typography.titleLarge, color = MyraColors.TextPrimary, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPill(if (micGranted) "Mic: allowed" else "Mic: not allowed", if (micGranted) MyraColors.Turquoise else MyraColors.Warning)
                StatusPill(if (sttAvailable) "Speech: ready" else "Speech: unavailable", if (sttAvailable) MyraColors.Turquoise else MyraColors.Warning)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPill(
                    if (settings.activeMode != null) settings.activeMode!!.label else "Smart mode: off",
                    if (settings.activeMode != null) MyraColors.Purple else MyraColors.TextMuted,
                )
                StatusPill(if (notifAccess) "Notifications: on" else "Notifications: off", if (notifAccess) MyraColors.Turquoise else MyraColors.TextMuted)
            }
            voiceError?.let { Text(it, color = MyraColors.Warning, style = MaterialTheme.typography.bodySmall) }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (listening) {
                    PrimaryButton("Stop listening", onClick = { vm.stopListening() })
                } else {
                    PrimaryButton("Start listening", onClick = {
                        vm.startListening()
                        onOpenVoice()
                    })
                }
            }
        }

        SectionCard(title = "Permission summary", subtitle = "$requiredDone of 2 required permissions done") {
            SecondaryButton("Open Permission Center", onClick = onOpenPermissions)
        }

        SectionCard(title = "Privacy indicator") {
            Text(
                text = "Microphone: " + if (listening) "listening now" else "off",
                color = if (listening) MyraColors.Crimson else MyraColors.TextMuted,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = "Notification reading: " + if (notifAccess && settings.readNotifications) "active" else "off",
                color = if (notifAccess && settings.readNotifications) MyraColors.Crimson else MyraColors.TextMuted,
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        SectionCard(title = "Recent conversations") {
            if (recentUserMessages.isEmpty()) {
                Text("Abhi koi command nahi diya gaya.", color = MyraColors.TextMuted, style = MaterialTheme.typography.bodyMedium)
            } else {
                recentUserMessages.forEach { entry ->
                    Text(entry.text, color = MyraColors.TextPrimary, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        SectionCard(title = "Recent notifications", subtitle = if (settings.readNotifications) null else "Notification reading band hai.") {
            if (notifications.isEmpty()) {
                Text("Koi notification record nahi hua.", color = MyraColors.TextMuted, style = MaterialTheme.typography.bodyMedium)
            } else {
                notifications.take(3).forEach { event ->
                    Text(
                        text = if (event.title.isEmpty()) "${event.appLabel} (content hidden)" else "${event.appLabel}: ${event.title}",
                        color = MyraColors.TextPrimary,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        SectionCard(title = "Quick launch", subtitle = "Favorites Discover tab se add karein.") {
            if (favoriteApps.isEmpty()) {
                Text("Koi favorite app nahi hai.", color = MyraColors.TextMuted, style = MaterialTheme.typography.bodyMedium)
            } else {
                favoriteApps.forEach { app ->
                    SecondaryButton("Open ${app.label}", onClick = { vm.launchPackage(app.packageName) })
                }
            }
        }

        SectionCard(title = "Today's reminders") {
            StatusPill("Unavailable in this build", MyraColors.TextMuted)
            Text(
                "Reminders ka storage aur scheduler is build me shamil nahi hai.",
                color = MyraColors.TextMuted,
                style = MaterialTheme.typography.bodySmall,
            )
        }

        SectionCard(title = "Battery optimization") {
            Text(
                text = if (batteryExempt) "MYRA battery restrictions se bahar hai." else "Battery saver background listening band kar sakta hai.",
                color = MyraColors.TextPrimary,
                style = MaterialTheme.typography.bodyMedium,
            )
            SecondaryButton("Open battery settings", onClick = {
                val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(intent) }
            })
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Current time: " + LocalTime.now().toString().take(5),
                color = MyraColors.TextMuted,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

private fun greeting(): String {
    val hour = LocalTime.now().hour
    return when (hour) {
        in 5..11 -> "Good morning. Aaj kya karein?"
        in 12..16 -> "Namaste. Kya madad chahiye?"
        in 17..21 -> "Good evening. Bataiye kya karna hai?"
        else -> "Itni raat ho gayi. Sirf zaroori kaam."
    }
}
