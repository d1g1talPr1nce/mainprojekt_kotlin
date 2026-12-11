package cz.utb.qrguard.network

import java.io.IOException
import java.net.ConnectException
import java.net.UnknownHostException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

// Testy rozbalování zkracovačů. Síť nahrazuje falešný RedirectFetcher,
// takže testy běží bez internetu a pokaždé stejně.
class ShortLinkExpanderTest {

    // Falešná síť: pro každou adresu vrátí připravenou odpověď a zapamatuje si, na co se kdo ptal.
    private class FakeFetcher(private val responses: Map<String, RedirectHop>) : RedirectFetcher {
        val requested = mutableListOf<String>()

        override fun fetch(url: String): RedirectHop {
            requested += url
            return responses[url] ?: RedirectHop(404, null)
        }
    }

    private fun expander(fetcher: RedirectFetcher) =
        RedirectingShortLinkExpander(fetcher = fetcher, ioDispatcher = Dispatchers.Unconfined)

    private fun redirect(location: String) = RedirectHop(301, location)

    @Test
    fun `zkracovac se rozbali na cilovou adresu`() {
        val fetcher = FakeFetcher(mapOf("https://bit.ly/abc" to redirect("https://example.com/stranka")))

        val result = runBlocking { expander(fetcher).expand("https://bit.ly/abc") }

        assertEquals(
            ExpansionResult.Expanded(
                finalUrl = "https://example.com/stranka",
                chain = listOf("https://bit.ly/abc", "https://example.com/stranka")
            ),
            result
        )
    }

    @Test
    fun `cilovy server se nikdy nekontaktuje`() {
        val fetcher = FakeFetcher(mapOf("https://bit.ly/abc" to redirect("https://podvod.example/login")))

        runBlocking { expander(fetcher).expand("https://bit.ly/abc") }

        assertEquals(listOf("https://bit.ly/abc"), fetcher.requested)
        assertFalse(fetcher.requested.any { it.contains("podvod.example") })
    }

    @Test
    fun `retez pres vice zkracovacu se rozbali az do konce`() {
        val fetcher = FakeFetcher(
            mapOf(
                "https://bit.ly/a" to redirect("https://tinyurl.com/b"),
                "https://tinyurl.com/b" to redirect("http://192.168.0.1/admin")
            )
        )

        val result = runBlocking { expander(fetcher).expand("https://bit.ly/a") }

        assertEquals(
            ExpansionResult.Expanded(
                finalUrl = "http://192.168.0.1/admin",
                chain = listOf("https://bit.ly/a", "https://tinyurl.com/b", "http://192.168.0.1/admin")
            ),
            result
        )
    }

    @Test
    fun `relativni presmerovani se doplni podle aktualni adresy`() {
        val fetcher = FakeFetcher(
            mapOf(
                "https://bit.ly/a" to redirect("/b"),
                "https://bit.ly/b" to RedirectHop(302, "https://example.com/")
            )
        )

        val result = runBlocking { expander(fetcher).expand("https://bit.ly/a") }

        assertEquals(
            listOf("https://bit.ly/a", "https://bit.ly/b", "https://example.com/"),
            (result as ExpansionResult.Expanded).chain
        )
    }

    @Test
    fun `smycka presmerovani skonci po maximalnim poctu kroku`() {
        val fetcher = FakeFetcher(mapOf("https://bit.ly/a" to redirect("https://bit.ly/a")))

        val result = runBlocking { expander(fetcher).expand("https://bit.ly/a") }

        assertEquals(true, result is ExpansionResult.TooManyRedirects)
        assertEquals(5, fetcher.requested.size)
    }

    @Test
    fun `zpetne lomitko pred zavinacem neposle pozadavek na cizi server`() {
        // UrlAnalyzer vidí bit.ly, java.net.URL by mohl vidět utocnik.example – parsery se neshodnou.
        val fetcher = FakeFetcher(emptyMap())

        val result = runBlocking { expander(fetcher).expand("https://bit.ly\\@utocnik.example/trap") }

        assertEquals(ExpansionResult.InvalidTarget("https://bit.ly\\@utocnik.example/trap"), result)
        assertEquals(emptyList<String>(), fetcher.requested)
    }

    @Test
    fun `prihlasovaci udaje u zkracovace se neodesilaji`() {
        val fetcher = FakeFetcher(emptyMap())

        val result = runBlocking { expander(fetcher).expand("https://uzivatel:heslo@bit.ly/abc") }

        assertEquals(true, result is ExpansionResult.InvalidTarget)
        assertEquals(emptyList<String>(), fetcher.requested)
    }

    @Test
    fun `http zkracovac se dotazuje pres https`() {
        val fetcher = FakeFetcher(mapOf("https://bit.ly/abc" to redirect("https://example.com/")))

        val result = runBlocking { expander(fetcher).expand("http://bit.ly/abc") }

        assertEquals(listOf("https://bit.ly/abc"), fetcher.requested)
        assertEquals(
            ExpansionResult.Expanded(
                finalUrl = "https://example.com/",
                chain = listOf("http://bit.ly/abc", "https://example.com/")
            ),
            result
        )
    }

    @Test
    fun `odkaz bez zkracovace se nerozbaluje a nic se neposila`() {
        val fetcher = FakeFetcher(emptyMap())

        val result = runBlocking { expander(fetcher).expand("https://www.utb.cz/") }

        assertEquals(ExpansionResult.NotShortLink, result)
        assertEquals(emptyList<String>(), fetcher.requested)
    }

    @Test
    fun `text ktery neni webovy odkaz se nerozbaluje`() {
        val result = runBlocking { expander(FakeFetcher(emptyMap())).expand("WIFI:S:Sit;T:WPA;P:heslo;;") }

        assertEquals(ExpansionResult.NotShortLink, result)
    }

    @Test
    fun `neexistujici zkraceny odkaz vrati stavovy kod`() {
        val result = runBlocking { expander(FakeFetcher(emptyMap())).expand("https://bit.ly/neexistuje") }

        assertEquals(ExpansionResult.NoRedirect(404), result)
    }

    @Test
    fun `presmerovani na javascript je neplatny cil`() {
        val fetcher = FakeFetcher(mapOf("https://bit.ly/x" to redirect("javascript:alert(1)")))

        val result = runBlocking { expander(fetcher).expand("https://bit.ly/x") }

        assertEquals(ExpansionResult.InvalidTarget("javascript:alert(1)"), result)
    }

    @Test
    fun `sitova chyba se vrati jako vysledek misto padu aplikace`() {
        val fetcher = RedirectFetcher { throw IOException("Bez připojení") }

        val result = runBlocking { expander(fetcher).expand("https://bit.ly/abc") }

        assertEquals(ExpansionResult.NetworkError("Bez připojení"), result)
    }

    @Test
    fun `neprelozitelna adresa znamena bez internetu`() {
        val fetcher = RedirectFetcher { throw UnknownHostException("bit.ly") }

        val result = runBlocking { expander(fetcher).expand("https://bit.ly/abc") }

        assertEquals(ExpansionResult.NoInternet, result)
    }

    @Test
    fun `odmitnute spojeni je sitova chyba a ne bez internetu`() {
        val fetcher = RedirectFetcher { throw ConnectException("Connection refused") }

        val result = runBlocking { expander(fetcher).expand("https://bit.ly/abc") }

        assertEquals(ExpansionResult.NetworkError("Connection refused"), result)
    }
}
