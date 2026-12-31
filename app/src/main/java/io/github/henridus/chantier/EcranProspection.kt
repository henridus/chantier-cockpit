package io.github.henridus.chantier

// Today's list: who to call, who to write to, which tender to decide on.

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.time.LocalDate

@Composable
fun EcranProspection(d: Donnees, api: Api, ouvrir: (String) -> Unit, apres: () -> Unit) {
    val p = Charte.p
    val b = d.bon
    var semaine by rememberSaveable { mutableStateOf(false) }
    Page {
        item {
            TitrePage(b?.txt("titre")?.ifBlank { null } ?: "Aujourd'hui",
                "Le bon du jour : à qui écrire et quoi décider, dans l'ordre.")
        }
        if (b == null) {
            item { Note("Le bon du jour n'est pas lisible : le serveur n'a peut-être pas encore cette route. Touche ↻ en haut, ou ouvre la page sur le tableau de bord.", "warn") }
            item { BoutonLigne("Ouvrir Aujourd'hui sur le tableau de bord") { ouvrir("/#/?a=faire") } }
            return@Page
        }
        val lignes = b.liste("bon")
        val source = b.obj("source")
        if (source != null && !source.optBoolean("present", true)) {
            item { Note("Les données ne sont pas arrivées sur le serveur : la liste ne peut pas être calculée. Ce n'est pas « rien à faire ». Réessaie plus tard, ou vérifie le serveur.", "bad") }
            return@Page
        }
        if ((source?.optDouble("age_h", 0.0) ?: 0.0) > 26) item {
            Note("Les données ont ${source!!.optDouble("age_h").toInt()} heures : la liste peut être dépassée.", "warn")
        }
        item { EnteteSection("À faire aujourd'hui", if (lignes.isEmpty()) null else "${b.optInt("reste")} sur ${lignes.size}") }
        if (lignes.isEmpty()) item { Note("Rien à faire aujourd'hui : aucun prospect joignable par mail ni décision en attente.", "good") }
        lignes.forEach { x -> item(key = x.txt("cle")) { LigneBon(x, api, ouvrir, apres) } }

        val jours = b.liste("semaine")
        if (jours.isNotEmpty()) item {
            val apresAuj = jours.filter { it.txt("iso") > b.txt("jour") }.sumOf { j -> j.liste("items").count { it.txt("cote") != "fait" } }
            Depliant("À faire cette semaine", "$apresAuj chose${if (apresAuj > 1) "s" else ""} après aujourd'hui", semaine, { semaine = !semaine }) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Puce("Nous", p.bleu, p.bleuPale); Puce("Leurs échéances", p.orange, p.orangePale); Puce("Proposé", p.gravier, p.trait.copy(alpha = 0.5f))
                    }
                    jours.forEach { j -> Jour(j) }
                    Text("Les jours « proposé » suivent l'ordre du bon du jour : ce qui n'est pas fait aujourd'hui revient demain.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        b.obj("chiffres")?.let { c ->
            item {
                Text("${c.optInt("prospects")} prospects dans le CRM (+${c.optInt("nouveaux_7j")} cette semaine). ${c.optInt("cliques")} ont cliqué sur un mail." +
                    (b.txt("donnees_le").takeIf { it.isNotBlank() }?.let { " Données du " + quand(it) + "." } ?: ""),
                    style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 4.dp))
            }
        }
        item { BoutonDiscret("Tout le tableau de bord ›", couleur = p.bleu) { ouvrir("/#/?a=faire") } }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LigneBon(x: JSONObject, api: Api, ouvrir: (String) -> Unit, apres: () -> Unit) {
    val p = Charte.p
    val ctx = LocalContext.current
    val fait = x.obj("fait")
    val decider = x.txt("type") == "decider"
    var envoi by remember { mutableStateOf(false) }
    var erreur by remember { mutableStateOf<String?>(null) }
    val portee = rememberCoroutineScope()

    fun tache(f: Boolean, decision: String? = null) {
        envoi = true; erreur = null
        portee.launch {
            try {
                val corps = JSONObject().put("cle", x.txt("cle")).put("fait", f).put("titre", x.txt("titre_tache"))
                if (decision != null) corps.put("decision", decision)
                api.ecrire("/api/taches", "tache", corps); apres()
            } catch (e: Exception) { erreur = "Pas enregistré : " + (e.message ?: "erreur") } finally { envoi = false }
        }
    }

    CarteVerre(modifier = Modifier.alpha(if (fait != null) 0.72f else 1f), accent = if (decider && fait == null) p.orange.copy(alpha = 0.4f) else null) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Rond(if (fait != null) "✓" else x.optInt("numero").toString(), if (fait != null) p.vert else if (decider) p.orange else p.bleu, 38.dp, plein = fait == null)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(x.txt("titre"), style = MaterialTheme.typography.titleMedium)
                    Text(x.txt("pourquoi"), style = MaterialTheme.typography.bodyMedium)
                    if (x.txt("meta").isNotBlank()) Text(x.txt("meta"), style = MaterialTheme.typography.bodySmall)
                    if (decider) Echeances(x)
                    if (fait != null) Text(
                        when { fait.txt("decision") == "passer" -> "Décision : on passe"; fait.txt("decision") == "soumissionner" -> "Décision : on soumissionne"
                            fait.optBoolean("auto") -> "Mail envoyé"; else -> "Fait" } + (fait.txt("le").takeIf { it.isNotBlank() }?.let { " · " + quand(it) } ?: ""),
                        style = MaterialTheme.typography.labelMedium, color = p.vert)
                }
            }
            if (fait == null) FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (decider) {
                    BoutonPlein("On soumissionne", actif = !envoi) { tache(true, "soumissionner") }
                    BoutonLigne("On passe", actif = !envoi) { tache(true, "passer") }
                    BoutonDiscret("Voir l'échéance", couleur = p.bleu) { ouvrir("/#/campagnes") }
                } else {
                    x.obj("telephone")?.let { t ->
                        BoutonPlein("Appeler " + t.txt("affiche"), fond = p.bleu) {
                            ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + t.txt("lien"))))
                        }
                    }
                    if (x.txt("ecrire").isNotBlank()) BoutonLigne("Écrire le mail") { ouvrir(x.txt("ecrire")) }
                    BoutonDiscret("C'est fait", actif = !envoi, couleur = p.vert) { tache(true) }
                }
            } else if (!fait.optBoolean("auto")) {
                BoutonDiscret("Annuler", actif = !envoi) { tache(false) }
            }
            erreur?.let { Text(it, color = p.rouge, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

@Composable
private fun Echeances(x: JSONObject) {
    val p = Charte.p
    val auj = LocalDate.now().toString()
    val bientot = LocalDate.now().plusDays(7).toString()
    val q = x.txt("questions").takeIf { it.take(10) >= auj } ?: ""
    val r = x.txt("remise").takeIf { it.take(10) >= auj } ?: ""
    val bouts = listOfNotNull(
        q.takeIf { it.isNotBlank() }?.let { "Questions jusqu'au " + jourCourt(it) },
        r.takeIf { it.isNotBlank() }?.let { "Remise le " + jourCourt(it) + (if (it.length > 11) " à " + it.substring(11, 16) else "") },
    )
    if (bouts.isEmpty()) return
    val proche = listOf(q, r).any { it.isNotBlank() && it.take(10) >= auj && it.take(10) <= bientot }
    Text(bouts.joinToString(" · "), style = MaterialTheme.typography.labelMedium, color = if (proche) p.orange else p.bleuFonce)
}

private val MOIS = listOf("janv.", "févr.", "mars", "avr.", "mai", "juin", "juil.", "août", "sept.", "oct.", "nov.", "déc.")
fun jourCourt(iso: String): String {
    val m = Regex("""(\d{4})-(\d\d)-(\d\d)""").find(iso) ?: return iso
    val (_, mo, j) = m.destructured
    return j.toInt().toString() + " " + MOIS[mo.toInt() - 1]
}

@Composable
private fun Jour(j: JSONObject) {
    val p = Charte.p
    val auj = j.optBoolean("aujourdhui")
    Column(Modifier.alpha(if (j.optBoolean("passe")) 0.6f else 1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(j.txt("jour").replaceFirstChar { it.uppercase() } + " " + j.txt("date"), style = MaterialTheme.typography.titleSmall,
                color = if (auj) p.bleu else p.encre)
            if (auj) Puce("Aujourd'hui", p.bleu, p.bleuPale, point = false)
        }
        val items = j.liste("items")
        if (items.isEmpty()) Text(if (j.optBoolean("ouvrable")) "Rien de daté" else "Week-end", style = MaterialTheme.typography.bodySmall)
        items.forEach { it ->
            val c = when (it.txt("cote")) { "eux" -> p.orange; "fait" -> p.vert; "propose" -> p.gravier; else -> p.bleu }
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                Box(Modifier.width(3.dp).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(c))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text((it.txt("heure").takeIf { h -> h.isNotBlank() }?.let { h -> "$h  " } ?: "") + it.txt("titre"),
                        style = MaterialTheme.typography.bodyMedium, color = p.encre)
                    if (it.txt("sous").isNotBlank()) Text(it.txt("sous"), style = MaterialTheme.typography.bodySmall, maxLines = 2)
                    val noms = it.textes("noms")
                    if (noms.isNotEmpty()) Text(noms.take(4).joinToString(", ") + (if (noms.size > 4) " et ${noms.size - 4} autres" else ""),
                        style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
