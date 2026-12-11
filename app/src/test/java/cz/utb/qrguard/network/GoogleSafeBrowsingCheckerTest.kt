package cz.utb.qrguard.network

import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Testy klienta Safe Browsing. Místo Google API odpovídá falešný JsonPoster,
// takže testy běží bez internetu a bez skutečného API klíče.
class GoogleSafeBrowsingCheckerTest {

    // Falešná síť: vrátí připravenou odpověď a zapamatuje si, co checker poslal.
    private class FakePoster(private val response: HttpResponse) : JsonPoster {
        var calls = 0
        var lastUrl: String? = null
        var lastHeaders: Map<String, String> = emptyMap()
        var lastBody: String? = null

        override fun post(url: String, headers: Map<String, String>, jsonBody: String): HttpResponse {
            calls++
            lastUrl = url
            lastHeaders = headers
            lastBody = jsonBody
            return response
        }
    }

    private fun checker(poster: JsonPoster, apiKey: String = "testovaci-klic") =
        GoogleSafeBrowsingChecker(apiKey = apiKey, poster = poster, ioDispatcher = Dispatchers.Unconfined)

    private fun check(poster: JsonPoster, url: String = "https://example.com/", apiKey: String = "testovaci-klic") =
        runBlocking { checker(poster, apiKey).check(url) }

    @Test
    fun `bez api klice se adresa nikam neposle`() {
        val poster = FakePoster(HttpResponse(200, "{}"))

        val verdict = check(poster, apiKey = "  ")

        assertEquals(SafetyVerdict.NotConfigured, verdict)
        assertEquals(0, poster.calls)
    }

    @Test
    fun `prazdna odpoved znamena zadnou znamou hrozbu`() {
        val verdict = check(FakePoster(HttpResponse(200, "{}")))

        assertEquals(SafetyVerdict.NoThreatsFound, verdict)
    }

    @Test
    fun `nalezene hrozby se vrati bez duplicit`() {
        val body = """
            {"matches": [
              {"threatType": "MALWARE", "platformType": "ANY_PLATFORM", "threat": {"url": "https://zle.example/"}},
              {"threatType": "SOCIAL_ENGINEERING", "platformType": "ANY_PLATFORM", "threat": {"url": "https://zle.example/"}},
              {"threatType": "MALWARE", "platformType": "WINDOWS", "threat": {"url": "https://zle.example/"}}
            ]}
        """.trimIndent()

        val verdict = check(FakePoster(HttpResponse(200, body)))

        assertEquals(SafetyVerdict.ThreatsFound(listOf("MALWARE", "SOCIAL_ENGINEERING")), verdict)
    }

    @Test
    fun `shoda bez typu hrozby je porad hrozba`() {
        val verdict = check(FakePoster(HttpResponse(200, """{"matches": [{}]}""")))

        assertEquals(SafetyVerdict.ThreatsFound(listOf("THREAT_TYPE_UNSPECIFIED")), verdict)
    }

    @Test
    fun `necitelna odpoved neni hrozby nenalezeny`() {
        val verdict = check(FakePoster(HttpResponse(200, "<html>proxy</html>")))

        assertTrue(verdict is SafetyVerdict.Error)
    }

    @Test
    fun `pozadavek obsahuje adresu a typy hrozeb`() {
        val poster = FakePoster(HttpResponse(200, "{}"))

        check(poster, url = "https://example.com/a?b=\"c\"")

        val threatInfo = JSONObject(poster.lastBody!!).getJSONObject("threatInfo")
        assertEquals(
            "https://example.com/a?b=\"c\"",
            threatInfo.getJSONArray("threatEntries").getJSONObject(0).getString("url")
        )
        val threatTypes = threatInfo.getJSONArray("threatTypes")
        assertEquals(
            GoogleSafeBrowsingChecker.THREAT_TYPES,
            (0 until threatTypes.length()).map { threatTypes.getString(it) }
        )
    }

    @Test
    fun `klic jde v hlavicce a ne v adrese`() {
        val poster = FakePoster(HttpResponse(200, "{}"))

        check(poster, apiKey = "tajny-klic")

        assertEquals(GoogleSafeBrowsingChecker.ENDPOINT, poster.lastUrl)
        assertFalse(poster.lastUrl!!.contains("tajny-klic"))
        assertEquals("tajny-klic", poster.lastHeaders["X-Goog-Api-Key"])
    }

    @Test
    fun `neplatny klic vrati chybu`() {
        val body = """{"error": {"code": 400, "message": "API key not valid.", "status": "INVALID_ARGUMENT"}}"""

        val verdict = check(FakePoster(HttpResponse(400, body)))

        assertTrue(verdict is SafetyVerdict.Error)
    }

    @Test
    fun `prekroceny limit vrati chybu`() {
        val verdict = check(FakePoster(HttpResponse(429, "")))

        assertTrue(verdict is SafetyVerdict.Error)
    }

    @Test
    fun `nedostupny server neni povazovan za bez hrozeb`() {
        val verdict = check(FakePoster(HttpResponse(503, "")))

        assertTrue(verdict is SafetyVerdict.Error)
    }

    @Test
    fun `bez pripojeni vrati NoInternet`() {
        val poster = JsonPoster { _, _, _ -> throw UnknownHostException("safebrowsing.googleapis.com") }

        assertEquals(SafetyVerdict.NoInternet, check(poster))
    }

    @Test
    fun `odmitnute spojeni neni bez internetu`() {
        val poster = JsonPoster { _, _, _ -> throw ConnectException("Connection refused") }

        assertTrue(check(poster) is SafetyVerdict.Error)
    }

    @Test
    fun `vyprseni casu vrati chybu a ne NoInternet`() {
        val poster = JsonPoster { _, _, _ -> throw SocketTimeoutException("timeout") }

        assertTrue(check(poster) is SafetyVerdict.Error)
    }

    @Test
    fun `obecna IOException nezpusobi pad`() {
        val poster = JsonPoster { _, _, _ -> throw IOException("connection reset") }

        assertTrue(check(poster) is SafetyVerdict.Error)
    }
}
