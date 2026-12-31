package io.github.henridus.chantier

// Home: what is urgent, today's list, pending decisions, ads, then the modules. Two columns on a wide screen.

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun EcranAccueil(d: Donnees, aller: (Vue) -> Unit, ouvrir: (String) -> Unit, ouvrirTuile: (String, String) -> Unit, charge: Boolean) {
    val p = Charte.p
    val u = d.urgences
    val jour = d.bon?.txt("titre")?.takeIf { it.isNotBlank() }
        ?: LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH)).replaceFirstChar { it.uppercase() }
    val large = LocalConfiguration.current.screenWidthDp >= 600
    Page {
        item { TitrePage(jour, "Bonjour. Ce qui compte aujourd'hui, dans l'ordre.") }
        item { NouvelleVersion(d, ouvrir) }
        if (d.modules == null && charge) item { Chargement() }

        val cartes = mutableListOf<@Composable () -> Unit>()
        if (u.total > 0) cartes.add {
            CarteVerre(accent = p.rouge.copy(alpha = 0.45f)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Urgent", style = MaterialTheme.typography.titleLarge, color = p.rouge, modifier = Modifier.weight(1f))
                        PastilleRouge(u.total)
                    }
                    u.lignes.forEach { l ->
                        Ligne(l.texte, Charte.couleurModule(l.id), rouge = true) { vueDe(l.id)?.let(aller) ?: ouvrir("/") }
                    }
                }
            }
        }

        d.bon?.let { b ->
            val lignes = b.liste("bon")
            val reste = b.optInt("reste", 0)
            cartes.add {
                CarteVerre(onClick = { aller(Vue.Prospection) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Le bon du jour", style = MaterialTheme.typography.titleLarge)
                                Text(if (reste == 0) "Tout est fait. Bravo." else "$reste à faire aujourd'hui, sur ${lignes.size}",
                                    style = MaterialTheme.typography.bodyMedium, color = if (reste == 0) p.vert else p.gravier)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = p.bleu)
                        }
                        lignes.filter { it.isNull("fait") }.take(3).forEach { x ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Rond(x.optInt("numero").toString(), p.bleu, 30.dp)
                                Spacer(Modifier.width(12.dp))
                                Text(x.txt("titre"), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        val attente = d.sujets.filter { it.optBoolean("attend_reponse") && d.choixDe(it) == null }
        if (d.ia != null) cartes.add {
            CarteVerre(onClick = { aller(Vue.Decisions) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Tes décisions", style = MaterialTheme.typography.titleLarge)
                            Text(if (attente.isEmpty()) "Rien ne t'attend." else "${attente.size} décision${if (attente.size > 1) "s" else ""} t'attend${if (attente.size > 1) "ent" else ""}",
                                style = MaterialTheme.typography.bodyMedium, color = if (attente.isEmpty()) p.vert else p.bleu)
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = p.bleu)
                    }
                    attente.sortedBy { RANG[it.txt("urgence")] ?: 9 }.take(3).forEach { s ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(if (s.txt("urgence") == "haute") p.rouge else Charte.couleurCategorie(s.txt("categorie"))))
                            Spacer(Modifier.width(12.dp))
                            Text(s.txt("titre"), style = MaterialTheme.typography.bodyMedium, color = p.encre, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        d.pub?.let { pub ->
            val n = pub.optInt("a_qualifier", 0)
            cartes.add {
                CarteVerre(onClick = { aller(Vue.Pub) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Publicité", style = MaterialTheme.typography.titleLarge)
                            d.pubReleves?.let { r ->
                                val ps = listOf(r.obj("google")?.obj("periodes")?.obj("30_derniers_jours"), r.obj("meta")?.obj("periodes")?.obj("30_derniers_jours"),
                                    r.obj("chatgpt")?.obj("periodes")?.obj("30_derniers_jours")).filterNotNull()
                                val dep = ps.sumOf { it.optDouble("depense_chf", 0.0) }; val dem = ps.sumOf { it.optDouble("demandes", 0.0) }
                                if (ps.isNotEmpty()) Text("%.0f CHF sur 30 jours · %d demande%s".format(java.util.Locale.FRENCH, dep, dem.toInt(), if (dem >= 2) "s" else ""),
                                    style = MaterialTheme.typography.bodyMedium, color = p.encre)
                            }
                            Text(if (n == 0) "Toutes les demandes sont qualifiées." else "$n demande${if (n > 1) "s" else ""} de la pub à qualifier",
                                style = MaterialTheme.typography.bodyMedium, color = if (n == 0) p.vert else p.orange)
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = p.bleu)
                    }
                }
            }
        }

        cartes.chunked(if (large) 2 else 1).forEach { rang ->
            item {
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    rang.forEach { c -> Box(Modifier.weight(1f).fillMaxHeight(), propagateMinConstraints = true) { c() } }
                }
            }
        }

        val mods = d.modules?.liste("modules") ?: emptyList()
        if (mods.isNotEmpty()) {
            item { EnteteSection("Les modules") }
            mods.chunked(if (large) 4 else 2).forEach { rang ->
                item {
                    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        rang.forEach { m -> Box(Modifier.weight(1f).fillMaxHeight(), propagateMinConstraints = true) { TuileModule(m, u, aller, ouvrirTuile) } }
                        repeat((if (large) 4 else 2) - rang.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

val RANG = mapOf("haute" to 0, "elevee" to 1, "normale" to 2, "info" to 3)

@Composable
private fun Ligne(texte: String, couleur: Color, rouge: Boolean = false, onClick: () -> Unit) {
    val p = Charte.p
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(couleur))
        Spacer(Modifier.width(12.dp))
        Text(texte, style = MaterialTheme.typography.bodyLarge, color = if (rouge) p.rouge else p.encre,
            fontWeight = if (rouge) FontWeight.SemiBold else FontWeight.Normal, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = p.gravier)
    }
}

@Composable
private fun TuileModule(m: org.json.JSONObject, u: Urgences, aller: (Vue) -> Unit, ouvrirTuile: (String, String) -> Unit) {
    val p = Charte.p
    val id = m.txt("id")
    val enseigne = enseigneDe(id, m.txt("nom"))
    val couleur = enseigne?.couleur ?: Charte.couleurModule(id)
    val urg = u.de(id)
    val att = u.attente[id]
    CarteVerre(onClick = { vueDe(id)?.let(aller) ?: ouvrirTuile(m.txt("nom"), m.txt("url").ifBlank { "/" }) }, interieur = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(couleur), contentAlignment = Alignment.Center) {
                    if (enseigne != null) Icon(enseigne.icone, null, tint = Color.White, modifier = Modifier.size(24.dp))
                    else Text(m.txt("nom").take(1), color = Color.White, fontFamily = Montserrat, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.weight(1f))
                PastilleRouge(urg?.n ?: 0)
            }
            Text(m.txt("nom"), style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(m.txt("resume"), style = MaterialTheme.typography.bodySmall, color = p.texte)
            when {
                urg != null -> Text(urg.texte, style = MaterialTheme.typography.labelMedium, color = p.rouge)
                att != null -> Text(att, style = MaterialTheme.typography.labelMedium, color = p.bleu)
                else -> Text("Rien d'urgent", style = MaterialTheme.typography.labelMedium, color = p.vert)
            }
        }
    }
}
