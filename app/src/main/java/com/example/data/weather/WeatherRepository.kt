package com.example.data.weather

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

data class WeatherState(
  val cityName: String = "San Francisco",
  val temperature: Double? = null,
  val feelsLike: Double? = null,
  val humidity: Int? = null,
  val windSpeedKmh: Double? = null,
  val conditionLabel: String = "Tap to refresh",
  val weatherCode: Int = 0,
  val isDay: Boolean = true,
  val isCelsius: Boolean = true,
  val lastUpdatedMs: Long = 0L,
  val isLoading: Boolean = false,
  val errorMessage: String? = null
)

class WeatherRepository {

  private val moshi: Moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(8, TimeUnit.SECONDS)
    .readTimeout(8, TimeUnit.SECONDS)
    .build()

  private val weatherApi: WeatherApi = Retrofit.Builder()
    .baseUrl("https://api.open-meteo.com/")
    .client(okHttpClient)
    .addConverterFactory(MoshiConverterFactory.create(moshi))
    .build()
    .create(WeatherApi::class.java)

  private val geocodingApi: GeocodingApi = Retrofit.Builder()
    .baseUrl("https://geocoding-api.open-meteo.com/")
    .client(okHttpClient)
    .addConverterFactory(MoshiConverterFactory.create(moshi))
    .build()
    .create(GeocodingApi::class.java)

  suspend fun fetchWeather(
    cityName: String,
    lat: Double,
    lon: Double,
    useCelsius: Boolean
  ): Result<WeatherState> = withContext(Dispatchers.IO) {
    runCatching {
      val unitParam = if (useCelsius) "celsius" else "fahrenheit"
      val response = weatherApi.getCurrentWeather(
        latitude = lat,
        longitude = lon,
        temperatureUnit = unitParam
      )
      val current = response.current ?: error("No weather telemetry returned")
      WeatherState(
        cityName = cityName,
        temperature = current.temperature2m,
        feelsLike = current.apparentTemp,
        humidity = current.humidity,
        windSpeedKmh = current.windSpeed,
        conditionLabel = mapWmoCodeToLabel(current.weatherCode),
        weatherCode = current.weatherCode,
        isDay = current.isDay == 1,
        isCelsius = useCelsius,
        lastUpdatedMs = System.currentTimeMillis(),
        isLoading = false,
        errorMessage = null
      )
    }
  }

  suspend fun searchCities(query: String): Result<List<GeocodingCityDto>> = withContext(Dispatchers.IO) {
    runCatching {
      if (query.isBlank()) return@runCatching emptyList()
      geocodingApi.searchCity(query.trim()).results.orEmpty()
    }
  }

  companion object {
    fun mapWmoCodeToLabel(code: Int): String = when (code) {
      0 -> "Clear Sky"
      1, 2 -> "Partly Cloudy"
      3 -> "Overcast"
      45, 48 -> "Foggy"
      51, 53, 55 -> "Drizzle"
      61, 63, 65 -> "Rain"
      66, 67 -> "Freezing Rain"
      71, 73, 75, 77 -> "Snow"
      80, 81, 82 -> "Rain Showers"
      85, 86 -> "Snow Showers"
      95, 96, 99 -> "Thunderstorm"
      else -> "Atmospheric"
    }
  }
}
