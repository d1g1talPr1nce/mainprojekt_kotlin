package cz.utb.qrguard.network

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

// Odpověď na jeden požadavek: stavový kód a případná hlavička Location.
data class RedirectHop(val statusCode: Int, val location: String?)

// Jeden krok přesměrování. Rozhraní umožňuje v testech nahradit síť falešnou odpovědí.
fun interface RedirectFetcher {
    @Throws(IOException::class)
    fun fetch(url: String): RedirectHop
}

// Skutečný síťový požadavek přes HttpURLConnection (součást Androidu, bez další knihovny).
class HttpRedirectFetcher(private val timeoutMillis: Int = 5_000) : RedirectFetcher {

    override fun fetch(url: String): RedirectHop {
        val hop = request(url, "HEAD")
        // Některé zkracovače HEAD nepodporují (405) – pak zkusíme GET, tělo odpovědi ale nečteme.
        return if (hop.statusCode == HttpURLConnection.HTTP_BAD_METHOD) request(url, "GET") else hop
    }

    private fun request(url: String, method: String): RedirectHop {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            // Přesměrování NESMÍME následovat automaticky – jinak by se otevřel i cílový server.
            connection.instanceFollowRedirects = false
            connection.connectTimeout = timeoutMillis
            connection.readTimeout = timeoutMillis
            connection.useCaches = false
            // Cookies se neposílají: aplikace nenastavuje CookieHandler, takže zkracovač
            // nedostane nic, podle čeho by uživatele poznal.
            return RedirectHop(connection.responseCode, connection.getHeaderField("Location"))
        } finally {
            connection.disconnect()
        }
    }
}