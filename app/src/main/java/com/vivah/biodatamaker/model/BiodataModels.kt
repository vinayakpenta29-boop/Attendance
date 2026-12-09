package com.vivah.biodatamaker.model

import android.graphics.Bitmap
import android.graphics.Color
import java.util.UUID

enum class AppLanguage {
    MARATHI,
    ENGLISH
}

enum class BiodataTheme(
    val sidebarTopColor: Int,
    val sidebarBottomColor: Int,
    val primaryTextColor: Int,
    val sectionTitleColor: Int,
    val accentGoldColor: Int,
    val pageBackgroundColor: Int,
    val valueBlueColor: Int
) {
    ROYAL_PURPLE_GOLD(
        sidebarTopColor = Color.parseColor("#7C2AE8"),
        sidebarBottomColor = Color.parseColor("#5B21B6"),
        primaryTextColor = Color.parseColor("#991B1B"),
        sectionTitleColor = Color.parseColor("#6D28D9"),
        accentGoldColor = Color.parseColor("#B45309"),
        pageBackgroundColor = Color.parseColor("#FFFDF7"),
        valueBlueColor = Color.parseColor("#1D4ED8")
    ),
    MARATHA_CRIMSON_GOLD(
        sidebarTopColor = Color.parseColor("#BE123C"),
        sidebarBottomColor = Color.parseColor("#881337"),
        primaryTextColor = Color.parseColor("#881337"),
        sectionTitleColor = Color.parseColor("#BE123C"),
        accentGoldColor = Color.parseColor("#B45309"),
        pageBackgroundColor = Color.parseColor("#FFFBF5"),
        valueBlueColor = Color.parseColor("#1E3A8A")
    ),
    EMERALD_IVORY(
        sidebarTopColor = Color.parseColor("#047857"),
        sidebarBottomColor = Color.parseColor("#064E3B"),
        primaryTextColor = Color.parseColor("#065F46"),
        sectionTitleColor = Color.parseColor("#047857"),
        accentGoldColor = Color.parseColor("#B45309"),
        pageBackgroundColor = Color.parseColor("#F7FDF9"),
        valueBlueColor = Color.parseColor("#1E40AF")
    ),
    PEACOCK_TEAL(
        sidebarTopColor = Color.parseColor("#0F766E"),
        sidebarBottomColor = Color.parseColor("#115E59"),
        primaryTextColor = Color.parseColor("#134E4A"),
        sectionTitleColor = Color.parseColor("#0F766E"),
        accentGoldColor = Color.parseColor("#C2410C"),
        pageBackgroundColor = Color.parseColor("#F8FAFC"),
        valueBlueColor = Color.parseColor("#1D4ED8")
    )
}

data class DynamicField(
    val id: String = UUID.randomUUID().toString(),
    var labelMr: String,
    var labelEn: String,
    var value: String
) {
    fun displayLabel(lang: AppLanguage): String =
        if (lang == AppLanguage.MARATHI) labelMr.ifBlank { labelEn } else labelEn.ifBlank { labelMr }
}

data class CityCoord(
    val nameMr: String,
    val nameEn: String,
    val lat: Double,
    val lon: Double
) {
    override fun toString(): String = "$nameMr ($nameEn)"
}

data class PlanetPlacement(
    val shortMr: String,
    val shortEn: String,
    val degreeInSign: Int
)

data class KundliData(
    val lagnaRashi: Int, // 1..12
    val housePlanets: Map<Int, List<PlanetPlacement>>, // House 1..12 -> Planets
    val janmaAkshar: String,
    val nakshatraMr: String,
    val nakshatraEn: String,
    val charan: Int,
    val rashiMr: String,
    val rashiEn: String,
    val nadiMr: String,
    val nadiEn: String,
    val yoniMr: String,
    val yoniEn: String,
    val ganMr: String,
    val ganEn: String,
    val padMr: String,
    val padEn: String
)

data class BiodataState(
    var language: AppLanguage = AppLanguage.MARATHI,
    var theme: BiodataTheme = BiodataTheme.ROYAL_PURPLE_GOLD,
    var sacredHeader: String = "|| श्री गणेशाय नमः ||",
    var fullName: String = "चि. निलेश नंदकुमार",
    var birthYear: Int = 1999,
    var birthMonth: Int = 5, // 1..12
    var birthDay: Int = 29,
    var birthHour: Int = 20, // 24h
    var birthMinute: Int = 50,
    var birthCity: CityCoord = CityDatabase.CITIES.first(),
    var photoBitmap: Bitmap? = null,
    var photoZoom: Float = 1.0f,
    var photoPanY: Float = 0.0f,
    var personalFields: MutableList<DynamicField> = mutableListOf(),
    var familyFields: MutableList<DynamicField> = mutableListOf(),
    var kundliData: KundliData
)

object CityDatabase {
    val CITIES = listOf(
        CityCoord("सोलापूर", "Solapur", 17.6599, 75.9064),
        CityCoord("पुणे", "Pune", 18.5204, 73.8567),
        CityCoord("मुंबई", "Mumbai", 19.0760, 72.8777),
        CityCoord("कोल्हापूर", "Kolhapur", 16.7050, 74.2433),
        CityCoord("सांगली", "Sangli", 16.8524, 74.5815),
        CityCoord("सातारा", "Satara", 17.6805, 74.0183),
        CityCoord("नाशिक", "Nashik", 19.9975, 73.7898),
        CityCoord("छत्रपती संभाजीनगर", "Chhatrapati Sambhajinagar", 19.8762, 75.3433),
        CityCoord("नागपूर", "Nagpur", 21.1458, 79.0882),
        CityCoord("अहिल्यानगर", "Ahilyanagar", 19.0948, 74.7480),
        CityCoord("लातूर", "Latur", 18.4088, 76.5604),
        CityCoord("नांदेड", "Nanded", 19.1383, 77.3210),
        CityCoord("जळगाव", "Jalgaon", 21.0077, 75.5626),
        CityCoord("अमरावती", "Amravati", 20.9320, 77.7523),
        CityCoord("अकोला", "Akola", 20.7002, 77.0082),
        CityCoord("रत्नागिरी", "Ratnagiri", 16.9902, 73.3120),
        CityCoord("बेळगाव", "Belagavi", 15.8497, 74.4977),
        CityCoord("हैदराबाद", "Hyderabad", 17.3850, 78.4867),
        CityCoord("बेंगळुरू", "Bengaluru", 12.9716, 77.5946),
        CityCoord("नवी दिल्ली", "New Delhi", 28.6139, 77.2090)
    )
}
