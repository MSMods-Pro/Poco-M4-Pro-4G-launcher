package com.example.data.weather

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class OpenMeteoResponse(
  val current: CurrentWeatherDto?
)

@JsonClass(generateAdapter = true)
data class CurrentWeatherDto(
  @Json(name = "temperature_2m") val temperature2m: Double,
  @Json(name = "relative_humidity_2m") val humidity: Int? = null,
  @Json(name = "apparent_temperature") val apparentTemp: Double? = null,
  @Json(name = "weather_code") val weatherCode: Int = 0,
  @Json(name = "wind_speed_10m") val windSpeed: Double? = null,
  @Json(name = "is_day") val isDay: Int = 1
)

@JsonClass(generateAdapter = true)
data class GeocodingResponse(
  val results: List<GeocodingCityDto>?
)

@JsonClass(generateAdapter = true)
data class GeocodingCityDto(
  val name: String,
  val latitude: Double,
  val longitude: Double,
  val country: String? = null,
  val admin1: String? = null
)

interface WeatherApi {
  @GET("v1/forecast")
  suspend fun getCurrentWeather(
    @Query("latitude") latitude: Double,
    @Query("longitude") longitude: Double,
    @Query("current") current: String = "temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m,is_day",
    @Query("temperature_unit") temperatureUnit: String = "celsius"
  ): OpenMeteoResponse
}

interface GeocodingApi {
  @GET("v1/search")
  suspend fun searchCity(
    @Query("name") name: String,
    @Query("count") count: Int = 6,
    @Query("language") language: String = "en",
    @Query("format") format: String = "json"
  ): GeocodingResponse
}
