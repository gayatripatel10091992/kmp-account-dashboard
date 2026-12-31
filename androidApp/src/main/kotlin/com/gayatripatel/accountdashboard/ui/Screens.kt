package com.gayatripatel.accountdashboard.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.gayatripatel.accountdashboard.shared.domain.Summary
import com.gayatripatel.accountdashboard.shared.model.Dashboard
import com.gayatripatel.accountdashboard.shared.model.Money
import com.gayatripatel.accountdashboard.shared.model.Profile
import com.gayatripatel.accountdashboard.shared.platform.deviceInfo
import com.gayatripatel.accountdashboard.shared.presentation.DashboardStore
import com.gayatripatel.accountdashboard.shared.presentation.DashboardUiState

// Q11. These composables only DRAW. Totals, shares, search, validation and money text all arrive ready from shared code.

@Composable
fun OverviewScreen(dashboard: Dashboard, summary: Summary?) = ScreenColumn {
    if (summary != null) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(20.dp), Arrangement.spacedBy(4.dp)) {
                Text("Total balance", style = MaterialTheme.typography.bodyMedium)
                Text(summary.total.formatted(), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.SemiBold)
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.SpaceBetween) {
                    Text("In ${summary.income.formatted()}", style = MaterialTheme.typography.bodyMedium)
                    Text("Out ${summary.spent.formatted()}", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
    Section("Accounts") {
        dashboard.accounts.forEachIndexed { index, account ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LabelRow(account.name, "${account.type.label} ending ${account.lastFour}", account.balance)
        }
    }
    if (summary != null && summary.byCategory.isNotEmpty()) {
        Section("Spending this month") {
            summary.byCategory.take(4).forEach {
                Column(Modifier.padding(vertical = 8.dp), Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text(it.category)
                        Text(it.spent.formatted(), fontWeight = FontWeight.Medium)
                    }
                    LinearProgressIndicator({ it.share }, Modifier.fillMaxWidth(), drawStopIndicator = {})
                }
            }
        }
    }
}

@Composable
fun ActivityScreen(state: DashboardUiState, onSearch: (String) -> Unit) {
    // The text field keeps its own text so typing is instant; the FILTERING happens in shared code.
    var query by rememberSaveable { mutableStateOf(state.query) }
    LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it; onSearch(it) },
                placeholder = { Text("Search merchant or category") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            )
        }
        items(state.visibleTransactions, key = { it.id }) {
            LabelRow(it.merchant, "${it.category} · ${it.date}", it.amount, highlightIncome = true)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        if (state.visibleTransactions.isEmpty()) {
            item { Text("No transactions match \"$query\"", Modifier.padding(vertical = 24.dp)) }
        }
    }
}

@Composable
fun ProfileScreen(state: DashboardUiState, profile: Profile, store: DashboardStore, locateOnStart: Boolean) = ScreenColumn {
    var name by rememberSaveable { mutableStateOf(profile.name) }
    var email by rememberSaveable { mutableStateOf(profile.email) }
    // Q14. The permission DIALOG needs an Activity, so it stays in the Android UI. The store reads the result either way
    // and turns a refusal into AppError.PermissionDenied.
    val askLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { store.locate() }
    val locate = {
        askLocation.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }
    if (locateOnStart) LaunchedEffect(Unit) { locate() }

    Section("Your details") {
        // Q12. The error text comes from the shared ValidateProfile, so iOS shows exactly the same words.
        Field(name, { name = it }, "Full name", state.profileErrors.name)
        Field(email, { email = it }, "Email", state.profileErrors.email, KeyboardType.Email)
        Button(onClick = { store.saveProfile(name, email) }, Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Text(if (state.profileSaved) "Saved" else "Save changes")
        }
        state.profileSaveError?.let {
            Text(it.userMessage, Modifier.padding(bottom = 8.dp), color = MaterialTheme.colorScheme.error)
        }
    }
    Section("This device") {
        // Q13. One call, two answers: "Google Pixel 6 / Android 14" here, "iPhone / iOS 18.5" on iOS.
        val device = remember { deviceInfo() }
        Text(device.model, Modifier.padding(top = 8.dp))
        Text(device.system, Modifier.padding(bottom = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Section("Approximate location") {
        Text(state.locationText, Modifier.padding(vertical = 8.dp))
        OutlinedButton(onClick = locate, Modifier.fillMaxWidth().padding(bottom = 8.dp), enabled = !state.isLocating) {
            Text(if (state.isLocating) "Finding you..." else "Use my location")
        }
    }
}

@Composable
private fun Field(value: String, onChange: (String) -> Unit, label: String, error: String?, keyboard: KeyboardType = KeyboardType.Text) =
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    )

@Composable
private fun LabelRow(title: String, subtitle: String, amount: Money, highlightIncome: Boolean = false) =
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val income = highlightIncome && amount.cents > 0
        Text(
            (if (income) "+" else "") + amount.formatted(),
            fontWeight = FontWeight.SemiBold,
            color = if (income) MaterialTheme.colorScheme.primary else Color.Unspecified,
        )
    }

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), content = content)
    }
}

@Composable
private fun ScreenColumn(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(20.dp),
    content = content,
)
