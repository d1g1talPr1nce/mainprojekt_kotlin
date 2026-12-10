package cz.utb.qrguard.network

// Výsledek ověření odkazu přes externí bezpečnostní API (Google Safe Browsing).
// Aplikace nikdy netvrdí, že je odkaz bezpečný – NoThreatsFound znamená pouze to,
// že adresa momentálně není na seznamu známých hrozeb.
sealed interface SafetyVerdict {
    data object NoThreatsFound : SafetyVerdict
    data class ThreatsFound(val threatTypes: List<String>) : SafetyVerdict
    data object NotConfigured : SafetyVerdict
    data object NoInternet : SafetyVerdict
    data class Error(val message: String) : SafetyVerdict
}
