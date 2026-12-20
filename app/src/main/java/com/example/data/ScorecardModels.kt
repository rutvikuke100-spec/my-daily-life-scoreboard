package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

const val PLEDGE_TITLE = "माझा जीवनसंकल्प"
const val PLEDGE_TEXT =
    "\"मी स्वतः निरोगी, आनंदी, स्वतंत्र आणि आर्थिकदृष्ट्या समृद्ध जीवन जगतो. इतरांना सक्षम करतो आणि जीवनाचा उत्सव साजरा करतो.\""

enum class SectionId(
    val code: String,
    val titleMr: String,
    val subtitleEn: String,
    val shortLabel: String,
    val defaultMax: Int
) {
    A(
        code = "A",
        titleMr = "विभाग अ: आरोग्य व ऊर्जा",
        subtitleEn = "Health & Energy",
        shortLabel = "अ",
        defaultMax = 20
    ),
    B(
        code = "B",
        titleMr = "विभाग ब: मन, आनंद व नातेसंबंध",
        subtitleEn = "Mind, Joy & Relationships",
        shortLabel = "ब",
        defaultMax = 20
    ),
    C(
        code = "C",
        titleMr = "विभाग क: स्वावलंबन व आर्थिक समृद्धी",
        subtitleEn = "Growth & Prosperity",
        shortLabel = "क",
        defaultMax = 20
    ),
    D(
        code = "D",
        titleMr = "विभाग ड: सेवा, सक्षमीकरण व उत्सव",
        subtitleEn = "Empowerment & Celebration",
        shortLabel = "ड",
        defaultMax = 15
    );

    companion object {
        fun fromCode(code: String): SectionId =
            entries.firstOrNull { it.code == code } ?: A
    }
}

data class SectionDiscrepancy(
    val section: SectionId,
    val enteredText: String,
    val enteredValue: Int?,
    val actualValue: Int
)

sealed class VerificationResult {
    data object Idle : VerificationResult()
    data class ExactMatch(val grandTotal: Int, val maxPossible: Int) : VerificationResult()
    data class Mismatch(
        val sectionIssues: List<SectionDiscrepancy>,
        val grandEnteredText: String,
        val grandEnteredValue: Int?,
        val grandActualValue: Int,
        val grandMatches: Boolean
    ) : VerificationResult()
}

data class ReminderSettings(
    val enabled: Boolean = false,
    val hour: Int = 21,
    val minute: Int = 0
) {
    fun formattedTime(): String {
        val amPm = if (hour >= 12) "PM" else "AM"
        val displayHour = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        return String.format(Locale.US, "%02d:%02d %s", displayHour, minute, amPm)
    }
}

data class DailyHistorySummary(
    val dateKey: String,
    val userName: String,
    val checkedCount: Int,
    val actualTotal: Int,
    val manualGrandTotal: Int?,
    val sectionActuals: Map<SectionId, Int>,
    val isVerifiedCorrect: Boolean,
    val updatedAt: Long
)

object DateUtils {
    private val keyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val marathiMonths = arrayOf(
        "जानेवारी", "फेब्रुवारी", "मार्च", "एप्रिल", "मे", "जून",
        "जुलै", "ऑगस्ट", "सप्टेंबर", "ऑक्टोबर", "नोव्हेंबर", "डिसेंबर"
    )

    private val marathiDays = arrayOf(
        "रविवार", "सोमवार", "मंगळवार", "बुधवार", "गुरुवार", "शुक्रवार", "शनिवार"
    )

    fun todayKey(): String = keyFormat.format(Calendar.getInstance().time)

    fun shiftDateKey(dateKey: String, days: Int): String {
        val cal = parseToCalendar(dateKey)
        cal.add(Calendar.DAY_OF_MONTH, days)
        return keyFormat.format(cal.time)
    }

    fun formatDisplayMr(dateKey: String): String {
        val cal = parseToCalendar(dateKey)
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = marathiMonths[cal.get(Calendar.MONTH)]
        val year = cal.get(Calendar.YEAR)
        return "$day $month $year"
    }

    fun formatDayOfWeekMr(dateKey: String): String {
        val cal = parseToCalendar(dateKey)
        val dow = cal.get(Calendar.DAY_OF_WEEK) - 1
        return marathiDays.getOrElse(dow) { "" }
    }

    fun isToday(dateKey: String): Boolean = dateKey == todayKey()

    fun parseToCalendar(dateKey: String): Calendar {
        val cal = Calendar.getInstance()
        runCatching {
            keyFormat.parse(dateKey)?.let { cal.time = it }
        }
        return cal
    }
}
