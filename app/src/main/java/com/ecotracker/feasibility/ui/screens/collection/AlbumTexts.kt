package com.wildlife.feasibility.ui.screens.collection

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
