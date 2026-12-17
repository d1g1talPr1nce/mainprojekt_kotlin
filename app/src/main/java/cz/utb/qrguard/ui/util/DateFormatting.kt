package cz.utb.qrguard.ui.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Jednotný formát data a času kontroly v celé aplikaci (Výsledek i Historie).
fun formatScanTimestamp(timestamp: Long): String =
    SimpleDateFormat("d. M. yyyy HH:mm", Locale.forLanguageTag("cs-CZ"))
        .format(Date(timestamp))
