package cz.utb.qrguard.network

// Rozhraní pro ověření odkazu přes Google Safe Browsing API (podle README).
// Skutečného klienta doplní kolega; do té doby používáme UnconfiguredSafeBrowsingChecker.
interface SafeBrowsingChecker {
    suspend fun check(url: String): SafetyVerdict
}

class UnconfiguredSafeBrowsingChecker : SafeBrowsingChecker {
    override suspend fun check(url: String): SafetyVerdict = SafetyVerdict.NotConfigured
}
