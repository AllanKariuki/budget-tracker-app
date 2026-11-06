package com.allankariuki.budgettracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.allankariuki.budgettracker.ui.theme.BT

@Composable
fun OnboardingScreen(onAllow: () -> Unit, onSkip: () -> Unit) {
    val c = BT.colors
    Column(Modifier.fillMaxSize().background(c.bg).safeDrawingPadding().padding(24.dp)) {
        Spacer(Modifier.weight(0.6f))
        Box(Modifier.size(72.dp).background(c.accent, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.AutoAwesome, null, tint = c.onAccent, modifier = Modifier.size(34.dp))
        }
        Spacer(Modifier.height(24.dp))
        Text("Track spending\nwithout typing", style = MaterialTheme.typography.displaySmall, color = c.ink)
        Spacer(Modifier.height(10.dp))
        Text("Budget Tracker reads your M-PESA and bank messages, records each transaction and labels it for you.", style = MaterialTheme.typography.bodyLarge, color = c.inkMuted)
        Spacer(Modifier.height(28.dp))
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Point(Icons.Rounded.Sms, "Reads transaction SMS only", "Promos, OTPs and personal chats are ignored.")
            Point(Icons.Rounded.NotificationsActive, "Evening check-in", "At 8 PM you'll be asked to label anything it wasn't sure about.")
            Point(Icons.Rounded.Lock, "Stays on your phone", "Nothing is uploaded. Your data lives in the app.")
        }
        Spacer(Modifier.weight(1f))
        Text(
            "Allow SMS & notifications", style = MaterialTheme.typography.titleMedium, color = c.onAccent, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().clip(BT.chipShape).background(c.accent).clickable(onClick = onAllow).padding(vertical = 16.dp),
        )
        Text(
            "Not now — I'll add transactions manually", style = MaterialTheme.typography.labelLarge, color = c.inkMuted, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().clip(BT.chipShape).clickable(onClick = onSkip).padding(vertical = 14.dp),
        )
    }
}

@Composable
private fun Point(icon: ImageVector, title: String, body: String) {
    val c = BT.colors
    Row(verticalAlignment = Alignment.Top) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(c.surface), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = c.ink, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = c.ink)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = c.inkMuted)
        }
    }
}
