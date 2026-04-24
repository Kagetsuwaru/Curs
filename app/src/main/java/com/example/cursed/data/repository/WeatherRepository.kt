package com.example.cursed.data.repository

import android.content.Context
import com.example.cursed.R
import com.example.cursed.data.model.CityWeather
import com.example.cursed.data.model.WeatherDay
import com.example.cursed.data.network.ApiNinjasService
import com.example.cursed.data.network.OpenMeteoService
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class WeatherRepository(
    private val appContext: Context,
    private val apiNinjasService: ApiNinjasService,
    private val openMeteoService: OpenMeteoService,
    private val apiKey: String
) {
    suspend fun loadWeatherForCity(cityName: String): CityWeather {
        if (apiKey.isBlank()) {
            throw IllegalStateException(appContext.getString(R.string.error_missing_api_key))
        }

        val city = apiNinjasService.getCityCoordinates(apiKey = apiKey, cityName = cityName.trim())
            .firstOrNull()
            ?: throw IllegalArgumentException(appContext.getString(R.string.error_city_not_found, cityName))

        val forecast = openMeteoService.getForecast(latitude = city.latitude, longitude = city.longitude)


        val locale = appContext.resources.configuration.locales[0]
        val dateFormat = SimpleDateFormat("dd MMM", locale)

        val days = forecast.daily.time.indices.map { index ->
            WeatherDay(
                date = formatDate(forecast.daily.time[index], dateFormat),
                description = weatherDescription(forecast.daily.weather_code[index]),
                minTemperature = forecast.daily.temperature_2m_min[index].roundToInt(),
                maxTemperature = forecast.daily.temperature_2m_max[index].roundToInt(),
                precipitationProbability = forecast.daily.precipitation_probability_max[index],
                maxWindSpeed = forecast.daily.wind_speed_10m_max[index].roundToInt()
            )
        }

        return CityWeather(
            cityName = city.name,
            country = city.country,
            timezone = forecast.timezone,
            currentTemperature = forecast.current.temperature_2m.roundToInt(),
            currentWindSpeed = forecast.current.wind_speed_10m.roundToInt(),
            currentDescription = weatherDescription(forecast.current.weather_code),
            dailyForecast = days
        )
    }

    private fun formatDate(dateString: String, dateFormat: SimpleDateFormat): String {
        return try {

            val parts = dateString.split("-")
            if (parts.size == 3) {
                val year = parts[0].toInt()
                val month = parts[1].toInt() - 1
                val day = parts[2].toInt()

                val calendar = java.util.Calendar.getInstance()
                calendar.set(year, month, day)
                dateFormat.format(calendar.time)
            } else {
                dateString
            }
        } catch (e: Exception) {
            dateString
        }
    }

    private fun weatherDescription(code: Int): String = appContext.getString(
        when (code) {

            0 -> R.string.weather_clear


            1, 2, 3 -> R.string.weather_partly_cloudy


            45, 48 -> R.string.weather_fog


            51, 53, 55 -> R.string.weather_drizzle


            56, 57 -> R.string.weather_freezing_drizzle


            61, 63, 65 -> R.string.weather_rain


            66, 67 -> R.string.weather_freezing_rain


            71, 73, 75, 77 -> R.string.weather_snow


            80, 81, 82 -> R.string.weather_rain_showers


            85, 86 -> R.string.weather_snow_showers


            95 -> R.string.weather_thunderstorm


            96, 99 -> R.string.weather_thunderstorm_hail


            else -> R.string.weather_no_details
        }
    )
}