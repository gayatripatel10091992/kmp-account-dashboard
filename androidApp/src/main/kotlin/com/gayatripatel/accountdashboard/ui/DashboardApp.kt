package com.gayatripatel.accountdashboard.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gayatripatel.accountdashboard.shared.presentation.DashboardStore

enum class Tab(val icon: ImageVector) {
    Overview(Icons.Filled.Home),
    Activity(Icons.AutoMirrored.Filled.List),
    Profile(Icons.Filled.Person),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardApp(store: DashboardStore, startTab: Tab, locateOnStart: Boolean) {
    // Q20 + Q22. Android collects the shared StateFlow directly. "WithLifecycle" stops collecting while the app is in the
    // background; the iOS twin of this line is the .task modifier in RootView.swift.
    val state by store.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(startTab) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tab.name, fontWeight = FontWeight.SemiBold) },
                actions = {
                    IconButton(onClick = store::load, enabled = !state.isLoading) { Icon(Icons.Filled.Refresh, "Refresh") }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach {
                    NavigationBarItem(it == tab, { tab = it }, icon = { Icon(it.icon, null) }, label = { Text(it.name) })
                }
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            val dashboard = state.dashboard
            val error = state.error
            when {
                dashboard != null -> {
                    // Q21. One shared error type: here it means "old data", below it means "no data".
                    if (error != null) StaleBanner(error.userMessage, store::load)
                    when (tab) {
                        Tab.Overview -> OverviewScreen(dashboard, state.summary)
                        Tab.Activity -> ActivityScreen(state, store::search)
                        Tab.Profile -> ProfileScreen(state, dashboard.profile, store, locateOnStart)
                    }
                }
                error != null -> Centered {
                    Text("Could not load your accounts", style = MaterialTheme.typography.titleMedium)
                    Text(error.userMessage, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = store::load) { Text("Try again") }
                }
                else -> Centered { CircularProgressIndicator() }
            }
        }
    }
}

@Composable
private fun StaleBanner(message: String, onRetry: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.tertiaryContainer, onClick = onRetry) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
            Column {
                Text("Showing saved data", fontWeight = FontWeight.SemiBold)
                Text("$message Tap to retry.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun Centered(content: @Composable () -> Unit) = Column(
    Modifier.fillMaxSize().padding(24.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    horizontalAlignment = Alignment.CenterHorizontally,
) { content() }
