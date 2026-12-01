package com.myra.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.myra.ai.MyraViewModel
import com.myra.ai.apps.LaunchableApp
import com.myra.ai.theme.MyraColors
import com.myra.ai.ui.components.SecondaryButton

@Composable
fun DiscoverScreen(vm: MyraViewModel) {
    val installed by vm.installedApps.collectAsState()
    val settings by vm.settings.collectAsState()
    var query by remember { mutableStateOf("") }
    var lastFailure by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { vm.refreshApps() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Discover", style = MaterialTheme.typography.headlineSmall, color = MyraColors.TextPrimary, fontWeight = FontWeight.Bold)
        Text(
            "Android jo apps dikhata hai, sirf wahi. Star se favorite banayein.",
            style = MaterialTheme.typography.bodySmall,
            color = MyraColors.TextMuted,
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("App naam search karein") },
            singleLine = true,
        )
        lastFailure?.let { Text(it, color = MyraColors.Warning, style = MaterialTheme.typography.bodySmall) }

        val apps = installed
        when {
            apps == null -> Box(Modifier.fillMaxWidth().padding(top = 24.dp), contentAlignment = Alignment.Center) {
                Text("Apps load ho rahi hain...", color = MyraColors.TextMuted)
            }
            else -> {
                val favorites = settings.favorites
                val filtered = apps
                    .filter { query.isBlank() || it.label.contains(query.trim(), ignoreCase = true) }
                    .sortedWith(compareByDescending<LaunchableApp> { it.packageName in favorites }.thenBy { it.label.lowercase() })

                if (filtered.isEmpty()) {
                    Box(Modifier.fillMaxWidth().padding(top = 24.dp), contentAlignment = Alignment.Center) {
                        Text(
                            if (apps.isEmpty()) "Launch karne layak koi app nahi mila." else "\"$query\" naam ka app nahi mila.",
                            color = MyraColors.TextMuted,
                        )
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filtered, key = { it.packageName }) { app ->
                            AppRow(
                                app = app,
                                isFavorite = app.packageName in favorites,
                                onToggleFavorite = { vm.toggleFavorite(app.packageName) },
                                onOpen = {
                                    lastFailure = if (vm.launchPackage(app.packageName)) null
                                    else "${app.label} abhi open nahi ho paya."
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppRow(
    app: LaunchableApp,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onOpen: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MyraColors.Card),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(app.label, color = MyraColors.TextPrimary, style = MaterialTheme.typography.bodyLarge)
                Text(app.packageName, color = MyraColors.TextMuted, style = MaterialTheme.typography.labelSmall)
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                    contentDescription = if (isFavorite) "Remove favorite" else "Add favorite",
                    tint = if (isFavorite) MyraColors.Warning else MyraColors.TextMuted,
                )
            }
            SecondaryButton("Open", onClick = onOpen)
        }
    }
}
