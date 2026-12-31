package io.github.henridus.chantier

// What each ad channel costs and brings in, and whether each lead turned into a real job. Read-only on the ad accounts.

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.json.JSONObject

private data class ChoixPub(val cle: String, val bouton: String, val etat: String, val explication: String)

private val CHOIX_PUB = listOf(
    ChoixPub("chantier", "Oui, vrai chantier", "Vrai chantier", "Tu as parlé à la personne et il y a un vrai travail à faire. La pub compte ce chantier."),
    ChoixPub("pas_chantier", "Non, pas un chantier", "Pas un chantier", "Erreur, curieux, hors zone ou pas notre métier. La pub n'a rien rapporté ici."),
    ChoixPub("a_voir", "Je ne sais pas encore", "À voir plus tard", "Tu n'as pas encore pu rappeler. La demande sort du rouge ; tu pourras changer ton choix ici."),

    ChoixPub("rien_a_faire", "Rien à faire", "Rien à faire", "Tu ne sais pas qui c'est, ou c'est déjà réglé. La demande sort de la liste, sans compter comme chantier."),
)

@Composable
private fun couleurCanal(c: String): Color = when (c) { "google" -> Charte.p.bleu; "meta" -> Color(0xFF5B4BD6); "chatgpt" -> Charte.p.vert; else -> Charte.p.gravier }

private fun nomCourt(x: JSONObject) = when (x.txt("canal")) { "google" -> "Google"; "meta" -> "Facebook"; "chatgpt" -> "ChatGPT"; else -> x.txt("canal_nom") } +
    " · demande " + x.optInt("rang", 1) + (if (x.optInt("sur", 1) > 1) "/" + x.optInt("sur") else "")

private data class Canal(val id: String, val nom: String, val periode: String, val depense: Double?, val demandes: Double?, val clics: Int?,
                         val etat: String, val ton: String, val lignes: List<LignePub>, val note: String?)
private data class LignePub(val nom: String, val statut: String, val budget: Double?, val depense: Double?, val clics: Int?, val demandes: Double?)

private fun chf(x: Double?): String = if (x == null) "—" else "%,.0f CHF".format(java.util.Locale.FRENCH, x).replace('\u202f', ' ').replace('\u00a0', ' ')
private fun chf2(x: Double?): String = if (x == null) "—" else "%,.2f CHF".format(java.util.Locale.FRENCH, x).replace('\u202f', ' ').replace('\u00a0', ' ')
private fun nbr(x: Double?): String = if (x == null) "—" else if (x % 1.0 == 0.0) x.toInt().toString() else "%.1f".format(java.util.Locale.FRENCH, x)
private fun JSONObject.dbl(n: String): Double? = if (has(n) && !isNull(n)) optDouble(n).takeIf { !it.isNaN() } else null
private fun JSONObject.ent(n: String): Int? = if (has(n) && !isNull(n)) optInt(n) else null
private val STATUT = mapOf("ENABLED" to "Active", "ACTIVE" to "Active", "active" to "Active", "PAUSED" to "En pause", "paused" to "En pause", "REMOVED" to "Retirée")

private fun canaux(r: JSONObject?): List<Canal> {
    if (r == null) return emptyList()
    val out = mutableListOf<Canal>()
    r.obj("google")?.let { g ->
        val p = g.obj("periodes")?.obj("30_derniers_jours")
        val camps = g.liste("campagnes").sortedByDescending { it.dbl("depense_30j_chf") ?: 0.0 }
        val actives = camps.count { it.txt("statut") == "ENABLED" }
        out += Canal("google", "Google Ads", "30 derniers jours", p?.dbl("depense_chf"), p?.dbl("demandes"), p?.ent("clics"),
            "$actives campagne${if (actives > 1) "s" else ""} active${if (actives > 1) "s" else ""}", "ok",
            camps.map { LignePub(it.txt("nom"), STATUT[it.txt("statut")] ?: it.txt("statut"), it.dbl("budget_jour_chf"), it.dbl("depense_30j_chf"), it.ent("clics_30j"), it.dbl("demandes_30j")) },
            "Une « demande » Google = un appel ou un formulaire compté par Google. Il ne donne ni le nom ni le numéro.")
    }
    r.obj("meta")?.let { m ->
        val p = m.obj("periodes")?.obj("30_derniers_jours")
        val v = m.txt("verdict")
        out += Canal("meta", "Facebook et Instagram", "30 derniers jours", p?.dbl("depense_chf") ?: m.dbl("depense_chf"), p?.dbl("demandes") ?: m.dbl("demandes"), p?.ent("clics") ?: m.ent("clics"),
            (STATUT[m.txt("statut")] ?: m.txt("statut")) + (if (v == "POURSUITE") " · on continue" else ""), "ok",
            m.liste("annonces").map { a -> val t = a.obj("30j"); LignePub("Annonce « " + a.txt("nom") + " »", STATUT[a.txt("statut")] ?: a.txt("statut"), null, t?.dbl("depense_chf"), t?.ent("clics"), t?.dbl("demandes")) },
            m.dbl("plafond_chf")?.let { "Test de ${m.optInt("fenetre_jours")} jours, plafond ${chf(it)} ; ${chf(m.dbl("depense_chf"))} dépensés depuis le début." })
    }
    r.obj("chatgpt")?.let { c ->
        val fini = c.txt("verdict") == "FIN_BUDGET" || (c.dbl("budget_restant_chf") ?: 1.0) <= 0.0
        out += Canal("chatgpt", "ChatGPT", "depuis le début du test", c.dbl("depense_chf"), c.dbl("demandes"), c.ent("clics"),
            if (fini) "Test terminé : budget épuisé" else "Test en cours", if (fini) "warn" else "ok", emptyList(),
            "Campagne " + c.txt("campagne") + ".")
    }
    return out
}

private val NIVEAU = mapOf("alerte" to 0, "decision" to 1, "action" to 2, "info" to 3)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EcranPub(d: Donnees, api: Api, apres: () -> Unit) {
    val p = Charte.p
    val pub = d.pub
    val demandes = pub?.liste("demandes") ?: emptyList()
    val n = pub?.optInt("a_qualifier", 0) ?: 0
    val lesCanaux = canaux(d.pubReleves)
    val conseils = (d.pubSuivi?.liste("conseils") ?: emptyList()).filter { it.txt("etat") == "ouvert" }
        .sortedWith(compareBy({ NIVEAU[it.txt("niveau")] ?: 9 }, { -(it.txt("le").replace("-", "").toIntOrNull() ?: 0) }))
    var ouverte by remember { mutableStateOf<JSONObject?>(null) }
    var canal by remember { mutableStateOf<Canal?>(null) }
    var conseil by remember { mutableStateOf<JSONObject?>(null) }
    Page {
        item { TitrePage("Publicité", "Ce que coûtent tes pubs et ce qu'elles rapportent, canal par canal.") }
        if (d.pubSuivi?.obj("arret")?.optBoolean("pose") == true) item { Note("Arrêt d'urgence posé par la garde : plus aucune modification des campagnes. Toi seul peux le lever.", "bad") }

        if (lesCanaux.isEmpty()) item { Note("Les relevés de la pub ne sont pas lisibles pour l'instant. Touche ↻ en haut.", "warn") }
        else {
            val total = lesCanaux.mapNotNull { it.depense }.sum(); val dem = lesCanaux.mapNotNull { it.demandes }.sum()
            item {
                CarteVerre {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Chiffre("Dépensé", chf(total)); Chiffre("Demandes", nbr(dem)); Chiffre("Par demande", if (dem > 0) chf(total / dem) else "—")
                    }
                }
            }
            lesCanaux.forEach { c -> item(key = "canal-" + c.id) { CarteCanal(c) { canal = c } } }
        }

        if (conseils.isNotEmpty()) {
            item { EnteteSection("Ce que propose le chef de la pub", "${conseils.size} ouvertes") }
            conseils.take(6).forEach { x -> item(key = "conseil-" + x.txt("id") + x.txt("canal")) { CarteConseil(x) { conseil = x } } }
        }

        val alertes = pub?.textes("alertes")?.filter { it.isNotBlank() } ?: emptyList()
        item { EnteteSection("Les demandes reçues", listOfNotNull(if (n > 0) "$n à qualifier" else null, if (alertes.isNotEmpty()) "Facebook bloqué par Meta" else null).joinToString(" · ").ifBlank { null }) }
        alertes.forEachIndexed { i, a -> item(key = "alerte-$i") { Note(a, "warn") } }
        item {
            Text("Une demande, c'est un appel ou un formulaire venu d'une pub. Dis si c'était un vrai chantier : c'est ce qui montre quel canal ramène de vrais clients, pas juste des clics.",
                style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 4.dp))
        }
        if (pub != null && demandes.isEmpty()) item { Note("Aucune demande pour l'instant.") }
        demandes.sortedBy { if (it.isNull("qualification")) 0 else 1 }.forEach { x ->
            item(key = x.txt("id")) { CarteDemande(x) { ouverte = x } }
        }
        item {
            Text("Lecture seule : rien ne change dans les comptes Google, Facebook ou ChatGPT depuis l'app.",
                style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 4.dp))
        }
    }
    val fermer: () -> Unit = { ouverte = null; canal = null; conseil = null }
    if (ouverte != null || canal != null || conseil != null) {
        val etat = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = fermer, sheetState = etat, containerColor = p.fond3) {
            when {
                ouverte != null -> DetailDemande(ouverte!!, api, pub?.textes("alertes")?.filter { it.isNotBlank() } ?: emptyList()) { fermer(); apres() }
                canal != null -> DetailCanal(canal!!)
                conseil != null -> DetailConseil(conseil!!)
            }
        }
    }
}

@Composable
private fun Chiffre(libelle: String, valeur: String) {
    Column {
        Text(valeur, style = MaterialTheme.typography.titleLarge)
        Text(libelle, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun CarteCanal(c: Canal, ouvrir: () -> Unit) {
    val p = Charte.p
    val parDemande = if ((c.demandes ?: 0.0) > 0 && c.depense != null) chf(c.depense / c.demandes!!) else "aucune demande"
    CarteVerre(onClick = ouvrir, accent = if (c.ton == "warn") p.orange.copy(alpha = 0.45f) else null) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Rond(when (c.id) { "google" -> "G"; "meta" -> "f"; else -> "AI" }, couleurCanal(c.id), 44.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(c.nom, style = MaterialTheme.typography.titleMedium)
                    Text(c.etat, style = MaterialTheme.typography.bodySmall, color = if (c.ton == "warn") p.orange else p.gravier)
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Voir le détail", tint = p.bleu)
            }
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Chiffre("dépensés", chf(c.depense)); Chiffre("demandes", nbr(c.demandes)); Chiffre("par demande", parDemande)
            }
            Text(c.periode.replaceFirstChar { it.uppercase() } + (c.clics?.let { " · $it clics" } ?: ""), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun DetailCanal(c: Canal) {
    val p = Charte.p
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp).navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(c.nom, style = MaterialTheme.typography.headlineMedium)
        Text(c.etat + " · " + c.periode, style = MaterialTheme.typography.bodySmall)
        c.note?.let { Note(it) }
        if (c.lignes.isNotEmpty()) {
            Libelle(if (c.id == "meta") "Les annonces, 30 jours" else "Les campagnes, 30 jours")
            c.lignes.forEach { l ->
                CarteVerre(interieur = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(l.nom, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            if (l.statut == "Active") Puce("Active", p.vert, p.vertPale) else Puce(l.statut, p.gravier, p.trait.copy(alpha = 0.5f))
                        }
                        Text(listOfNotNull(chf(l.depense) + " dépensés", l.clics?.let { "$it clics" }, l.demandes?.let { nbr(it) + " demande" + if (it > 1) "s" else "" },
                            l.budget?.let { chf2(it) + " par jour" }).joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        Text("Lecture seule : aucune campagne ni aucun budget n'est changé d'ici.", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun puceNiveau(niveau: String) {
    val p = Charte.p
    when (niveau) {
        "alerte" -> Puce("Alerte", p.rouge, p.rougePale)
        "decision" -> Puce("À décider par toi", p.orange, p.orangePale)
        "action" -> Puce("Action proposée", p.vert, p.vertPale)
        else -> Puce("À savoir", p.bleuFonce, p.bleuPale)
    }
}

@Composable
private fun CarteConseil(x: JSONObject, ouvrir: () -> Unit) {
    val p = Charte.p
    CarteVerre(onClick = ouvrir, accent = if (x.txt("niveau") == "alerte") p.rouge.copy(alpha = 0.4f) else null) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                puceNiveau(x.txt("niveau")); Spacer(Modifier.weight(1f))
                Text(when (x.txt("canal")) { "google" -> "Google"; "meta" -> "Facebook"; "chatgpt" -> "ChatGPT"; else -> x.txt("canal") }, style = MaterialTheme.typography.labelMedium, color = p.gravier)
            }
            Text(x.txt("action"), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun DetailConseil(x: JSONObject) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp).navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        puceNiveau(x.txt("niveau"))
        Text(x.txt("action"), style = MaterialTheme.typography.headlineMedium)
        Text(listOf(x.txt("campagne"), x.txt("par"), quand(x.txt("le"))).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
        Conseil("Pourquoi", x.txt("raison").replace("\\n", "\n"))
        if (x.txt("preuve").isNotBlank()) Text("Preuve : " + x.txt("preuve"), style = MaterialTheme.typography.bodySmall)
        if (x.txt("niveau") == "decision") Note("Cette décision se prend avec la garde de la pub : réponds-lui dans Décisions. L'app ne change aucune campagne.", "warn")
    }
}

@Composable
private fun CarteDemande(x: JSONObject, ouvrir: () -> Unit) {
    val p = Charte.p
    val q = x.obj("qualification")
    val choix = CHOIX_PUB.firstOrNull { it.cle == q?.txt("choix") }
    CarteVerre(onClick = ouvrir, accent = if (q == null) p.orange.copy(alpha = 0.45f) else null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Rond(nomCourt(x).take(1), couleurCanal(x.txt("canal")), 44.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(nomCourt(x), style = MaterialTheme.typography.titleMedium)
                Text(x.txt("campagne"), style = MaterialTheme.typography.bodySmall, maxLines = 1)
                when (choix?.cle) {
                    null -> Puce("À qualifier", p.orange, p.orangePale)
                    "chantier" -> Puce(choix.etat, p.vert, p.vertPale)
                    "pas_chantier", "rien_a_faire" -> Puce(choix.etat, p.gravier, p.trait.copy(alpha = 0.5f))
                    else -> Puce(choix.etat, p.bleuFonce, p.bleuPale)
                }
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Voir le détail", tint = p.bleu)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailDemande(x: JSONObject, api: Api, alertes: List<String>, fini: () -> Unit) {
    val p = Charte.p
    val q = x.obj("qualification")
    var envoi by remember { mutableStateOf(false) }
    var erreur by remember { mutableStateOf<String?>(null) }
    val portee = rememberCoroutineScope()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val fen = x.obj("fenetre")?.takeIf { it.txt("du").isNotBlank() && it.txt("au").isNotBlank() }
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp).navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        alertes.forEach { Note(it, "warn") }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Rond(nomCourt(x).take(1), couleurCanal(x.txt("canal")), 48.dp)
            Spacer(Modifier.width(14.dp))
            Column {
                Text(nomCourt(x), style = MaterialTheme.typography.headlineMedium)
                Text(x.txt("canal_nom") + " · relevé le " + quand(x.txt("releve_le")), style = MaterialTheme.typography.bodySmall)
            }
        }
        CarteVerre {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Libelle("D'où vient cette demande")
                Text("Campagne : " + x.txt("campagne"), style = MaterialTheme.typography.bodyMedium, color = p.encre)
                Text(x.txt("detail"), style = MaterialTheme.typography.bodyLarge)
                fen?.let { Text("Comptée entre le " + quand(it.txt("du")) + " et le " + quand(it.txt("au")) + ".", style = MaterialTheme.typography.titleSmall, color = p.encre) }
            }
        }
        CarteVerre {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Libelle("Où retrouver la personne")
                when (x.txt("canal")) {
                    "meta" -> {
                        Text("Son nom et son téléphone sont dans Meta, au Centre des prospects. L'app n'a pas encore le droit de les lire.", style = MaterialTheme.typography.bodyLarge)
                        BoutonLigne("Ouvrir le Centre des prospects") {
                            ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://business.facebook.com/latest/leads_center")))
                        }
                    }
                    "google" -> Text("Google ne donne ni le nom ni le numéro. " + (if (fen != null) "Regarde tes appels manqués et tes mails entre le " + quand(fen.txt("du")) + " et le " + quand(fen.txt("au")) + "." else "Il compte un appel ou un formulaire sur les 30 jours avant le relevé : regarde tes appels manqués et tes mails de cette période."), style = MaterialTheme.typography.bodyLarge)
                    else -> Text("Regarde tes appels et tes mails de cette période.", style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        Text("C'était un vrai chantier ?", style = MaterialTheme.typography.titleLarge)
        CHOIX_PUB.forEach { c ->
            val pris = q?.txt("choix") == c.cle
            Column(
                Modifier.fillMaxWidth().clip(RayonBloc).background(if (pris) p.bleuPale else p.carte).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (c.cle == "chantier") BoutonPlein(c.bouton, Modifier.fillMaxWidth(), actif = !envoi && !pris, fond = p.vert) { qualifier(portee, api, x, c.cle, { envoi = it }, { erreur = it }, fini) }
                else BoutonLigne(c.bouton, Modifier.fillMaxWidth(), actif = !envoi && !pris, couleur = if (c.cle == "pas_chantier") p.texte else p.bleuFonce) { qualifier(portee, api, x, c.cle, { envoi = it }, { erreur = it }, fini) }
                Text((if (pris) "Ton choix actuel. " else "") + c.explication, style = MaterialTheme.typography.bodyMedium)
            }
        }
        erreur?.let { Text(it, color = p.rouge, style = MaterialTheme.typography.bodyMedium) }
        Text("Ce clic n'envoie rien à personne et ne change aucune campagne.", style = MaterialTheme.typography.bodySmall)
    }
}

private fun qualifier(portee: kotlinx.coroutines.CoroutineScope, api: Api, x: JSONObject, choix: String,
                      envoi: (Boolean) -> Unit, erreur: (String?) -> Unit, fini: () -> Unit) {
    envoi(true); erreur(null)
    portee.launch {
        try {
            api.ecrire("/api/pub/qualifier", "pub-qualif", JSONObject().put("id", x.txt("id")).put("choix", choix))
            fini()
        } catch (e: Exception) {
            erreur("Pas enregistré : " + (e.message ?: "erreur"))
        } finally { envoi(false) }
    }
}
