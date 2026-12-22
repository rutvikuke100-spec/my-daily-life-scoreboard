package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

const val FIXED_MAX_TOTAL = 75
const val PLEDGE_TITLE = "माझा जीवनसंकल्प"
const val PLEDGE_TEXT =
    "\"मी स्वतः निरोगी, आनंदी, स्वतंत्र आणि आर्थिकदृष्ट्या समृद्ध जीवन जगतो. इतरांना सक्षम करतो आणि जीवनाचा उत्सव साजरा करतो.\""

enum class AppLanguage(val code: String, val toggleLabel: String) {
    MR("mr", "म"),
    EN("en", "EN");

    companion object {
        fun fromCode(code: String): AppLanguage =
            entries.firstOrNull { it.code == code } ?: MR
    }
}

enum class SectionId(
    val code: String,
    val titleMr: String,
    val titleEn: String,
    val subtitleEn: String,
    val shortLabelMr: String,
    val shortLabelEn: String,
    val defaultMax: Int
) {
    A(
        code = "A",
        titleMr = "विभाग १",
        titleEn = "Category 1",
        subtitleEn = "Category 1",
        shortLabelMr = "१",
        shortLabelEn = "1",
        defaultMax = 41
    ),
    B(
        code = "B",
        titleMr = "विभाग २",
        titleEn = "Category 2",
        subtitleEn = "Category 2",
        shortLabelMr = "२",
        shortLabelEn = "2",
        defaultMax = 10
    ),
    C(
        code = "C",
        titleMr = "विभाग ३",
        titleEn = "Category 3",
        subtitleEn = "Category 3",
        shortLabelMr = "३",
        shortLabelEn = "3",
        defaultMax = 10
    ),
    D(
        code = "D",
        titleMr = "विभाग ४",
        titleEn = "Category 4",
        subtitleEn = "Category 4",
        shortLabelMr = "४",
        shortLabelEn = "4",
        defaultMax = 9
    ),
    E(
        code = "E",
        titleMr = "विभाग ५",
        titleEn = "Category 5",
        subtitleEn = "Category 5",
        shortLabelMr = "५",
        shortLabelEn = "5",
        defaultMax = 5
    );

    fun localizedTitle(lang: AppLanguage, customTitles: Map<SectionId, String> = emptyMap()): String {
        val custom = customTitles[this]?.trim().orEmpty()
        return custom.ifEmpty { if (lang == AppLanguage.MR) titleMr else titleEn }
    }

    fun localizedShort(lang: AppLanguage): String = if (lang == AppLanguage.MR) shortLabelMr else shortLabelEn

    val shortLabel: String get() = shortLabelMr

    companion object {
        fun fromCode(code: String): SectionId =
            entries.firstOrNull { it.code == code } ?: A
    }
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
    val sectionActuals: Map<SectionId, Int>,
    val isStreakDay: Boolean,
    val updatedAt: Long
)

object DateUtils {
    private val keyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val marathiMonths = arrayOf(
        "जानेवारी", "फेब्रुवारी", "मार्च", "एप्रिल", "मे", "जून",
        "जुलै", "ऑगस्ट", "सप्टेंबर", "ऑक्टोबर", "नोव्हेंबर", "डिसेंबर"
    )

    private val englishMonths = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    private val marathiDays = arrayOf(
        "रविवार", "सोमवार", "मंगळवार", "बुधवार", "गुरुवार", "शुक्रवार", "शनिवार"
    )

    private val englishDays = arrayOf(
        "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"
    )

    fun todayKey(): String = keyFormat.format(Calendar.getInstance().time)

    fun shiftDateKey(dateKey: String, days: Int): String {
        val cal = parseToCalendar(dateKey)
        cal.add(Calendar.DAY_OF_MONTH, days)
        return keyFormat.format(cal.time)
    }

    fun formatDisplay(dateKey: String, lang: AppLanguage): String {
        val cal = parseToCalendar(dateKey)
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val year = cal.get(Calendar.YEAR)
        return if (lang == AppLanguage.MR) {
            "$day ${marathiMonths[cal.get(Calendar.MONTH)]} $year"
        } else {
            "$day ${englishMonths[cal.get(Calendar.MONTH)]} $year"
        }
    }

    fun formatDisplayMr(dateKey: String): String = formatDisplay(dateKey, AppLanguage.MR)

    fun formatDayOfWeek(dateKey: String, lang: AppLanguage): String {
        val cal = parseToCalendar(dateKey)
        val dow = cal.get(Calendar.DAY_OF_WEEK) - 1
        return if (lang == AppLanguage.MR) {
            marathiDays.getOrElse(dow) { "" }
        } else {
            englishDays.getOrElse(dow) { "" }
        }
    }

    fun formatDayOfWeekMr(dateKey: String): String = formatDayOfWeek(dateKey, AppLanguage.MR)

    fun isToday(dateKey: String): Boolean = dateKey == todayKey()

    fun parseToCalendar(dateKey: String): Calendar {
        val cal = Calendar.getInstance()
        runCatching {
            keyFormat.parse(dateKey)?.let { cal.time = it }
        }
        return cal
    }
}
