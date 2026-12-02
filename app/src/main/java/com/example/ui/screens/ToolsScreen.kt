package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun ToolsScreen(
    onCalculator: () -> Unit,
    onMaps: () -> Unit,
    onCameraVision: () -> Unit,
    onPhoneSettings: () -> Unit,
    onChat: () -> Unit,
    onMemory: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("ARIA AI TOOLS", style = MaterialTheme.typography.headlineSmall)
        Text("These shortcuts open real app screens or Android system settings.", style = MaterialTheme.typography.bodyMedium)
        ToolRow("Calculator", "Open your installed calculator app", Icons.Rounded.Calculate, onCalculator)
        ToolRow("Maps", "Search places with Google Maps or another map app", Icons.Rounded.Map, onMaps)
        ToolRow("Camera Vision", "Capture an image and analyze it with Gemini", Icons.Rounded.CameraAlt, onCameraVision)
        ToolRow("Phone Control", "Open Android system settings", Icons.Rounded.PhoneAndroid, onPhoneSettings)
        ToolRow("AI Chat", "Ask Gemini-powered Aria", Icons.Rounded.Chat, onChat)
        ToolRow("Memory", "View and manage saved Aria memories", Icons.Rounded.Memory, onMemory)
    }
}

@Composable
private fun ToolRow(
    title: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(title, style = MaterialTheme.typography.titleMedium)
                }
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(onClick = onClick) { Text("Open") }
        }
    }
}
