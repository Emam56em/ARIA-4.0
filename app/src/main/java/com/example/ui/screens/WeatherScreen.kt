package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.repository.LiveWeather
import com.example.data.repository.weatherDescription
import java.util.Locale

@Composable
fun WeatherScreen(
    weather: LiveWeather?,
    isLoading: Boolean,
    error: String?,
    onSearch: (String) -> Unit
) {
    var city by remember { mutableStateOf("Dhaka") }
    LaunchedEffect(Unit) { onSearch(city) }
    Column(
        modifier = Modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row {
            Icon(Icons.Rounded.Cloud, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text("LIVE WEATHER", style = MaterialTheme.typography.headlineSmall)
        }
        Text("Current conditions from Open-Meteo. Search a city to refresh.", style = MaterialTheme.typography.bodyMedium)
        OutlinedTextField(
            value = city,
            onValueChange = { city = it },
            label = { Text("City") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Button(
            onClick = { onSearch(city) },
            enabled = city.isNotBlank() && !isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isLoading) CircularProgressIndicator()
            else Text("Get live weather")
        }
        if (error != null) Text(error, color = MaterialTheme.colorScheme.error)
        if (weather != null) {
            Card(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(weather.place, style = MaterialTheme.typography.titleLarge)
                    Text(
                        String.format(Locale.getDefault(), "%.1f°C", weather.temperatureC),
                        style = MaterialTheme.typography.displayMedium
                    )
                    Text(weatherDescription(weather.weatherCode), style = MaterialTheme.typography.titleMedium)
                    Text(String.format(Locale.getDefault(), "Feels like %.1f°C", weather.feelsLikeC))
                    Text("Humidity: ${weather.humidityPercent}%")
                    Text(String.format(Locale.getDefault(), "Wind: %.1f km/h", weather.windKph))
                    Text(if (weather.isDay) "Daytime" else "Night")
                }
            }
        }
    }
}
