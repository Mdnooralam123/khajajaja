package com.myra.ai.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.myra.ai.MyraViewModel
import com.myra.ai.theme.MyraColors
import com.myra.ai.ui.components.PageColumn
import com.myra.ai.ui.components.PageHeader
import com.myra.ai.ui.components.PrimaryButton
import com.myra.ai.ui.components.SecondaryButton
import com.myra.ai.ui.components.SectionCard
import com.myra.ai.ui.components.VoiceOrb

private val languageOptions = listOf(
    "en-IN" to "English (India)",
    "hi-IN" to "Hindi",
    "en-US" to "English (US)",
)

@Composable
fun VoiceScreen(vm: MyraViewModel) {
    val settings by vm.settings.collectAsState()
    val listening by vm.listening.collectAsState()
    val partial by vm.partialText.collectAsState()
    val speaking by vm.speaking.collectAsState()
    val voiceError by vm.voiceError.collectAsState()

    PageColumn {
        PageHeader(title = "Voice Assistant", subtitle = "Tap the orb and speak. Ya Chat tab me type karein.")

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            VoiceOrb(
                listening = listening,
                onClick = { if (listening) vm.stopListening() else vm.startListening() },
            )
            Text(
                text = when {
                    listening -> "Sun raha hoon..."
                    speaking -> "Bol raha hoon..."
                    else -> "Tap karke bolein"
                },
                color = MyraColors.TextPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }

        SectionCard(title = "Recognized text") {
            Text(
                text = partial.ifEmpty { "Abhi kuch recognize nahi hua." },
                color = if (partial.isEmpty()) MyraColors.TextMuted else MyraColors.TextPrimary,
                style = MaterialTheme.typography.bodyLarge,
            )
            voiceError?.let { Text(it, color = MyraColors.Warning, style = MaterialTheme.typography.bodySmall) }
        }

        SectionCard(title = "Controls") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (listening) {
                    PrimaryButton("Stop listening", onClick = { vm.stopListening() })
                } else {
                    PrimaryButton("Start listening", onClick = { vm.startListening() })
                }
                SecondaryButton("Stop speaking", onClick = { vm.stopSpeaking() }, enabled = speaking)
            }
            SecondaryButton("Test voice", onClick = { vm.testVoice() })
        }

        SectionCard(title = "Language", subtitle = "Hinglish ke liye English (India) chuniye.") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                languageOptions.forEach { (tag, label) ->
                    FilterChip(
                        selected = settings.language == tag,
                        onClick = { vm.setLanguage(tag) },
                        label = { Text(label) },
                    )
                }
            }
        }

        SpeechSliders(vm = vm, rate = settings.speechRate, pitch = settings.pitch)

        SectionCard(title = "Volume", subtitle = "MYRA ki awaaz phone ke media volume se chalti hai. Volume buttons use karein.") {
            Text("Mute ke liye Sleep mode on karein ya \"Voice band karo\" bolein.", color = MyraColors.TextMuted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun SpeechSliders(vm: MyraViewModel, rate: Float, pitch: Float) {
    var rateDraft by remember(rate) { mutableFloatStateOf(rate) }
    var pitchDraft by remember(pitch) { mutableFloatStateOf(pitch) }

    SectionCard(title = "Speech speed and pitch") {
        Text("Speed: ${"%.2f".format(rateDraft)}", color = MyraColors.TextPrimary, style = MaterialTheme.typography.bodyMedium)
        Slider(
            value = rateDraft,
            onValueChange = { rateDraft = it },
            onValueChangeFinished = { vm.setSpeechRate(rateDraft) },
            valueRange = 0.5f..1.5f,
        )
        Text("Pitch: ${"%.2f".format(pitchDraft)}", color = MyraColors.TextPrimary, style = MaterialTheme.typography.bodyMedium)
        Slider(
            value = pitchDraft,
            onValueChange = { pitchDraft = it },
            onValueChangeFinished = { vm.setPitch(pitchDraft) },
            valueRange = 0.5f..1.5f,
        )
    }
}
