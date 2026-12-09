package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

data class CornRegion(
    val id: String,
    val name: String,
    val province: String,
    val latitude: Double,
    val longitude: Double
)

val IndonesianCornRegions = listOf(
    CornRegion("grobogan", "Grobogan", "Jawa Tengah", -7.0268, 110.9221),
    CornRegion("tuban", "Tuban", "Jawa Timur", -6.8976, 112.0649),
    CornRegion("kediri", "Kediri", "Jawa Timur", -7.8480, 112.0178),
    CornRegion("lampung_timur", "Lampung Timur", "Lampung", -5.1137, 105.6882),
    CornRegion("gorontalo", "Gorontalo", "Gorontalo", 0.5435, 123.0568),
    CornRegion("bone", "Bone", "Sulawesi Selatan", -4.5386, 120.3279),
    CornRegion("sumbawa", "Sumbawa", "Nusa Tenggara Barat", -8.5040, 117.4202),
    CornRegion("garut", "Garut", "Jawa Barat", -7.2279, 107.9087)
)

@JsonClass(generateAdapter = true)
data class OpenMeteoResponse(
    @Json(name = "current") val current: CurrentWeatherDto? = null,
    @Json(name = "daily") val daily: DailyWeatherDto? = null
)

@JsonClass(generateAdapter = true)
data class CurrentWeatherDto(
    @Json(name = "temperature_2m") val temperature2m: Double = 28.0,
    @Json(name = "relative_humidity_2m") val relativeHumidity2m: Int = 75,
    @Json(name = "precipitation") val precipitation: Double = 0.0,
    @Json(name = "wind_speed_10m") val windSpeed10m: Double = 8.0,
    @Json(name = "weather_code") val weatherCode: Int = 1
)

@JsonClass(generateAdapter = true)
data class DailyWeatherDto(
    @Json(name = "time") val time: List<String> = emptyList(),
    @Json(name = "weather_code") val weatherCode: List<Int> = emptyList(),
    @Json(name = "temperature_2m_max") val tempMax: List<Double> = emptyList(),
    @Json(name = "temperature_2m_min") val tempMin: List<Double> = emptyList(),
    @Json(name = "precipitation_sum") val precipitationSum: List<Double> = emptyList()
)

data class DailyForecast(
    val dateLabel: String,
    val weatherCode: Int,
    val conditionLabel: String,
    val tempMaxC: Double,
    val tempMinC: Double,
    val rainMm: Double
)

data class WeatherSnapshot(
    val regionName: String,
    val temperatureC: Double,
    val humidityPercent: Int,
    val precipitationMm: Double,
    val windSpeedKmh: Double,
    val weatherCode: Int,
    val conditionLabel: String,
    val fetchedAtMillis: Long,
    val fromOfflineCache: Boolean,
    val forecasts: List<DailyForecast>
)

data class AgronomyCareTip(
    val id: String,
    val title: String,
    val category: String,
    val severity: AlertPriority,
    val actionSteps: String,
    val rationale: String
)

object AgronomyCareEngine {

    fun wmoCodeToIndonesian(code: Int): String = when (code) {
        0 -> "Cerah"
        1, 2 -> "Cerah Berawan"
        3 -> "Berawan Tebal"
        45, 48 -> "Berkabut"
        51, 53, 55 -> "Gerimis"
        61, 63 -> "Hujan Ringan-Sedang"
        65, 80, 81, 82 -> "Hujan Lebat"
        95, 96, 99 -> "Badai Petir"
        else -> "Berawan"
    }

    fun generateRecommendations(
        weather: WeatherSnapshot,
        activeStage: GrowthStage
    ): List<AgronomyCareTip> {
        val tips = mutableListOf<AgronomyCareTip>()
        val next3DaysRain = weather.forecasts.take(3).sumOf { it.rainMm }

        // 1. Rainfall & Fertilization / Drainage logic
        if (weather.precipitationMm >= 5.0 || next3DaysRain >= 35.0) {
            tips.add(
                AgronomyCareTip(
                    id = "rain_drainage",
                    title = "Optimalkan Drainase & Tunda Pemupukan Tabur",
                    category = "Drainase & Pupuk",
                    severity = AlertPriority.TINGGI,
                    actionSteps = "Bersihkan saluran pembuangan antar bedengan agar akar jagung tidak tergenang >24 jam. Tunda tabur Urea/NPK hingga hujan mereda untuk mencegah pencucian unsur hara.",
                    rationale = "Curah hujan saat ini ${String.format("%.1f", weather.precipitationMm)} mm dengan prakiraan 3 hari ${String.format("%.1f", next3DaysRain)} mm."
                )
            )
        } else if (weather.temperatureC >= 32.0 && next3DaysRain < 5.0) {
            tips.add(
                AgronomyCareTip(
                    id = "heat_irrigation",
                    title = "Jadwalkan Pengairan Pagi / Sore Hari",
                    category = "Irigasi",
                    severity = AlertPriority.TINGGI,
                    actionSteps = "Lakukan pengairan leb ringan pukul 06.00-08.00 atau setelah 16.00. Hindari penyiraman siang hari agar penguapan rendah dan daun tidak stres panas.",
                    rationale = "Suhu tinggi (${String.format("%.1f", weather.temperatureC)}°C) dengan potensi hujan sangat rendah."
                )
            )
        } else {
            tips.add(
                AgronomyCareTip(
                    id = "optimal_fertilize",
                    title = "Jendela Ideal Pemupukan Susulan",
                    category = "Pemupukan",
                    severity = AlertPriority.RENDAH,
                    actionSteps = "Kondisi kelembapan tanah dan cuaca mendukung aplikasi pupuk tugal sedalam 5 cm berjarak 7-10 cm dari batang lalu tutup tanah agar nitrogen tidak menguap.",
                    rationale = "Suhu ${String.format("%.1f", weather.temperatureC)}°C dan hujan ringan terkendali."
                )
            )
        }

        // 2. Wind & Spraying Safety
        if (weather.windSpeedKmh >= 18.0) {
            tips.add(
                AgronomyCareTip(
                    id = "wind_spray_stop",
                    title = "Tunda Penyemprotan Pestisida & Pupuk Daun",
                    category = "Pengendalian Hama",
                    severity = AlertPriority.TINGGI,
                    actionSteps = "Kecepatan angin terlalu kencang sehingga semprotan mudah terbawa (drift) dan tidak efektif. Jadwalkan ulang penyemprotan pagi hari saat angin <12 km/jam.",
                    rationale = "Kecepatan angin tercatat ${String.format("%.1f", weather.windSpeedKmh)} km/jam."
                )
            )
        }

        // 3. Humidity & Fungal / Downy Mildew Disease Risk
        if (weather.humidityPercent >= 82) {
            tips.add(
                AgronomyCareTip(
                    id = "humidity_fungus",
                    title = "Waspada Bulai (Peronosclerospora) & Hawar Daun",
                    category = "Proteksi Penyakit",
                    severity = AlertPriority.SEDANG,
                    actionSteps = "Lakukan sanitasi gulma bawah tajuk untuk melancarkan sirkulasi udara. Cek pucuk daun setiap pagi; jika ditemukan garis klorosis putih-kuning, segera cabut tanaman terserang dan aplikasikan fungisida berbahan aktif dimetomorf/metalaksil.",
                    rationale = "Kelembapan udara tinggi (${weather.humidityPercent}%) memicu sporulasi jamur."
                )
            )
        }

        // 4. Growth-Stage Specific Guidance
        val stageTip = when (activeStage) {
            GrowthStage.PERSIAPAN, GrowthStage.TANAM -> AgronomyCareTip(
                id = "stage_plant",
                title = "Fase ${activeStage.label}: Perlakuan Benih & Pupuk Dasar",
                category = "Fase Tanam",
                severity = AlertPriority.SEDANG,
                actionSteps = "Pastikan jarak tanam presisi (70x20 cm atau legowo 2:1), berikan seed treatment anti-bulai, dan aplikasikan pupuk dasar NPK Phonska pada 7-10 HST.",
                rationale = "Keseragaman tumbuh di 14 HST menentukan 40% potensi bobot tongkol panen."
            )
            GrowthStage.VEGETATIF -> AgronomyCareTip(
                id = "stage_veg",
                title = "Fase Vegetatif (15-45 HST): Pemupukan Susulan & Penyiangan",
                category = "Fase Vegetatif",
                severity = AlertPriority.SEDANG,
                actionSteps = "Berikan pupuk susulan Urea + NPK pada 21-30 HST disertai pembumbunan batang untuk memperkuat akar tunjang. Pantau ulat grayak (Spodoptera frugiperda) di pucuk daun.",
                rationale = "Kebutuhan Nitrogen puncak terjadi pada fase pembesaran batang dan daun."
            )
            GrowthStage.BERBUNGA -> AgronomyCareTip(
                id = "stage_flower",
                title = "Fase Berbunga (46-65 HST): Periode Kritis Penyerbukan",
                category = "Fase Generatif",
                severity = AlertPriority.TINGGI,
                actionSteps = "Jaga kelembapan tanah stabil — kekeringan di fase keluar rambut (silking) dapat menurunkan hasil hingga 35%. Hindari penyemprotan insektisida pada pagi hari saat penyerbukan aktif.",
                rationale = "Penyerbukan seragam menjamin barisan biji tongkol penuh hingga ujung."
            )
            GrowthStage.PENGISIAN_BIJI -> AgronomyCareTip(
                id = "stage_fill",
                title = "Fase Pengisian Biji (66-90 HST): Fokus Kalium & Proteksi Tongkol",
                category = "Pengisian Biji",
                severity = AlertPriority.SEDANG,
                actionSteps = "Pastikan suplai Kalium tercukupi agar biji bernas dan bobot pipilan maksimal. Waspadai penggerek tongkol dan kurangi penggenangan air menjelang masak fisiologis.",
                rationale = "Fase ini menentukan rendemen pipilan kering dan kualitas Grade A."
            )
            GrowthStage.SIAP_PANEN, GrowthStage.PANEN -> AgronomyCareTip(
                id = "stage_harvest",
                title = "Fase Panen & Pasca-Panen: Target Kadar Air 14-15%",
                category = "Pasca-Panen",
                severity = if (next3DaysRain >= 15.0) AlertPriority.TINGGI else AlertPriority.SEDANG,
                actionSteps = if (next3DaysRain >= 15.0) {
                    "Prakiraan hujan dalam 3 hari ke depan! Siapkan terpal kedap air, lantai jemur miring, atau dryer mekanis agar pipilan tidak berjamur aflatoksin."
                } else {
                    "Cuaca mendukung penjemuran alami! Panen saat kelobot kering kecokelatan (black layer terbentuk), pipil segera, dan jemur hingga kadar air 14-15% untuk harga Grade A tertinggi di pengepul."
                },
                rationale = "Selisih kadar air 15% vs 22% berdampak langsung Rp 800-1.400/kg pada harga jual."
            )
        }
        tips.add(stageTip)

        return tips
    }
}
