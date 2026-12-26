package com.wildlife.feasibility.ui.screens.collection

import android.icu.text.DateIntervalFormat
import android.icu.util.DateInterval
import android.icu.util.TimeZone
import android.icu.util.ULocale
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.wildlife.feasibility.CatalogueText
import com.wildlife.feasibility.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** The language of the app's texts, which is Catalan on a phone in a language it does not have. */
@Composable
internal fun appLocale(): Locale = Locale.forLanguageTag(stringResource(R.string.language))

@Composable
internal fun CatalogueText.text(): String = if (appLocale().language == "en") english else catalan

internal fun LocalDate.shortText(locale: Locale): String =
    format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))

internal fun LocalDate.longText(locale: Locale): String =
    format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale))

/** With the day of the week. */
internal fun LocalDate.fullText(locale: Locale): String =
    format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale))

/** Only the parts of [skeleton], such as `MMMMy`, in the order of the language. */
internal fun LocalDate.partText(skeleton: String, locale: Locale): String =
    format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale))

/** One day, or from one day to another without repeating the month or the year. */
internal fun daysText(from: LocalDate, to: LocalDate, locale: Locale): String {
    if (from == to) return from.longText(locale)
    return intervalText(from, to, "dMMMMy", locale)
}

/** The same under the heading of its year. It still says the years when there are two. */
internal fun daysOfYearText(from: LocalDate, to: LocalDate, locale: Locale): String =
    if (from == to) from.partText("dMMMM", locale) else intervalText(from, to, "dMMMM", locale)

/** The month, or the first and the last when there are two. */
internal fun monthsText(from: LocalDate, to: LocalDate, locale: Locale): String =
    intervalText(from, to, "MMMMy", locale)

private fun intervalText(from: LocalDate, to: LocalDate, skeleton: String, locale: Locale): String {
    val format = DateIntervalFormat.getInstance(skeleton, ULocale.forLocale(locale))
    format.timeZone = TimeZone.GMT_ZONE
    return format.format(DateInterval(from.toEpochDay() * DAY_MS, to.toEpochDay() * DAY_MS))
}

private const val DAY_MS = 24L * 60 * 60 * 1_000
