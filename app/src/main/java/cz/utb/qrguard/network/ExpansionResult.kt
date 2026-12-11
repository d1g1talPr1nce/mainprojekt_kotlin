package cz.utb.qrguard.network

// Výsledek rozbalení zkráceného odkazu.
sealed interface ExpansionResult {

    // Zkracovač přesměroval mimo seznam zkracovačů. finalUrl je skutečný cíl –
    // ten už nenavštěvujeme, jen ho zobrazíme a zkontrolujeme pravidly.
    // chain obsahuje všechny adresy od naskenované až po cíl.
    data class Expanded(val finalUrl: String, val chain: List<String>) : ExpansionResult

    // Odkaz nevede přes známý zkracovač, není co rozbalovat.
    data object NotShortLink : ExpansionResult

    // Zkracovač nepřesměroval (např. 404 – zkrácený odkaz neexistuje).
    data class NoRedirect(val statusCode: Int) : ExpansionResult

    // Příliš mnoho přesměrování mezi zkracovači (pravděpodobně smyčka).
    data class TooManyRedirects(val chain: List<String>) : ExpansionResult

    // Přesměrování vede na něco, co není webový odkaz (např. javascript: nebo intent:).
    data class InvalidTarget(val location: String) : ExpansionResult

    // Zařízení není připojené k internetu (nelze přeložit adresu, síť nedostupná).
    data object NoInternet : ExpansionResult

    // Jiná síťová chyba – vypršel časový limit, server neodpověděl.
    data class NetworkError(val message: String) : ExpansionResult
}