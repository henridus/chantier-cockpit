package io.github.henridus.chantier

// The only door to the outside: a small JSON API. Reads are plain GETs. Every write carries an X-App-Action header the server checks.

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class Api(context: Context) {
    private val prefs = context.getSharedPreferences("app", Context.MODE_PRIVATE)

    var base: String
        get() = prefs.getString("serveur", DEFAUT) ?: DEFAUT
        set(v) { prefs.edit().putString("serveur", v.trim().trimEnd('/')).apply() }

    suspend fun lire(chemin: String): JSONObject = withContext(Dispatchers.IO) { appel("GET", chemin, null, null) }

    suspend fun ecrire(chemin: String, action: String, corps: JSONObject): JSONObject =
        withContext(Dispatchers.IO) { appel("POST", chemin, action, corps) }

    private fun appel(methode: String, chemin: String, action: String?, corps: JSONObject?): JSONObject {
        val c = URL(base + chemin).openConnection() as HttpURLConnection
        try {
            c.requestMethod = methode
            c.connectTimeout = 12_000
            c.readTimeout = 25_000
            c.setRequestProperty("Accept", "application/json")
            c.setRequestProperty("User-Agent", "Chantier-Android/" + BuildConfig.VERSION_NAME)
            if (corps != null) {
                val octets = corps.toString().toByteArray(Charsets.UTF_8)
                c.doOutput = true
                c.setFixedLengthStreamingMode(octets.size)
                c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                if (action != null) c.setRequestProperty("X-App-Action", action)
                c.outputStream.use { it.write(octets) }
            }
            val code = c.responseCode
            val texte = (if (code in 200..299) c.inputStream else (c.errorStream ?: c.inputStream))
                .bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = try { JSONObject(texte) } catch (e: Exception) { JSONObject().put("erreur", "réponse illisible ($code)") }
            if (code !in 200..299) throw ErreurApi(json.optString("erreur").ifBlank { "le serveur a répondu $code" })
            return json
        } catch (e: ErreurApi) {
            throw e
        } catch (e: Exception) {
            throw ErreurApi("Serveur injoignable. Est-il allumé ? (" + (e.message ?: e.javaClass.simpleName) + ")")
        } finally {
            c.disconnect()
        }
    }

    companion object {
        const val DEFAUT = "http://10.0.2.2:8765"
    }
}

class ErreurApi(message: String) : Exception(message)

fun JSONObject.obj(n: String): JSONObject? = optJSONObject(n)
fun JSONObject.liste(n: String): List<JSONObject> = optJSONArray(n)?.let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) } } ?: emptyList()
fun JSONObject.textes(n: String): List<String> = optJSONArray(n)?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList()
fun JSONObject.txt(n: String): String = if (isNull(n)) "" else optString(n, "")
fun JSONArray.objets(): List<JSONObject> = (0 until length()).mapNotNull { optJSONObject(it) }

fun quand(iso: String): String {
    val m = Regex("""(\d{4})-(\d\d)-(\d\d)(?:T(\d\d):(\d\d))?""").find(iso) ?: return iso
    val (a, mo, j, h, mi) = m.destructured
    return if (h.isNotEmpty()) "$j.$mo à $h h $mi" else "$j.$mo.$a"
}
