package io.github.henridus.chantier

// Loads every source in parallel. Any of them can be missing without breaking the others.

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    private val demande = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        Veille.canal(this)
        Veille.planifier(this)
        if (Build.VERSION.SDK_INT >= 33) demande.launch(Manifest.permission.POST_NOTIFICATIONS)
        setContent { ThemeApp { AppChantier() } }
    }
}

enum class Vue(val titre: String) { Accueil("Accueil"), Prospection("Prospection"), Decisions("Décisions"), Agents("Agents IA"), Pub("Publicité"), Reglages("Réglages"), Web("Page") }

data class Donnees(
    val modules: JSONObject? = null,
    val ia: JSONObject? = null,
    val pub: JSONObject? = null,
    val campagnes: JSONObject? = null,
    val version: JSONObject? = null,
    val bon: JSONObject? = null,
    val pubReleves: JSONObject? = null,
    val pubSuivi: JSONObject? = null,
    val lu: Long = 0L,
) {
    val urgences: Urgences get() = modules?.let { Urgences.depuis(it) } ?: Urgences(emptyList(), emptyMap())

    fun choixDe(s: JSONObject): JSONObject? {
        val dec = ia?.obj("decisions")?.obj(s.txt("id")) ?: return null
        if (dec.has("valide") && !dec.optBoolean("valide", true)) return null
        if (s.optBoolean("redemande") && dec.txt("le") < (ia?.obj("brief")?.txt("genere_le") ?: "")) return null
        return dec
    }

    val sujets: List<JSONObject> get() = ia?.obj("brief")?.liste("sujets") ?: emptyList()
    val aDecider: Int get() = sujets.count { it.optBoolean("attend_reponse") && choixDe(it) == null }
}

@Composable
fun AppChantier() {
    val ctx = LocalContext.current
    val api = remember { Api(ctx) }
    val portee = rememberCoroutineScope()
    var vue by remember { mutableStateOf(Vue.Accueil) }
    var page by remember { mutableStateOf<PageWeb?>(null) }
    var d by remember { mutableStateOf(Donnees()) }
    var charge by remember { mutableStateOf(false) }
    var erreur by remember { mutableStateOf<String?>(null) }

    fun recharger() {
        portee.launch {
            charge = true; erreur = null
            val m = async { runCatching { api.lire("/api/modules") } }
            val i = async { runCatching { api.lire("/api/ia") } }
            val p = async { runCatching { api.lire("/api/pub/qualifier") } }
            val c = async { runCatching { api.lire("/api/campagnes") } }
            val v = async { runCatching { api.lire("/android/version.json") } }
            val b = async { runCatching { api.lire("/api/mobile/bon") } }
            val pr = async { runCatching { api.lire("/api/pub") } }
            val ps = async { runCatching { api.lire("/api/pub/suivi") } }
            val rm = m.await()
            d = Donnees(rm.getOrNull(), i.await().getOrNull(), p.await().getOrNull(), c.await().getOrNull(), v.await().getOrNull(), b.await().getOrNull(),
                pr.await().getOrNull(), ps.await().getOrNull(), System.currentTimeMillis())
            erreur = rm.exceptionOrNull()?.message
            d.modules?.let { Veille.verifier(ctx, d.urgences) }
            charge = false
        }
    }
    LifecycleResumeEffect(Unit) { recharger(); onPauseOrDispose { } }

    val ouvrir: (String) -> Unit = { chemin ->
        val url = if (chemin.startsWith("http")) chemin else api.base + chemin
        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    val ouvrirTuile: (String, String) -> Unit = { titre, chemin ->
        val url = if (chemin.startsWith("http")) chemin else api.base + chemin
        if (memeServeur(url, api.base)) { page = PageWeb(titre, url); vue = Vue.Web } else ouvrir(url)
    }

    Coque(
        vue = vue, aller = { vue = it }, d = d, charge = charge, erreur = erreur, recharger = ::recharger,
    ) {
        when (vue) {
            Vue.Accueil -> EcranAccueil(d, aller = { vue = it }, ouvrir = ouvrir, ouvrirTuile = ouvrirTuile, charge = charge)
            Vue.Agents -> EcranWeb(PageWeb("Agents IA", api.base + "/agents/")) { vue = Vue.Accueil }
            Vue.Web -> page?.let { EcranWeb(it) { vue = Vue.Accueil } }
            Vue.Decisions -> EcranDecisions(d, api, apres = ::recharger)
            Vue.Pub -> EcranPub(d, api, apres = ::recharger)
            Vue.Prospection -> EcranProspection(d, api, ouvrir = ouvrir, apres = ::recharger)
            Vue.Reglages -> EcranReglages(api, d, recharger = ::recharger, ouvrir = ouvrir)
        }
    }
}
