package com.myra.ai.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.myra.ai.LogEntry
import com.myra.ai.MyraViewModel
import com.myra.ai.theme.MyraColors
import com.myra.ai.ui.components.SecondaryButton

@Composable
fun ChatScreen(vm: MyraViewModel) {
    val log by vm.log.collectAsState()
    val listening by vm.listening.collectAsState()
    val partial by vm.partialText.collectAsState()
    var input by remember { mutableStateOf("") }
    var confirmClear by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(log.size) {
        if (log.isNotEmpty()) listState.animateScrollToItem(log.size - 1)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("Chat", style = MaterialTheme.typography.headlineSmall, color = MyraColors.TextPrimary)
                Text(
                    "Local commands chalte hain. Cloud AI provider abhi configure nahi hai.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MyraColors.TextMuted,
                )
            }
            TextButton(onClick = { confirmClear = true }, enabled = log.isNotEmpty()) {
                Text("Clear", color = MyraColors.Warning)
            }
        }

        if (log.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    "Koi conversation nahi hai. Neeche likhein ya mic dabayein.",
                    color = MyraColors.TextMuted,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(log, key = { it.id }) { entry -> MessageBubble(entry) }
            }
        }

        if (listening || partial.isNotEmpty()) {
            Text(
                text = if (listening) "Sun raha hoon: $partial" else "Last heard: $partial",
                color = MyraColors.TextMuted,
                style = MaterialTheme.typography.bodySmall,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Command likhein, jaise: WhatsApp kholo") },
                singleLine = true,
            )
            IconButton(
                onClick = {
                    vm.submitCommand(input)
                    input = ""
                },
                enabled = input.isNotBlank(),
            ) {
                Icon(Icons.Filled.Send, contentDescription = "Send")
            }
        }
        SecondaryButton(
            text = if (listening) "Stop listening" else "Bolkar command dein",
            onClick = { if (listening) vm.stopListening() else vm.startListening() },
        )
        Spacer(Modifier.height(4.dp))
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Conversation clear karein?") },
            text = { Text("Is device par saved chat history mita di jayegi. Ye undo nahi hoga.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.clearConversation()
                    confirmClear = false
                }) { Text("Clear", color = MyraColors.Crimson) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun MessageBubble(entry: LogEntry) {
    val alignment = if (entry.fromUser) Alignment.End else Alignment.Start
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = alignment) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (entry.fromUser) MyraColors.Purple.copy(alpha = 0.35f) else MyraColors.Card,
        ) {
            Text(
                text = entry.text,
                color = MyraColors.TextPrimary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(12.dp),
            )
        }
    }
}
