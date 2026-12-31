package io.github.henridus.chantier

// Shared page layout, update banner and settings.

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun Page(contenu: LazyListScope.() -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = contenu,
    )
}

fun vueDe(module: String) = when (module) { "ia" -> Vue.Decisions; "pub" -> Vue.Pub; "prospection" -> Vue.Prospection; "agents-ia" -> Vue.Agents; else -> null }

@Composable
fun NouvelleVersion(d: Donnees, ouvrir: (String) -> Unit) {
    val v = d.version ?: return
    if (v.optInt("versionCode", 0) <= BuildConfig.VERSION_CODE) return
    val p = Charte.p
    CarteVerre(accent = p.bleu) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Nouvelle version de l'app : " + v.txt("versionName"), style = MaterialTheme.typography.titleMedium)
            if (v.txt("notes").isNotBlank()) Text(v.txt("notes"), style = MaterialTheme.typography.bodyMedium)
            BoutonPlein("Télécharger et installer", fond = p.bleu) { ouvrir(v.txt("apk").ifBlank { "/android/app.apk" }) }
        }
    }
}

@Composable
fun EcranReglages(api: Api, d: Donnees, recharger: () -> Unit, ouvrir: (String) -> Unit) {
    var adresse by remember { mutableStateOf(api.base) }
    val p = Charte.p
    Page {
        item { TitrePage("Réglages", "Chantier Cockpit " + BuildConfig.VERSION_NAME + " (version " + BuildConfig.VERSION_CODE + ")") }
        item { NouvelleVersion(d, ouvrir) }
        item {
            CarteVerre {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Serveur", style = MaterialTheme.typography.titleMedium)
                    Text("L'adresse de ton serveur. Par défaut : le serveur de démonstration lancé sur ton PC.",
                        style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(adresse, { adresse = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        textStyle = MaterialTheme.typography.bodyMedium, shape = RayonBloc,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = p.bleu, unfocusedBorderColor = p.trait))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BoutonPlein("Enregistrer") { api.base = adresse; recharger() }
                        BoutonDiscret("Serveur de démo") { adresse = Api.DEFAUT; api.base = Api.DEFAUT; recharger() }
                    }
                }
            }
        }
        item {
            CarteVerre {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Notifications", style = MaterialTheme.typography.titleMedium)
                    Text("Toutes les 15 minutes, l'app regarde s'il y a du nouveau urgent. Seulement l'urgent : une notification par nouvelle urgence, qui s'enlève quand c'est fait.",
                        style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        item {
            CarteVerre {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Le tableau de bord complet", style = MaterialTheme.typography.titleMedium)
                    Text("Tout ce que l'app ne montre pas (campagnes, fiches, carte) reste sur le tableau de bord.", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(4.dp))
                    BoutonLigne("Ouvrir le tableau de bord") { ouvrir("/") }
                }
            }
        }
        item { Text("Police Montserrat (licence SIL OFL 1.1).", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 4.dp)) }
    }
}
