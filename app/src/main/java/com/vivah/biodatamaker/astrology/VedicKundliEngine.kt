package com.vivah.biodatamaker.astrology

import com.vivah.biodatamaker.model.CityCoord
import com.vivah.biodatamaker.model.KundliData
import com.vivah.biodatamaker.model.PlanetPlacement
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * Offline Vedic Astrology & Lagna Kundli Calculator (Lahiri Ayanamsa).
 * Computes Lagna Rashi, 9 Grahas with degree placements, Nakshatra, Charan,
 * Janma Akshar, Rashi, Nadi, Yoni, Gan, and Pad.
 */
object VedicKundliEngine {

    private data class NakshatraMeta(
        val nameMr: String,
        val nameEn: String,
        val rashiIndex: Int, // 0..11
        val nadiMr: String,
        val nadiEn: String,
        val yoniMr: String,
        val yoniEn: String,
        val ganMr: String,
        val ganEn: String,
        val padas: List<String>
    )

    private val RASHI_NAMES_MR = listOf(
        "मेष", "वृषभ", "मिथुन", "कर्क", "सिंह", "कन्या",
        "तूळ", "वृश्चिक", "धनु", "मकर", "कुंभ", "मीन"
    )

    private val RASHI_NAMES_EN = listOf(
        "Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo",
        "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces"
    )

    private val NAKSHATRAS = listOf(
        NakshatraMeta("अश्विनी", "Ashwini", 0, "आद्य", "Adi", "अश्व", "Ashwa", "देव", "Deva", listOf("चू", "चे", "चो", "ला")),
        NakshatraMeta("भरणी", "Bharani", 0, "मध्य", "Madhya", "गज", "Gaja", "मनुष्य", "Manushya", listOf("ली", "लू", "ले", "लो")),
        NakshatraMeta("कृत्तिका", "Krittika", 1, "अंत्य", "Antya", "मेष", "Mesha", "राक्षस", "Rakshasa", listOf("अ", "ई", "उ", "ए")),
        NakshatraMeta("रोहिणी", "Rohini", 1, "अंत्य", "Antya", "सर्प", "Sarpa", "मनुष्य", "Manushya", listOf("ओ", "वा", "वी", "वु")),
        NakshatraMeta("मृगशीर्ष", "Mrigashira", 2, "मध्य", "Madhya", "सर्प", "Sarpa", "देव", "Deva", listOf("वे", "वो", "का", "की")),
        NakshatraMeta("आर्द्रा", "Ardra", 2, "आद्य", "Adi", "श्वान", "Shwan", "मनुष्य", "Manushya", listOf("कू", "घ", "ङ", "छ")),
        NakshatraMeta("पुनर्वसु", "Punarvasu", 3, "आद्य", "Adi", "मार्जार", "Marjar", "देव", "Deva", listOf("के", "को", "हा", "ही")),
        NakshatraMeta("पुष्य", "Pushya", 3, "मध्य", "Madhya", "मेष", "Mesha", "देव", "Deva", listOf("हू", "हे", "हो", "डा")),
        NakshatraMeta("आश्लेषा", "Ashlesha", 3, "अंत्य", "Antya", "मार्जार", "Marjar", "राक्षस", "Rakshasa", listOf("डी", "डू", "डे", "डो")),
        NakshatraMeta("मघा", "Magha", 4, "अंत्य", "Antya", "मूषक", "Mushak", "राक्षस", "Rakshasa", listOf("मा", "मी", "मू", "मे")),
        NakshatraMeta("पूर्वा फाल्गुनी", "Purva Phalguni", 4, "मध्य", "Madhya", "मूषक", "Mushak", "मनुष्य", "Manushya", listOf("मो", "टा", "टी", "टू")),
        NakshatraMeta("उत्तरा फाल्गुनी", "Uttara Phalguni", 5, "आद्य", "Adi", "गो", "Gau", "मनुष्य", "Manushya", listOf("टे", "टो", "पा", "पी")),
        NakshatraMeta("हस्त", "Hasta", 5, "आद्य", "Adi", "महिष", "Mahish", "देव", "Deva", listOf("पू", "ष", "ण", "ठ")),
        NakshatraMeta("चित्रा", "Chitra", 6, "मध्य", "Madhya", "व्याघ्र", "Vyaghra", "राक्षस", "Rakshasa", listOf("पे", "पो", "रा", "री")),
        NakshatraMeta("स्वाती", "Swati", 6, "अंत्य", "Antya", "महिष", "Mahish", "देव", "Deva", listOf("रू", "रे", "रो", "ता")),
        NakshatraMeta("विशाखा", "Vishakha", 7, "अंत्य", "Antya", "व्याघ्र", "Vyaghra", "राक्षस", "Rakshasa", listOf("ती", "तू", "ते", "तो")),
        NakshatraMeta("अनुराधा", "Anuradha", 7, "मध्य", "Madhya", "मृग", "Mriga", "देव", "Deva", listOf("ना", "नी", "नू", "ने")),
        NakshatraMeta("ज्येष्ठा", "Jyeshtha", 7, "आद्य", "Adi", "मृग", "Mriga", "राक्षस", "Rakshasa", listOf("नो", "या", "यी", "यू")),
        NakshatraMeta("मूळ", "Mula", 8, "आद्य", "Adi", "श्वान", "Shwan", "राक्षस", "Rakshasa", listOf("ये", "यो", "भा", "भी")),
        NakshatraMeta("पूर्वाषाढा", "Purva Ashadha", 8, "मध्य", "Madhya", "वानर", "Vanar", "मनुष्य", "Manushya", listOf("भू", "धा", "फा", "ढा")),
        NakshatraMeta("उत्तराषाढा", "Uttara Ashadha", 9, "अंत्य", "Antya", "नकुल", "Nakul", "मनुष्य", "Manushya", listOf("भे", "भो", "जा", "जी")),
        NakshatraMeta("श्रवण", "Shravana", 9, "अंत्य", "Antya", "वानर", "Vanar", "देव", "Deva", listOf("खी", "खू", "खे", "खो")),
        NakshatraMeta("धनिष्ठा", "Dhanishta", 10, "मध्य", "Madhya", "सिंह", "Simha", "राक्षस", "Rakshasa", listOf("गा", "गी", "गू", "गे")),
        NakshatraMeta("शततारका", "Shatabhisha", 10, "आद्य", "Adi", "अश्व", "Ashwa", "राक्षस", "Rakshasa", listOf("गो", "सा", "सी", "सू")),
        NakshatraMeta("पूर्वा भाद्रपदा", "Purva Bhadrapada", 11, "आद्य", "Adi", "सिंह", "Simha", "मनुष्य", "Manushya", listOf("से", "सो", "दा", "दी")),
        NakshatraMeta("उत्तरा भाद्रपदा", "Uttara Bhadrapada", 11, "मध्य", "Madhya", "गो", "Gau", "मनुष्य", "Manushya", listOf("दू", "थ", "झ", "ञ")),
        NakshatraMeta("रेवती", "Revati", 11, "अंत्य", "Antya", "गज", "Gaja", "देव", "Deva", listOf("दे", "दो", "चा", "ची"))
    )

    fun calculateKundli(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        city: CityCoord
    ): KundliData {
        // Convert IST (UTC + 5.5) to Universal Time (UT)
        val istHours = hour + minute / 60.0
        val utHours = istHours - 5.5
        val jd = toJulianDay(year, month, day, utHours)
        val d = jd - 2451545.0 // Days since J2000.0
        val t = d / 36525.0

        // Lahiri Ayanamsa (approximate precession)
        val ayanamsa = 23.853 + 0.013969 * (year - 2000 + (month - 1) / 12.0)

        // Tropical longitudes -> Sidereal longitudes
        val sunTrop = norm360(280.460 + 0.9856474 * d + 1.915 * sinDeg(357.528 + 0.9856003 * d) + 0.020 * sinDeg(2 * (357.528 + 0.9856003 * d)))
        val moonTrop = norm360(
            218.316 + 13.176396 * d
                    + 6.289 * sinDeg(134.963 + 13.064993 * d)
                    - 1.274 * sinDeg(259.27 - 13.176396 * d)
                    + 0.658 * sinDeg(235.70 + 24.38150 * d)
        )
        val marsTrop = norm360(355.433 + 0.5240207 * d + 10.691 * sinDeg(19.373 + 0.5240207 * d))
        val mercuryTrop = norm360(sunTrop + 22.5 * sinDeg(174.795 + 4.0923344 * d))
        val jupiterTrop = norm360(34.351 + 0.0830912 * d + 5.555 * sinDeg(20.020 + 0.0830853 * d))
        val venusTrop = norm360(sunTrop + 45.8 * sinDeg(50.416 + 1.6021302 * d))
        val saturnTrop = norm360(50.077 + 0.0334596 * d + 6.406 * sinDeg(317.020 + 0.0334442 * d))
        val rahuTrop = norm360(125.0445 - 0.05295377 * d)
        val ketuTrop = norm360(rahuTrop + 180.0)

        val sunSid = norm360(sunTrop - ayanamsa)
        val moonSid = norm360(moonTrop - ayanamsa)
        val marsSid = norm360(marsTrop - ayanamsa)
        val mercurySid = norm360(mercuryTrop - ayanamsa)
        val jupiterSid = norm360(jupiterTrop - ayanamsa)
        val venusSid = norm360(venusTrop - ayanamsa)
        val saturnSid = norm360(saturnTrop - ayanamsa)
        val rahuSid = norm360(rahuTrop - ayanamsa)
        val ketuSid = norm360(ketuTrop - ayanamsa)

        // Ascendant (Lagna) computation
        val gmst = norm360(280.46061837 + 360.98564736629 * d + 0.000387933 * t * t)
        val lst = norm360(gmst + city.lon)
        val eps = 23.439291 - 0.0130042 * t

        val lstRad = Math.toRadians(lst)
        val epsRad = Math.toRadians(eps)
        val latRad = Math.toRadians(city.lat)

        val ascTropRad = atan2(
            cos(lstRad),
            -(sin(lstRad) * cos(epsRad) + tan(latRad) * sin(epsRad))
        )
        val ascTrop = norm360(Math.toDegrees(ascTropRad))
        val ascSid = norm360(ascTrop - ayanamsa)

        val lagnaRashi = floor(ascSid / 30.0).toInt() + 1 // 1..12

        // Map planets to Rashi (1..12) and North Indian House (1..12)
        val rawPlanets = listOf(
            Triple("र", "Su", sunSid),
            Triple("चं", "Mo", moonSid),
            Triple("मं", "Ma", marsSid),
            Triple("बु", "Me", mercurySid),
            Triple("गु", "Ju", jupiterSid),
            Triple("शु", "Ve", venusSid),
            Triple("श", "Sa", saturnSid),
            Triple("रा", "Ra", rahuSid),
            Triple("के", "Ke", ketuSid)
        )

        val houseMap = (1..12).associateWith { mutableListOf<PlanetPlacement>() }
        for ((mr, en, lon) in rawPlanets) {
            val planetRashi = floor(lon / 30.0).toInt() + 1 // 1..12
            val deg = floor(lon % 30.0).toInt()
            val house = ((planetRashi - lagnaRashi + 12) % 12) + 1 // 1..12
            houseMap[house]?.add(PlanetPlacement(mr, en, deg))
        }

        // Moon Nakshatra & Charan (each Nakshatra = 13°20' = 13.333333°)
        val nakSpan = 360.0 / 27.0
        val padaSpan = nakSpan / 4.0
        val nakIndex = floor(moonSid / nakSpan).toInt().coerceIn(0, 26)
        val charan = (floor((moonSid % nakSpan) / padaSpan).toInt() + 1).coerceIn(1, 4)

        val meta = NAKSHATRAS[nakIndex]
        val janmaAkshar = meta.padas[charan - 1]
        val rashiIdx = floor(moonSid / 30.0).toInt().coerceIn(0, 11)

        // Pad (Paya) based on Moon's house from Lagna
        val moonHouse = ((rashiIdx + 1 - lagnaRashi + 12) % 12) + 1
        val (padMr, padEn) = when (moonHouse) {
            1, 6, 11 -> "सुवर्ण" to "Gold (Suvarna)"
            2, 5, 9 -> "रजत" to "Silver (Rajat)"
            3, 7, 10 -> "ताम्र" to "Copper (Tamra)"
            else -> "लोह" to "Iron (Loha)"
        }

        return KundliData(
            lagnaRashi = lagnaRashi,
            housePlanets = houseMap,
            janmaAkshar = janmaAkshar,
            nakshatraMr = meta.nameMr,
            nakshatraEn = meta.nameEn,
            charan = charan,
            rashiMr = RASHI_NAMES_MR[rashiIdx],
            rashiEn = RASHI_NAMES_EN[rashiIdx],
            nadiMr = meta.nadiMr,
            nadiEn = meta.nadiEn,
            yoniMr = meta.yoniMr,
            yoniEn = meta.yoniEn,
            ganMr = meta.ganMr,
            ganEn = meta.ganEn,
            padMr = padMr,
            padEn = padEn
        )
    }

    private fun toJulianDay(year: Int, month: Int, day: Int, utHours: Double): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + utHours / 24.0 + b - 1524.5
    }

    private fun norm360(deg: Double): Double {
        var x = deg % 360.0
        if (x < 0) x += 360.0
        return x
    }

    private fun sinDeg(deg: Double): Double = sin(Math.toRadians(deg))
}
