package cz.utb.qrguard.network

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

// Odpověď serveru: stavový kód a tělo (u chyb tělo z errorStream).
data class HttpResponse(val statusCode: Int, val body: String)

// Odeslání JSON požadavku. Oddělené od checkeru, aby testy mohly podstrčit
// falešnou odpověď a nemusely volat skutečné Google API.
fun interface JsonPoster {
    @Throws(IOException::class)
    fun post(url: String, headers: Map<String, String>, jsonBody: String): HttpResponse
}

class HttpJsonPoster(private val timeoutMillis: Int = 5_000) : JsonPoster {

    override fun post(url: String, headers: Map<String, String>, jsonBody: String): HttpResponse {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = timeoutMillis
            connection.readTimeout = timeoutMillis
            connection.instanceFollowRedirects = false
            connection.useCaches = false
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            headers.forEach { (name, value) -> connection.setRequestProperty(name, value) }

            connection.outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }

            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            return HttpResponse(status, body)
        } finally {
            connection.disconnect()
        }
    }
}

// Klient Google Safe Browsing Lookup API v4 (threatMatches:find).
// Posílá jedinou adresu a vrací, zda je na seznamu známých hrozeb.
// NoThreatsFound NEZNAMENÁ „bezpečné“ – jen „na seznamu teď není“.
class GoogleSafeBrowsingChecker(
    private val apiKey: String,
    private val poster: JsonPoster = HttpJsonPoster(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : SafeBrowsingChecker {

    override suspend fun check(url: String): SafetyVerdict {
        // Bez klíče se vůbec nepřipojujeme – adresa nesmí odejít nikam zbytečně.
        if (apiKey.isBlank()) return SafetyVerdict.NotConfigured

        val response = try {
            withContext(ioDispatcher) {
                // Klíč jde v hlavičce, ne v adrese: URL se objevuje v logách a chybových
                // hláškách, hlavička ne. Google API hlavičku X-Goog-Api-Key podporuje.
                poster.post(ENDPOINT, mapOf("X-Goog-Api-Key" to apiKey), buildRequestBody(url))
            }
        } catch (exception: IOException) {
            return if (exception.isNoConnection()) {
                SafetyVerdict.NoInternet
            } else {
                SafetyVerdict.Error("Nepodařilo se spojit se službou Safe Browsing.")
            }
        }

        return when (response.statusCode) {
            200 -> parseResponse(response.body)
            400 -> SafetyVerdict.Error("Služba odmítla požadavek – zkontrolujte API klíč (HTTP 400).")
            401, 403 -> SafetyVerdict.Error("API klíč nemá přístup k Safe Browsing API (HTTP ${response.statusCode}).")
            429 -> SafetyVerdict.Error("Překročen limit dotazů, zkuste to později (HTTP 429).")
            in 500..599 -> SafetyVerdict.Error("Služba Safe Browsing je dočasně nedostupná (HTTP ${response.statusCode}).")
            else -> SafetyVerdict.Error("Neočekávaná odpověď služby (HTTP ${response.statusCode}).")
        }
    }

    internal fun buildRequestBody(url: String): String {
        val threatInfo = JSONObject()
            .put("threatTypes", JSONArray(THREAT_TYPES))
            .put("platformTypes", JSONArray(listOf("ANY_PLATFORM")))
            .put("threatEntryTypes", JSONArray(listOf("URL")))
            .put("threatEntries", JSONArray().put(JSONObject().put("url", url)))

        return JSONObject()
            .put("client", JSONObject().put("clientId", CLIENT_ID).put("clientVersion", CLIENT_VERSION))
            .put("threatInfo", threatInfo)
            .toString()
    }

    // Prázdná odpověď {} = žádná shoda. Cokoli, čemu nerozumíme, je chyba –
    // nikdy z nečitelné odpovědi neuděláme „hrozby nenalezeny“.
    internal fun parseResponse(body: String): SafetyVerdict {
        val root = try {
            JSONObject(body)
        } catch (_: JSONException) {
            return SafetyVerdict.Error("Nečitelná odpověď služby Safe Browsing.")
        }

        val matches = root.optJSONArray("matches")
        if (matches == null || matches.length() == 0) return SafetyVerdict.NoThreatsFound

        // Shoda existuje – i kdyby chyběl typ hrozby, pořád je to hrozba.
        val threatTypes = (0 until matches.length())
            .map { index -> matches.optJSONObject(index)?.optString("threatType").orEmpty() }
            .map { it.ifBlank { "THREAT_TYPE_UNSPECIFIED" } }
            .distinct()

        return SafetyVerdict.ThreatsFound(threatTypes)
    }

    companion object {
        const val ENDPOINT = "https://safebrowsing.googleapis.com/v4/threatMatches:find"
        private const val CLIENT_ID = "cz.utb.qrguard"
        private const val CLIENT_VERSION = "1.0"

        val THREAT_TYPES = listOf(
            "MALWARE",
            "SOCIAL_ENGINEERING",
            "UNWANTED_SOFTWARE",
            "POTENTIALLY_HARMFUL_APPLICATION"
        )
    }
}
