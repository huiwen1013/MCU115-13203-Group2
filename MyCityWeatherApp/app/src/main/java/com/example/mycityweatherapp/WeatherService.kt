package com.example.mycityweatherapp

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

object WeatherService {

    private const val TAG = "WeatherService"

    // If an OpenWeatherMap API Key is set here, it will be used.
    // Otherwise, Open-Meteo API is used automatically with 0 configuration.
    private const val OPENWEATHERMAP_API_KEY = ""

    suspend fun fetchWeather(city: City): WeatherData = withContext(Dispatchers.IO) {
        if (OPENWEATHERMAP_API_KEY.isNotBlank()) {
            try {
                return@withContext fetchFromOpenWeatherMap(city, OPENWEATHERMAP_API_KEY)
            } catch (e: Exception) {
                Log.w(TAG, "OpenWeatherMap query failed: ${e.message}. Falling back to Open-Meteo.", e)
                return@withContext fetchFromOpenMeteo(city)
            }
        } else {
            return@withContext fetchFromOpenMeteo(city)
        }
    }

    private fun fetchFromOpenMeteo(city: City): WeatherData {
        val urlString = "https://api.open-meteo.com/v1/forecast?latitude=${city.latitude}&longitude=${city.longitude}&current=temperature_2m,relative_humidity_2m"
        val response = executeHttpGet(urlString)
        val json = JSONObject(response)

        if (json.has("current")) {
            val current = json.getJSONObject("current")
            val temp = current.getDouble("temperature_2m")
            val humidity = current.getInt("relative_humidity_2m")
            return WeatherData(
                cityName = city.englishName,
                temperature = temp,
                humidity = humidity
            )
        } else {
            throw Exception("Invalid data format from weather service.")
        }
    }

    private fun fetchFromOpenWeatherMap(city: City, apiKey: String): WeatherData {
        val urlString = "https://api.openweathermap.org/data/2.5/weather?lat=${city.latitude}&lon=${city.longitude}&units=metric&appid=$apiKey"
        val response = executeHttpGet(urlString)
        val json = JSONObject(response)

        val main = json.getJSONObject("main")
        val temp = main.getDouble("temp")
        val humidity = main.getInt("humidity")

        return WeatherData(
            cityName = city.englishName,
            temperature = temp,
            humidity = humidity
        )
    }

    private fun executeHttpGet(urlString: String): String {
        val url = URL(urlString)
        val connection = url.openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = 10000
        connection.readTimeout = 10000

        val responseCode = connection.responseCode
        if (responseCode in 200..299) {
            val reader = BufferedReader(InputStreamReader(connection.inputStream))
            val sb = StringBuilder()
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                sb.append(line)
            }
            reader.close()
            return sb.toString()
        } else {
            throw Exception("HTTP Error Code: $responseCode")
        }
    }
}
