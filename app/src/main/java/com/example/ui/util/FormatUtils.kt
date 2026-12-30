package com.example.ui.util

import com.example.data.preferences.AppLanguage
import java.util.Calendar
import java.util.concurrent.TimeUnit

private val PERSIAN_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

fun Int.toPersianDigits(): String = toString().toPersianDigits()

fun Int.toLocalizedDigits(language: AppLanguage): String =
    if (language == AppLanguage.FA) toString().toPersianDigits() else toString()

fun Long.toLocalizedDigits(language: AppLanguage): String =
    if (language == AppLanguage.FA) toString().toPersianDigits() else toString()

fun String.toPersianDigits(): String = buildString(length) {
    for (ch in this@toPersianDigits) {
        if (ch in '0'..'9') {
            append(PERSIAN_DIGITS[ch - '0'])
        } else {
            append(ch)
        }
    }
}

fun formatRelativeTime(
    timestampMillis: Long,
    language: AppLanguage,
    nowMillis: Long = System.currentTimeMillis(),
): String {
    val diff = (nowMillis - timestampMillis).coerceAtLeast(0L)
    val seconds = TimeUnit.MILLISECONDS.toSeconds(diff)
    val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)
    val hours = TimeUnit.MILLISECONDS.toHours(diff)
    val days = TimeUnit.MILLISECONDS.toDays(diff)

    return when (language) {
        AppLanguage.FA -> when {
            seconds < 10 -> "همین الان"
            seconds < 60 -> "${seconds.toPersianDigits()} ثانیه پیش"
            minutes < 60 -> "${minutes.toPersianDigits()} دقیقه پیش"
            hours < 24 -> "${hours.toPersianDigits()} ساعت پیش"
            days == 1L -> "دیروز"
            days < 30 -> "${days.toPersianDigits()} روز پیش"
            else -> {
                val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
                "${(cal.get(Calendar.DAY_OF_MONTH)).toPersianDigits()}/${(cal.get(Calendar.MONTH) + 1).toPersianDigits()}"
            }
        }

        AppLanguage.EN -> when {
            seconds < 10 -> "Just now"
            seconds < 60 -> "${seconds}s ago"
            minutes < 60 -> "${minutes}m ago"
            hours < 24 -> "${hours}h ago"
            days == 1L -> "Yesterday"
            days < 30 -> "${days}d ago"
            else -> {
                val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
                "${cal.get(Calendar.MONTH) + 1}/${cal.get(Calendar.DAY_OF_MONTH)}"
            }
        }

        AppLanguage.ZH -> when {
            seconds < 10 -> "刚刚"
            seconds < 60 -> "${seconds}秒前"
            minutes < 60 -> "${minutes}分钟前"
            hours < 24 -> "${hours}小时前"
            days == 1L -> "昨天"
            days < 30 -> "${days}天前"
            else -> {
                val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
                "${cal.get(Calendar.MONTH) + 1}/${cal.get(Calendar.DAY_OF_MONTH)}"
            }
        }
    }
}

private fun Long.toPersianDigits(): String = toString().toPersianDigits()

fun isToday(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): Boolean {
    val target = Calendar.getInstance().apply { timeInMillis = timestampMillis }
    val today = Calendar.getInstance().apply { timeInMillis = nowMillis }
    return target.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
        target.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)
}

fun formatClockTime(timestampMillis: Long, language: AppLanguage): String {
    val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
    val hour = cal.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')
    val minute = cal.get(Calendar.MINUTE).toString().padStart(2, '0')
    val second = cal.get(Calendar.SECOND).toString().padStart(2, '0')
    val raw = "$hour:$minute:$second"
    return if (language == AppLanguage.FA) raw.toPersianDigits() else raw
}

fun containsRtlFirstChar(text: String): Boolean {
    for (ch in text) {
        if (ch.isWhitespace()) continue
        return Character.getDirectionality(ch) in listOf(
            Character.DIRECTIONALITY_RIGHT_TO_LEFT,
            Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC,
            Character.DIRECTIONALITY_RIGHT_TO_LEFT_EMBEDDING,
            Character.DIRECTIONALITY_RIGHT_TO_LEFT_OVERRIDE,
        )
    }
    return false
}
