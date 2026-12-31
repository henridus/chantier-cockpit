package io.github.henridus.chantier

// AI agents prepare a subject, the human decides. Nothing is sent without a tap; a free-text answer is always possible.

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
fun EcranDecisions(d: Donnees, api: Api, apres: () -> Unit) {
    var tout by rememberSaveable { mutableStateOf(false) }
    val rouverts = remember { mutableStateListOf<String>() }
    val p = Charte.p
    val b = d.ia?.obj("brief")
    val sujets = d.sujets.sortedWith(compareBy({ if (it.optBoolean("attend_reponse") && d.choixDe(it) == null) 0 else 1 }, { RANG[it.txt("urgence")] ?: 9 }))
    val aDecider = sujets.filter { it.optBoolean("attend_reponse") && d.choixDe(it) == null }
    val montres = if (tout) sujets else aDecider
    Page {
        item {
            TitrePage("Tes décisions", when {
                b == null -> "Le pilote n'a pas encore déposé de briefing."
                aDecider.isEmpty() -> "Rien ne t'attend. Le pilote repasse demain matin."
                else -> "${aDecider.size} décision${if (aDecider.size > 1) "s" else ""} t'attend${if (aDecider.size > 1) "ent" else ""}. Un toucher suffit ; rien ne part sans ton clic."
            })
        }
        if (b != null && b.txt("resume").isNotBlank()) item { Conseil("Le mot du pilote, écrit le " + quand(b.txt("genere_le")), b.txt("resume")) }

        val apres = sujets.count { s -> d.choixDe(s)?.let { instant(it.txt("le")) > instant(b?.txt("genere_le") ?: "") } ?: false }
        if (b != null && apres > 0) item {
            Note("Tu as répondu à $apres sujet${if (apres > 1) "s" else ""} depuis ce texte : il date d'avant tes réponses. Tes choix sont enregistrés ; le pilote les applique à son prochain passage (${prochainPassage()}).", "warn")
        }

        d.ia?.obj("demandes_agents")?.let { h ->
            val liste = h.liste("liste").sortedBy { RANG_AGENTS[it.txt("urgence")] ?: 9 }
            if (h.optBoolean("lu", true) && liste.isNotEmpty()) {
                item { EnteteSection("Demandes des agents", "${h.optInt("total", liste.size)}") }
                liste.forEach { x -> item(key = "agent-" + x.txt("id")) { CarteAgent(x) } }
                item {
                    Text("Ce que les agents attendent de toi" + (if (h.txt("le").isNotBlank()) ", relevé le " + quand(h.txt("le")) else "") + ". Rien ne se clique ici pour l'instant.",
                        style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 4.dp))
                }
            } else if (!h.optBoolean("lu", true)) item { Note("Les demandes des agents ne sont pas lisibles pour l'instant.", "warn") }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Onglet("À décider (${aDecider.size})", !tout) { tout = false }
                Onglet("Tout (${sujets.size})", tout) { tout = true }
            }
        }
        if (montres.isEmpty() && b != null) item { Note("Tout est décidé pour aujourd'hui. Touche « Tout » pour revoir les sujets.", "good") }
        montres.forEach { s ->
            item(key = s.txt("id")) {
                CarteSujet(s, d, api, rouvert = s.txt("id") in rouverts, rouvrir = { rouverts.add(s.txt("id")) },
                    fait = { rouverts.remove(s.txt("id")); apres() })
            }
        }
        if (b != null) item {
            Text("Briefing de ${b.txt("par").ifBlank { "l'agent" }}, ${quand(b.txt("genere_le"))}.", style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 4.dp))
        }
    }
}

@Composable
private fun Onglet(texte: String, actif: Boolean, onClick: () -> Unit) {
    val p = Charte.p
    Text(texte, style = MaterialTheme.typography.labelLarge, color = if (actif) p.surBouton else p.texte,
        modifier = Modifier.clip(CircleShape).background(if (actif) p.bouton else p.verre).clickable(onClick = onClick)
            .heightIn(min = 44.dp).padding(horizontal = 18.dp, vertical = 12.dp))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CarteSujet(s: JSONObject, d: Donnees, api: Api, rouvert: Boolean, rouvrir: () -> Unit, fait: () -> Unit) {
    val p = Charte.p
    val id = s.txt("id")
    val choix = d.ia?.obj("choix") ?: JSONObject()
    val brut = d.ia?.obj("decisions")?.obj(id)
    val dec = d.choixDe(s)
    var mot by rememberSaveable(id) { mutableStateOf("") }
    var envoi by remember { mutableStateOf(false) }
    var erreur by remember { mutableStateOf<String?>(null) }
    var avis by rememberSaveable(id + ":avis") { mutableStateOf(false) }
    var detail by rememberSaveable(id + ":detail") { mutableStateOf(false) }
    val portee = rememberCoroutineScope()
    val coul = Charte.couleurCategorie(s.txt("categorie"))

    fun envoyer(c: String) {
        if (envoi) return
        envoi = true; erreur = null
        portee.launch {
            try {
                api.ecrire("/api/ia", "ia", JSONObject().put("sujet", id).put("choix", c).put("note", mot.trim()))
                mot = ""; fait()
            } catch (e: Exception) {
                erreur = "Pas enregistré : " + (e.message ?: "erreur")
            } finally { envoi = false }
        }
    }

    CarteVerre(accent = if (s.txt("urgence") == "haute" && dec == null && s.optBoolean("attend_reponse")) p.rouge.copy(alpha = 0.4f) else null) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Rond(s.txt("categorie").take(1).ifBlank { "?" }, coul, 46.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(s.txt("titre"), style = MaterialTheme.typography.titleLarge)
                    Text(listOf(s.txt("categorie"), "suivi par " + s.txt("responsable").ifBlank { "l'agent" },
                        s.txt("depuis").takeIf { it.isNotBlank() }?.let { "depuis le " + quand(it) }).filterNotNull().joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) { PuceUrgence(s.txt("urgence")) }
            if (s.txt("resume").isNotBlank()) Text(s.txt("resume"), style = MaterialTheme.typography.bodyLarge, color = p.encre)
            if (s.txt("recommandation").isNotBlank()) Conseil("Ce que je te conseille", s.txt("recommandation"))

            if (brut != null && dec == null) Note(
                if (brut.has("valide") && !brut.optBoolean("valide", true)) "Un clic sur ce sujet ne vient pas de ton téléphone ni de ton poste : il a été ignoré. Choisis toi-même ci-dessous."
                else "Le pilote te repose la question. Ton choix précédent : « ${brut.txt("texte")} », le ${quand(brut.txt("le"))}.", "warn")

            if (dec != null && !rouvert) {
                Column(Modifier.fillMaxWidth().clip(RayonBloc).background(p.vertPale).padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Ton choix : " + dec.txt("texte").ifBlank { dec.txt("choix") }, style = MaterialTheme.typography.titleSmall, color = p.vert)
                    if (dec.txt("note").isNotBlank()) Text("« " + dec.txt("note") + " »", style = MaterialTheme.typography.bodyMedium, color = p.vert)
                    Text("Le " + quand(dec.txt("le")) + ". Le pilote l'applique à son prochain passage.", style = MaterialTheme.typography.bodySmall)
                    BoutonDiscret("Changer", couleur = p.vert) { rouvrir() }
                }
            } else {
                Libelle(if (s.optBoolean("attend_reponse")) "Ta décision" else "Si tu veux reprendre la main")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val options = s.liste("options")
                    options.forEachIndexed { i, o ->
                        if (i == 0) BoutonPlein(o.txt("texte"), actif = !envoi) { envoyer(o.txt("id")) }
                        else BoutonLigne(o.txt("texte"), actif = !envoi) { envoyer(o.txt("id")) }
                    }
                    listOf("ok", "agent", "moi", "plus_tard", "abandon").filter { choix.has(it) && !(options.isNotEmpty() && it == "ok") }.forEach { c ->
                        when (c) {
                            "ok" -> BoutonPlein(choix.txt(c), actif = !envoi) { envoyer(c) }
                            "plus_tard", "abandon" -> BoutonDiscret(choix.txt(c), actif = !envoi) { envoyer(c) }
                            else -> BoutonLigne(choix.txt(c), actif = !envoi) { envoyer(c) }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Libelle("Ou dis-lui autre chose")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = mot, onValueChange = { if (it.length <= 500) mot = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("Je veux autre chose : …", style = MaterialTheme.typography.bodyMedium) },
                            textStyle = MaterialTheme.typography.bodyLarge, shape = RayonBloc, minLines = 1, maxLines = 6,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { if (mot.isNotBlank()) envoyer("autre") }),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = p.bleu, unfocusedBorderColor = p.trait,
                                focusedContainerColor = p.carte, unfocusedContainerColor = p.carte),
                        )
                        Spacer(Modifier.width(8.dp))
                        FilledIconButton(
                            onClick = { envoyer("autre") }, enabled = mot.isNotBlank() && !envoi,
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = p.bleu, contentColor = Color_Blanc,
                                disabledContainerColor = p.trait, disabledContentColor = p.gravier),
                            modifier = Modifier.padding(start = 2.dp).heightIn(min = 52.dp).width(52.dp),
                        ) { Icon(Icons.AutoMirrored.Filled.Send, "Envoyer ce mot") }
                    }
                    Text(if (mot.isBlank()) "Écris ou dicte ton idée, puis ➤ : elle part seule au pilote. Si tu touches un bouton au-dessus, ton mot part avec."
                        else "➤ envoie « Je veux autre chose » avec ton mot. Un bouton au-dessus l'envoie avec ce choix.",
                        style = MaterialTheme.typography.bodySmall)
                }
            }
            erreur?.let { Text(it, color = p.rouge, style = MaterialTheme.typography.bodyMedium) }

            val lesAvis = s.liste("avis")
            if (lesAvis.isNotEmpty()) Depliant("Ce qu'en disent les agents", "${lesAvis.size} avis", avis, { avis = !avis },
                signes = { lesAvis.forEach { a -> SigneAvis(a.txt("verdict"), 24.dp) } }) {
                lesAvis.forEach { a ->
                    Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
                        if (a.txt("verdict").isNotBlank()) { SigneAvis(a.txt("verdict")); Spacer(Modifier.width(12.dp)) }
                        Column {
                            Text(a.txt("qui"), style = MaterialTheme.typography.titleSmall)
                            Text(a.txt("texte"), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            val lignes = s.textes("detail")
            if (lignes.isNotEmpty() || s.txt("preuve").isNotBlank()) Depliant("Le détail", "déplier pour lire", detail, { detail = !detail }) {
                lignes.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 3.dp)) }
                if (s.txt("preuve").isNotBlank()) Text("Preuve : " + s.txt("preuve"), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

private val Color_Blanc = androidx.compose.ui.graphics.Color.White

@Composable
fun Depliant(titre: String, sous: String, ouvert: Boolean, basculer: () -> Unit, signes: (@Composable () -> Unit)? = null, contenu: @Composable () -> Unit) {
    val p = Charte.p
    Column(Modifier.fillMaxWidth().clip(RayonBloc).background(p.carte.copy(alpha = if (p.sombre) 1f else 0.7f))) {
        Row(Modifier.fillMaxWidth().clickable(onClick = basculer).heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(if (ouvert) "⌄" else "›", style = MaterialTheme.typography.titleMedium, color = p.gravier)
            Spacer(Modifier.width(12.dp))
            Text(titre, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            if (signes != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) { signes() }
                Spacer(Modifier.width(8.dp))
            }
            Text(if (ouvert) "replier" else sous, style = MaterialTheme.typography.bodySmall)
        }
        AnimatedVisibility(ouvert) { Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp)) { contenu() } }
    }
}

fun instant(iso: String): Long = try { java.time.OffsetDateTime.parse(iso).toInstant().toEpochMilli() } catch (e: Exception) { 0L }

fun prochainPassage(): String {
    val n = java.time.LocalTime.now(); val m = n.hour * 60 + n.minute
    return when { m < 8 * 60 + 43 -> "ce matin à 8 h 43"; m < 13 * 60 + 43 -> "aujourd'hui à 13 h 43"; else -> "demain à 8 h 43" }
}

private val RANG_AGENTS = mapOf("haute" to 0, "elevee" to 1, "normale" to 2)

@Composable
private fun CarteAgent(x: JSONObject) {
    val p = Charte.p
    CarteVerre(accent = if (x.txt("urgence") == "haute") p.rouge.copy(alpha = 0.4f) else null) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                when (x.txt("urgence")) {
                    "haute" -> Puce("Urgent", p.rouge, p.rougePale)
                    "elevee" -> Puce("Important", p.orange, p.orangePale)
                    else -> Puce("À voir", p.bleuFonce, p.bleuPale)
                }
                Spacer(Modifier.weight(1f))
                if (x.txt("depuis").isNotBlank()) Text("depuis le " + quand(x.txt("depuis")), style = MaterialTheme.typography.labelMedium, color = p.gravier)
            }
            Text(x.txt("titre"), style = MaterialTheme.typography.titleMedium)
            if (x.txt("quoi").isNotBlank()) Text(x.txt("quoi"), style = MaterialTheme.typography.bodyMedium)
            if (x.txt("geste").isNotBlank()) Text("Ce qu'il te faut faire : " + x.txt("geste"), style = MaterialTheme.typography.bodyMedium, color = p.encre)
            if (x.txt("source").isNotBlank()) Text("Source : " + x.txt("source"), style = MaterialTheme.typography.bodySmall)
        }
    }
}
