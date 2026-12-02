package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp

@Composable
fun CameraVisionScreen(
    isAnalyzing: Boolean,
    result: String?,
    onCapture: () -> Unit,
    onAnalyze: (Bitmap, String) -> Unit,
    capturedBitmap: Bitmap?,
    onClear: () -> Unit
) {
    var question by remember { mutableStateOf("এই ছবিতে কী দেখা যাচ্ছে? বিস্তারিত বুঝিয়ে বলো।") }

    Column(
        modifier = Modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("ARIA CAMERA VISION", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Take a photo and ask Gemini to understand the visible scene.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Button(onClick = onCapture, enabled = !isAnalyzing, modifier = Modifier.fillMaxWidth()) {
            androidx.compose.material3.Icon(Icons.Rounded.CameraAlt, contentDescription = null)
            Spacer(Modifier.height(2.dp))
            Text("Capture photo")
        }
        if (capturedBitmap != null) {
            Image(
                bitmap = capturedBitmap.asImageBitmap(),
                contentDescription = "Captured image for Gemini Vision",
                modifier = Modifier.fillMaxWidth().height(230.dp),
                contentScale = androidx.compose.ui.layout.ContentScale.Fit
            )
            OutlinedTextField(
                value = question,
                onValueChange = { question = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Ask Aria about this image") },
                minLines = 2
            )
            Button(
                onClick = { onAnalyze(capturedBitmap, question) },
                enabled = !isAnalyzing && question.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isAnalyzing) CircularProgressIndicator(strokeWidth = 2.dp)
                else Text("Analyze with Gemini")
            }
        }
        if (result != null) {
            Text("ARIA'S ANALYSIS", style = MaterialTheme.typography.titleMedium)
            Text(result, style = MaterialTheme.typography.bodyLarge)
            Button(onClick = onClear) { Text("Clear result") }
        }
    }
}
