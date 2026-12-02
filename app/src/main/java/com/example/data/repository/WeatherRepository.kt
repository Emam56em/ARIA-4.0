package com.example.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL
import java.util.Locale

data class LiveWeather(
    val place: String,
    val temperatureC: Double,
    val feelsLikeC: Double,
    val humidityPercent: Int,
    val windKph: Double,
    val weatherCode: Int,
    val isDay: Boolean
)

object WeatherRepository {
    suspend fun currentWeather(city: String): Result<LiveWeather> = withContext(Dispatchers.IO) {
        try {
            val query = URLEncoder.encode(city.trim(), "UTF-8")
            require(query.isNotBlank()) { "Enter a city name." }
            val geoJson = requestJson(
                "https://geocoding-api.open-meteo.com/v1/search?name=$query&count=1&language=en&format=json"
            )
            val results = geoJson.optJSONArray("results")
                ?: throw IllegalStateException("City not found. Try another spelling.")
            require(results.length() > 0) { "City not found. Try another spelling." }
            val place = results.getJSONObject(0)
            val latitude = place.getDouble("latitude")
            val longitude = place.getDouble("longitude")
            val name = place.optString("name", city)
            val country = place.optString("country", "")
            val forecast = requestJson(
                "https://api.open-meteo.com/v1/forecast?latitude=$latitude&longitude=$longitude&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,wind_speed_10m&timezone=auto"
            )
            val current = forecast.getJSONObject("current")
            Result.success(
                LiveWeather(
                    place = listOf(name, country).filter { it.isNotBlank() }.joinToString(", "),
                    temperatureC = current.getDouble("temperature_2m"),
                    feelsLikeC = current.getDouble("apparent_temperature"),
                    humidityPercent = current.getInt("relative_humidity_2m"),
                    windKph = current.getDouble("wind_speed_10m"),
                    weatherCode = current.getInt("weather_code"),
                    isDay = current.getInt("is_day") == 1
                )
            )
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    private fun requestJson(address: String): JSONObject {
        val connection = URL(address).openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = 8_000
        connection.readTimeout = 8_000
        connection.setRequestProperty("Accept", "application/json")
        return try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream.bufferedReader().use { it.readText() }
            if (code !in 200..299) error("Weather service returned HTTP $code")
            JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }
}

fun weatherDescription(code: Int): String = when (code) {
    0 -> "Clear sky"
    1, 2 -> "Mainly clear / partly cloudy"
    3 -> "Overcast"
    45, 48 -> "Fog"
    51, 53, 55 -> "Drizzle"
    56, 57 -> "Freezing drizzle"
    61, 63, 65 -> "Rain"
    66, 67 -> "Freezing rain"
    71, 73, 75, 77 -> "Snow"
    80, 81, 82 -> "Rain showers"
    85, 86 -> "Snow showers"
    95, 96, 99 -> "Thunderstorm"
    else -> "Weather condition unavailable"
}
