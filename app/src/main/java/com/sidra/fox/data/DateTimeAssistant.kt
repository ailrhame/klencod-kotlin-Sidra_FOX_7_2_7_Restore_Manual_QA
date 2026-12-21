package com.sidra.fox.data

import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Deterministic Gregorian date calculations. No network or language-model inference is used. */
object DateTimeAssistant {
    private val months = mapOf(
        "يناير" to 1, "كانون الثاني" to 1, "فبراير" to 2, "شباط" to 2,
        "مارس" to 3, "اذار" to 3, "آذار" to 3, "ابريل" to 4, "أبريل" to 4, "نيسان" to 4,
        "مايو" to 5, "ايار" to 5, "أيار" to 5, "يونيو" to 6, "حزيران" to 6,
        "يوليو" to 7, "تموز" to 7, "اغسطس" to 8, "أغسطس" to 8, "آب" to 8,
        "سبتمبر" to 9, "ايلول" to 9, "أيلول" to 9, "اكتوبر" to 10, "أكتوبر" to 10, "تشرين الاول" to 10,
        "نوفمبر" to 11, "تشرين الثاني" to 11, "ديسمبر" to 12, "كانون الاول" to 12
    )
    private val digits = mapOf('٠' to '0', '١' to '1', '٢' to '2', '٣' to '3', '٤' to '4', '٥' to '5', '٦' to '6', '٧' to '7', '٨' to '8', '٩' to '9')
    private fun normalize(s: String) = s.map { digits[it] ?: it }.joinToString("").replace('／','/').replace('٫','.')
    private fun parseDate(raw: String): LocalDate? {
        val s = normalize(raw).trim().replace('،',' ').replace(',', ' ')
        Regex("(?<!\\d)(\\d{4})[-/.](\\d{1,2})[-/.](\\d{1,2})(?!\\d)").find(s)?.let { m ->
            return runCatching { LocalDate.of(m.groupValues[1].toInt(),m.groupValues[2].toInt(),m.groupValues[3].toInt()) }.getOrNull()
        }
        Regex("(?<!\\d)(\\d{1,2})[-/.](\\d{1,2})[-/.](\\d{4})(?!\\d)").find(s)?.let { m ->
            return runCatching { LocalDate.of(m.groupValues[3].toInt(),m.groupValues[2].toInt(),m.groupValues[1].toInt()) }.getOrNull()
        }
        val monthPattern = months.entries.sortedByDescending { it.key.length }.joinToString("|") { Regex.escape(it.key) }
        Regex("(?i)(\\d{1,2})\\s+($monthPattern)\\s+(\\d{4})").find(s)?.let { m ->
            val month = months.entries.firstOrNull { it.key.equals(m.groupValues[2], true) }?.value ?: return null
            return runCatching { LocalDate.of(m.groupValues[3].toInt(),month,m.groupValues[1].toInt()) }.getOrNull()
        }
        Regex("(?i)($monthPattern)\\s+(\\d{1,2})\\s+(\\d{4})").find(s)?.let { m ->
            val month = months.entries.firstOrNull { it.key.equals(m.groupValues[1], true) }?.value ?: return null
            return runCatching { LocalDate.of(m.groupValues[3].toInt(),month,m.groupValues[2].toInt()) }.getOrNull()
        }
        Regex("(?<!\\d)(\\d{4})(?!\\d)").find(s)?.let { m ->
            return runCatching { LocalDate.of(m.groupValues[1].toInt(),1,1) }.getOrNull()
        }
        return null
    }
    fun answer(question: String, today: LocalDate = LocalDate.now()): String? {
        val q = normalize(question).lowercase(Locale.ROOT)
        if (!(q.contains("كم يوم") || q.contains("كم مر") || q.contains("كم باقي") || q.contains("باقي على") || q.contains("منذ") || q.contains("ما اليوم") || q.contains("اي يوم") || q.contains("أي يوم") || q.contains("بعد "))) return null
        if (q.contains("تاريخ اليوم") || q.contains("كم تاريخ اليوم") || q.contains("ما تاريخ اليوم"))
            return "تاريخ اليوم: ${today.format(DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.ROOT))} (${today.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, Locale.forLanguageTag("ar"))})."
        val target = parseDate(question) ?: return null
        val days = ChronoUnit.DAYS.between(today, target)
        val dateText = target.format(DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.ROOT))
        return when {
            q.contains("كم يوم باقي") || q.contains("باقي على") || q.contains("بعد ") -> when {
                days > 0 -> "باقي $days يوماً حتى $dateText."
                days == 0L -> "هذا التاريخ هو اليوم ($dateText)."
                else -> "هذا التاريخ مضى منذ ${-days} يوماً ($dateText)."
            }
            q.contains("كم يوم") || q.contains("كم مر") || q.contains("منذ") -> when {
                days < 0 -> "مرّ ${-days} يوماً منذ $dateText حتى اليوم."
                days == 0L -> "التاريخ هو اليوم."
                else -> "هذا التاريخ لم يأتِ بعد؛ يتبقى $days يوماً حتى $dateText."
            }
            q.contains("اي يوم") || q.contains("أي يوم") || q.contains("ما اليوم") -> "وافق $dateText يوم ${target.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, Locale.forLanguageTag("ar"))}."
            else -> null
        }
    }
    fun age(birthDate: String, today: LocalDate = LocalDate.now()): String? {
        val birth = parseDate(birthDate) ?: return null
        if (birth.isAfter(today)) return null
        val p = Period.between(birth, today)
        return "${p.years} سنة و${p.months} شهر و${p.days} يوم"
    }
    fun zodiac(birthDate: String): String? {
        val date = parseDate(birthDate) ?: return null
        return when (date.monthValue * 100 + date.dayOfMonth) {
            in 321..419 -> "الحمل"; in 420..520 -> "الثور"; in 521..620 -> "الجوزاء"; in 621..722 -> "السرطان"
            in 723..822 -> "الأسد"; in 823..922 -> "العذراء"; in 923..1022 -> "الميزان"; in 1023..1121 -> "العقرب"
            in 1122..1221 -> "القوس"; in 1222..1231, in 101..119 -> "الجدي"; in 120..218 -> "الدلو"; else -> "الحوت"
        }
    }
}
