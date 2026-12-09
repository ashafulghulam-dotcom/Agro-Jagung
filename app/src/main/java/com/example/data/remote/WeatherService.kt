package com.example.data.remote

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AgronomyCareEngine
import com.example.data.model.CornRegion
import com.example.data.model.DailyForecast
import com.example.data.model.IndonesianCornRegions
import com.example.data.model.OpenMeteoResponse
import com.example.data.model.WeatherSnapshot
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.firstOrNull
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

private val Context.weatherDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "agrojagung_weather_cache"
)

interface OpenMeteoApi {
    @GET("v1/forecast")
    suspend fun getForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,relative_humidity_2m,precipitation,wind_speed_10m,weather_code",
        @Query("daily") daily: String = "weather_code,temperature_2m_max,temperature_2m_min,precipitation_sum",
        @Query("timezone") timezone: String = "Asia/Jakarta",
        @Query("forecast_days") forecastDays: Int = 5
    ): OpenMeteoResponse
}

class WeatherRepository(context: Context) {
    private val appContext = context.applicationContext

    private val api: OpenMeteoApi by lazy {
        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
        val client = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenMeteoApi::class.java)
    }

    suspend fun getSavedRegion(): CornRegion {
        val prefs = appContext.weatherDataStore.data.firstOrNull()
        val savedId = prefs?.get(KEY_REGION_ID)
        return IndonesianCornRegions.firstOrNull { it.id == savedId }
            ?: IndonesianCornRegions.first()
    }

    suspend fun loadCachedWeather(): WeatherSnapshot? {
        val prefs = appContext.weatherDataStore.data.firstOrNull() ?: return null
        val regionName = prefs[KEY_REGION_NAME] ?: return null
        val fetchedAt = prefs[KEY_FETCHED_AT] ?: return null
        val forecastRaw = prefs[KEY_FORECAST_SERIALIZED].orEmpty()
        val forecasts = parseForecasts(forecastRaw)
        val weatherCode = prefs[KEY_WEATHER_CODE] ?: 1
        return WeatherSnapshot(
            regionName = regionName,
            temperatureC = prefs[KEY_TEMP_C] ?: 28.0,
            humidityPercent = prefs[KEY_HUMIDITY] ?: 75,
            precipitationMm = prefs[KEY_PRECIP_MM] ?: 0.0,
            windSpeedKmh = prefs[KEY_WIND_KMH] ?: 8.0,
            weatherCode = weatherCode,
            conditionLabel = AgronomyCareEngine.wmoCodeToIndonesian(weatherCode),
            fetchedAtMillis = fetchedAt,
            fromOfflineCache = true,
            forecasts = forecasts
        )
    }

    suspend fun fetchWeather(
        regionName: String,
        latitude: Double,
        longitude: Double,
        regionId: String? = null
    ): Result<WeatherSnapshot> {
        return try {
            val response = api.getForecast(latitude = latitude, longitude = longitude)
            val current = response.current
                ?: return Result.failure(IllegalStateException("Data cuaca terkini tidak tersedia."))
            val daily = response.daily
            val forecasts = buildList {
                if (daily != null) {
                    val count = listOf(
                        daily.time.size,
                        daily.weatherCode.size,
                        daily.tempMax.size,
                        daily.tempMin.size,
                        daily.precipitationSum.size
                    ).minOrNull() ?: 0
                    for (i in 0 until count) {
                        val code = daily.weatherCode[i]
                        add(
                            DailyForecast(
                                dateLabel = formatIsoDay(daily.time[i]),
                                weatherCode = code,
                                conditionLabel = AgronomyCareEngine.wmoCodeToIndonesian(code),
                                tempMaxC = daily.tempMax[i],
                                tempMinC = daily.tempMin[i],
                                rainMm = daily.precipitationSum[i]
                            )
                        )
                    }
                }
            }
            val now = System.currentTimeMillis()
            val snapshot = WeatherSnapshot(
                regionName = regionName,
                temperatureC = current.temperature2m,
                humidityPercent = current.relativeHumidity2m,
                precipitationMm = current.precipitation,
                windSpeedKmh = current.windSpeed10m,
                weatherCode = current.weatherCode,
                conditionLabel = AgronomyCareEngine.wmoCodeToIndonesian(current.weatherCode),
                fetchedAtMillis = now,
                fromOfflineCache = false,
                forecasts = forecasts
            )
            saveCache(snapshot, regionId)
            Result.success(snapshot)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val cached = loadCachedWeather()
            if (cached != null) {
                Result.success(cached.copy(fromOfflineCache = true))
            } else {
                Result.failure(e)
            }
        }
    }

    private suspend fun saveCache(snapshot: WeatherSnapshot, regionId: String?) {
        appContext.weatherDataStore.edit { prefs ->
            if (regionId != null) prefs[KEY_REGION_ID] = regionId
            prefs[KEY_REGION_NAME] = snapshot.regionName
            prefs[KEY_TEMP_C] = snapshot.temperatureC
            prefs[KEY_HUMIDITY] = snapshot.humidityPercent
            prefs[KEY_PRECIP_MM] = snapshot.precipitationMm
            prefs[KEY_WIND_KMH] = snapshot.windSpeedKmh
            prefs[KEY_WEATHER_CODE] = snapshot.weatherCode
            prefs[KEY_FETCHED_AT] = snapshot.fetchedAtMillis
            prefs[KEY_FORECAST_SERIALIZED] = serializeForecasts(snapshot.forecasts)
        }
    }

    private fun serializeForecasts(list: List<DailyForecast>): String =
        list.joinToString("|") { f ->
            "${f.dateLabel};${f.weatherCode};${f.tempMaxC};${f.tempMinC};${f.rainMm}"
        }

    private fun parseForecasts(raw: String): List<DailyForecast> {
        if (raw.isBlank()) return emptyList()
        return raw.split("|").mapNotNull { entry ->
            val parts = entry.split(";")
            if (parts.size < 5) return@mapNotNull null
            val code = parts[1].toIntOrNull() ?: 1
            DailyForecast(
                dateLabel = parts[0],
                weatherCode = code,
                conditionLabel = AgronomyCareEngine.wmoCodeToIndonesian(code),
                tempMaxC = parts[2].toDoubleOrNull() ?: 30.0,
                tempMinC = parts[3].toDoubleOrNull() ?: 23.0,
                rainMm = parts[4].toDoubleOrNull() ?: 0.0
            )
        }
    }

    private fun formatIsoDay(isoDate: String): String {
        val parts = isoDate.split("-")
        if (parts.size != 3) return isoDate
        val monthShort = when (parts[1]) {
            "01" -> "Jan"
            "02" -> "Feb"
            "03" -> "Mar"
            "04" -> "Apr"
            "05" -> "Mei"
            "06" -> "Jun"
            "07" -> "Jul"
            "08" -> "Agu"
            "09" -> "Sep"
            "10" -> "Okt"
            "11" -> "Nov"
            "12" -> "Des"
            else -> parts[1]
        }
        return "${parts[2]} $monthShort"
    }

    private companion object {
        val KEY_REGION_ID = stringPreferencesKey("region_id")
        val KEY_REGION_NAME = stringPreferencesKey("region_name")
        val KEY_TEMP_C = doublePreferencesKey("temp_c")
        val KEY_HUMIDITY = intPreferencesKey("humidity")
        val KEY_PRECIP_MM = doublePreferencesKey("precip_mm")
        val KEY_WIND_KMH = doublePreferencesKey("wind_kmh")
        val KEY_WEATHER_CODE = intPreferencesKey("weather_code")
        val KEY_FETCHED_AT = longPreferencesKey("fetched_at")
        val KEY_FORECAST_SERIALIZED = stringPreferencesKey("forecasts_raw")
    }
}
