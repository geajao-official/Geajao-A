package com.example.data.weather

import android.content.Context
import android.location.LocationManager
import com.example.data.model.GeajaoConstants
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

enum class WeatherCondition(val displayLabel: String, val shortLabel: String) {
    CLEAR_CALM("Clear & Mild", "Clear"),
    SUNNY_WARM("Sunny & Warm", "Sunny"),
    RAIN("Rainy", "Rain"),
    HAZY("Hazy & Misty", "Hazy"),
    COLD("Cold & Crisp", "Cold")
}

data class RegionalWeather(
    val regionName: String = "Dhaka",
    val temperatureC: Double = 28.0,
    val apparentTempC: Double = 29.0,
    val humidityPct: Int = 62,
    val windKmh: Double = 8.0,
    val weatherCode: Int = 1,
    val condition: WeatherCondition = WeatherCondition.SUNNY_WARM,
    val lastUpdatedEpochMs: Long = 0L,
    val isFromLiveApi: Boolean = false
)

object WeatherPreferences {
    private const val PREFS_NAME = "geajao_weather_prefs"
    private const val KEY_EFFECTS_ENABLED = "weather_effects_enabled"
    private const val KEY_OVERRIDE_CONDITION = "weather_override_condition"
    private const val KEY_EFFECT_INTENSITY = "weather_effect_intensity"

    private val _isWeatherEffectsEnabled = MutableStateFlow(true)
    val isWeatherEffectsEnabled: StateFlow<Boolean> = _isWeatherEffectsEnabled.asStateFlow()

    private val _overrideCondition = MutableStateFlow<WeatherCondition?>(null)
    val overrideCondition: StateFlow<WeatherCondition?> = _overrideCondition.asStateFlow()

    private val _effectIntensity = MutableStateFlow(1f)
    val effectIntensity: StateFlow<Float> = _effectIntensity.asStateFlow()

    private val _currentWeather = MutableStateFlow<RegionalWeather?>(null)
    val currentWeather: StateFlow<RegionalWeather?> = _currentWeather.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    fun init(context: Context) {
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            _isWeatherEffectsEnabled.value = prefs.getBoolean(KEY_EFFECTS_ENABLED, true)
            _effectIntensity.value = prefs.getFloat(KEY_EFFECT_INTENSITY, 1f).coerceIn(0.3f, 1.5f)
            val savedOverride = prefs.getString(KEY_OVERRIDE_CONDITION, null)
            _overrideCondition.value = savedOverride?.let { name ->
                runCatching { WeatherCondition.valueOf(name) }.getOrNull()
            }
        } catch (_: Exception) {
            _isWeatherEffectsEnabled.value = true
            _effectIntensity.value = 1f
            _overrideCondition.value = null
        }
    }

    fun setWeatherEffectsEnabled(context: Context, enabled: Boolean) {
        _isWeatherEffectsEnabled.value = enabled
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putBoolean(KEY_EFFECTS_ENABLED, enabled).apply()
        } catch (_: Exception) {
        }
    }

    fun setEffectIntensity(context: Context, value: Float) {
        val clamped = value.coerceIn(0.3f, 1.5f)
        _effectIntensity.value = clamped
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putFloat(KEY_EFFECT_INTENSITY, clamped).apply()
        } catch (_: Exception) {
        }
    }

    fun setOverrideCondition(context: Context, condition: WeatherCondition?) {
        _overrideCondition.value = condition
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (condition == null) {
                prefs.edit().remove(KEY_OVERRIDE_CONDITION).apply()
            } else {
                prefs.edit().putString(KEY_OVERRIDE_CONDITION, condition.name).apply()
            }
        } catch (_: Exception) {
        }
    }

    fun updateLiveWeather(weather: RegionalWeather) {
        _currentWeather.value = weather
    }

    fun setLoading(loading: Boolean) {
        _isLoading.value = loading
    }
}

object RegionalWeatherService {
    private const val CACHE_TTL_MS = 10 * 60 * 1000L // 10 minutes
    private var lastFetchKey: String = ""

    /**
     * Maps Open-Meteo WMO weather code + temperature + humidity into Geajao weather mood.
     */
    fun mapWmoToCondition(
        weatherCode: Int,
        temperatureC: Double,
        humidityPct: Int = 60
    ): WeatherCondition {
        // Rain, drizzle, showers, thunderstorms
        if (weatherCode in 51..67 || weatherCode in 80..82 || weatherCode in 95..99) {
            return WeatherCondition.RAIN
        }
        // Snow / freezing / sleet always cold
        if (weatherCode in 71..77 || weatherCode in 85..86) {
            return WeatherCondition.COLD
        }
        // Fog / mist / haze
        if (weatherCode == 45 || weatherCode == 48) {
            return WeatherCondition.HAZY
        }
        // Cold region or chilly weather (tuned for South Asian & global comfort)
        if (temperatureC <= 18.0) {
            return WeatherCondition.COLD
        }
        // Heavy overcast + very humid often feels hazy
        if (weatherCode == 3 && humidityPct >= 82) {
            return WeatherCondition.HAZY
        }
        // Clear or partly cloudy + warm
        if ((weatherCode in 0..2 && temperatureC >= 24.0) || temperatureC >= 29.0) {
            return WeatherCondition.SUNNY_WARM
        }
        return WeatherCondition.CLEAR_CALM
    }

    fun resolveCoordinatesForRegion(
        context: Context,
        savedDistrictName: String,
        savedLat: Double?,
        savedLon: Double?
    ): Triple<String, Double, Double> {
        if (savedLat != null && savedLon != null && (savedLat != 0.0 || savedLon != 0.0)) {
            val label = savedDistrictName.ifBlank {
                GeajaoConstants.findNearestDistrict(savedLat, savedLon).name
            }
            return Triple(label, savedLat, savedLon)
        }
        if (savedDistrictName.isNotBlank()) {
            GeajaoConstants.findDistrictByName(savedDistrictName)?.let { district ->
                return Triple(district.name, district.latitude, district.longitude)
            }
        }
        // Best-effort check of device's last known coarse/fine location if already granted
        try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            @Suppress("MissingPermission")
            val loc = lm?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                ?: lm?.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            if (loc != null) {
                val nearest = GeajaoConstants.findNearestDistrict(loc.latitude, loc.longitude)
                return Triple(nearest.name, loc.latitude, loc.longitude)
            }
        } catch (_: SecurityException) {
            // Permission not granted; fall through to default Dhaka coordinates
        } catch (_: Exception) {
        }
        val dhaka = GeajaoConstants.findDistrictByName("Dhaka")
        return Triple(dhaka?.name ?: "Dhaka", dhaka?.latitude ?: 23.8103, dhaka?.longitude ?: 90.4125)
    }

    suspend fun fetchRegionalWeatherIfNeeded(
        context: Context,
        regionName: String,
        latitude: Double,
        longitude: Double,
        forceRefresh: Boolean = false
    ): RegionalWeather {
        val now = System.currentTimeMillis()
        val cacheKey = "$regionName:${(latitude * 100).toInt()}:${(longitude * 100).toInt()}"
        val cached = WeatherPreferences.currentWeather.value
        if (!forceRefresh &&
            cached != null &&
            cached.isFromLiveApi &&
            lastFetchKey == cacheKey &&
            (now - cached.lastUpdatedEpochMs) < CACHE_TTL_MS
        ) {
            return cached
        }

        WeatherPreferences.setLoading(true)
        return withContext(Dispatchers.IO) {
            try {
                val endpoint =
                    "https://api.open-meteo.com/v1/forecast?latitude=$latitude&longitude=$longitude" +
                        "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m" +
                        "&timezone=auto"
                val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 6000
                    readTimeout = 6000
                    setRequestProperty("Accept", "application/json")
                }
                val code = conn.responseCode
                if (code in 200..299) {
                    val body = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                    val json = JSONObject(body)
                    val current = json.getJSONObject("current")
                    val temp = current.optDouble("temperature_2m", 27.0)
                    val feelsLike = current.optDouble("apparent_temperature", temp)
                    val humidity = current.optInt("relative_humidity_2m", 60)
                    val wind = current.optDouble("wind_speed_10m", 8.0)
                    val wmoCode = current.optInt("weather_code", 1)
                    val condition = mapWmoToCondition(wmoCode, temp, humidity)

                    val live = RegionalWeather(
                        regionName = regionName,
                        temperatureC = temp,
                        apparentTempC = feelsLike,
                        humidityPct = humidity,
                        windKmh = wind,
                        weatherCode = wmoCode,
                        condition = condition,
                        lastUpdatedEpochMs = System.currentTimeMillis(),
                        isFromLiveApi = true
                    )
                    lastFetchKey = cacheKey
                    WeatherPreferences.updateLiveWeather(live)
                    live
                } else {
                    conn.disconnect()
                    fallbackWeather(regionName)
                }
            } catch (_: Exception) {
                fallbackWeather(regionName)
            } finally {
                WeatherPreferences.setLoading(false)
            }
        }
    }

    private fun fallbackWeather(regionName: String): RegionalWeather {
        val existing = WeatherPreferences.currentWeather.value
        if (existing != null) return existing
        val fallback = RegionalWeather(
            regionName = regionName,
            temperatureC = 28.0,
            apparentTempC = 30.0,
            humidityPct = 64,
            windKmh = 9.0,
            weatherCode = 1,
            condition = WeatherCondition.SUNNY_WARM,
            lastUpdatedEpochMs = System.currentTimeMillis(),
            isFromLiveApi = false
        )
        WeatherPreferences.updateLiveWeather(fallback)
        return fallback
    }
}
