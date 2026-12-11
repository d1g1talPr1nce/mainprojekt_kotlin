package cz.utb.qrguard.network

import cz.utb.qrguard.model.UrlAnalyzer
import java.io.IOException
import java.net.MalformedURLException
import java.net.URI
import java.net.URL
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Zjistí, kam vede zkrácený odkaz (bit.ly, tinyurl.com…), bez otevření cílové stránky.
interface ShortLinkExpander {
    suspend fun expand(url: String): ExpansionResult
}

// Sleduje přesměrování krok po kroku, ale ptá se POUZE zkracovačů ze seznamu.
// Jakmile přesměrování vede na jinou doménu, zastaví se – cílový server
// (který může patřit útočníkovi) nikdy nekontaktuje.
class RedirectingShortLinkExpander(
    private val fetcher: RedirectFetcher = HttpRedirectFetcher(),
    private val maxRedirects: Int = 5,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ShortLinkExpander {

    // Síťový požadavek blokuje vlákno, proto běží mimo hlavní (UI) vlákno.
    override suspend fun expand(url: String): ExpansionResult =
        withContext(ioDispatcher) { expandBlocking(url.trim()) }

    private fun expandBlocking(url: String): ExpansionResult {
        val chain = mutableListOf(url)
        var current = url

        while (true) {
            val domain = UrlAnalyzer.domainOf(current)
                ?: return if (chain.size == 1) {
                    ExpansionResult.NotShortLink
                } else {
                    ExpansionResult.InvalidTarget(current)
                }

            // Došli jsme mimo zkracovače – tohle je skutečný cíl, dál se neptáme.
            if (!UrlAnalyzer.isUrlShortener(domain)) {
                return if (chain.size == 1) {
                    ExpansionResult.NotShortLink
                } else {
                    ExpansionResult.Expanded(finalUrl = current, chain = chain.toList())
                }
            }

            // chain.size - 1 = počet dosavadních přesměrování.
            if (chain.size - 1 >= maxRedirects) {
                return ExpansionResult.TooManyRedirects(chain.toList())
            }

            // Adresu pro síť sestavíme sami a jen tehdy, když se na zkracovači shodne
            // i java.net.URL, který pak použije HttpURLConnection.
            val requestUrl = shortenerRequestUrl(current, domain)
                ?: return ExpansionResult.InvalidTarget(current)

            val hop = try {
                fetcher.fetch(requestUrl)
            } catch (exception: IOException) {
                if (exception.isNoConnection()) return ExpansionResult.NoInternet
                return ExpansionResult.NetworkError(
                    exception.message ?: exception.javaClass.simpleName
                )
            }

            val location = hop.location
            if (hop.statusCode !in 300..399 || location.isNullOrBlank()) {
                return ExpansionResult.NoRedirect(hop.statusCode)
            }

            current = resolve(current, location)
                ?: return ExpansionResult.InvalidTarget(location)
            chain += current
        }
    }

    // UrlAnalyzer čte adresu jako prohlížeč (WHATWG), HttpURLConnection ale přes java.net.URL,
    // který s \ a @ zachází jinak – podle verze buď vyhodí výjimku, nebo určí jiného hostitele:
    //   https://bit.ly\@utocnik.example/trap  ->  UrlAnalyzer: bit.ly, java.net.URL: utocnik.example
    // Požadavek proto pošleme jen tehdy, když se oba parsery shodnou, a jen přes https
    // (Android od verze 9 nešifrované http:// ve výchozím stavu blokuje).
    private fun shortenerRequestUrl(url: String, domain: String): String? {
        val parsed = try {
            URL(url)
        } catch (_: MalformedURLException) {
            return null
        }
        if (parsed.userInfo != null) return null
        if (parsed.host.lowercase() != domain) return null
        if (parsed.port != -1 && parsed.port != parsed.defaultPort) return null
        return "https://$domain${parsed.file}"
    }

    // Hlavička Location může být i relativní ("/abc") – doplníme ji podle aktuální adresy.
    private fun resolve(base: String, location: String): String? =
        try {
            URI(base).resolve(location.trim()).toString()
        } catch (_: Exception) {
            null
        }
}