package io.github.henridus.chantier

// The shell: header, tabs at the bottom on a phone and on the side on an unfolded screen, badges for urgent items.

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private data class Onglet(val vue: Vue, val icone: ImageVector, val module: String?)

private val ONGLETS = listOf(
    Onglet(Vue.Accueil, Icons.Filled.Home, null),
    Onglet(Vue.Prospection, Icons.Filled.Search, "prospection"),
    Onglet(Vue.Decisions, Icons.Filled.CheckCircle, "ia"),
    Onglet(Vue.Agents, Icons.Filled.Face, null),
    Onglet(Vue.Pub, Icons.Filled.ThumbUp, "pub"),
)

@Composable
fun Coque(
    vue: Vue, aller: (Vue) -> Unit, d: Donnees, charge: Boolean, erreur: String?, recharger: () -> Unit,
    contenu: @Composable () -> Unit,
) {
    val p = Charte.p
    val large = LocalConfiguration.current.screenWidthDp >= 600
    val u = d.urgences
    val pastille: (Onglet) -> Int = { o -> if (o.module == null) 0 else (u.de(o.module)?.n ?: 0) }
    val attente: (Onglet) -> Int = { o -> if (o.module == "ia") d.aDecider else 0 }

    FondApp(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Bandeau(vue, u.total, charge, recharger, aller)
            Row(Modifier.weight(1f).fillMaxWidth()) {
                if (large) NavigationRail(containerColor = p.verre, modifier = Modifier.fillMaxHeight()) {
                    Spacer(Modifier.height(8.dp))
                    ONGLETS.forEach { o ->
                        NavigationRailItem(
                            selected = vue == o.vue, onClick = { aller(o.vue) },
                            icon = { IconePastille(o.icone, pastille(o), attente(o)) },
                            label = { TitreOnglet(o.vue.titre) },
                            colors = NavigationRailItemDefaults.colors(indicatorColor = p.bleuPale, selectedIconColor = p.bleuFonce,
                                selectedTextColor = p.bleuFonce, unselectedIconColor = p.gravier, unselectedTextColor = p.gravier),
                        )
                    }
                }
                Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                    Column(Modifier.widthIn(max = if (vue == Vue.Web || vue == Vue.Agents) 2000.dp else 860.dp).fillMaxSize()) {
                        if (erreur != null) BandeauErreur(erreur, recharger)
                        contenu()
                    }
                }
            }
            if (!large) NavigationBar(containerColor = if (p.sombre) p.carte else Color.White.copy(alpha = 0.92f), tonalElevation = 0.dp,
                windowInsets = WindowInsets.navigationBars) {
                ONGLETS.forEach { o ->
                    NavigationBarItem(
                        selected = vue == o.vue, onClick = { aller(o.vue) },
                        icon = { IconePastille(o.icone, pastille(o), attente(o)) },
                        label = { TitreOnglet(o.vue.titre) },
                        colors = NavigationBarItemDefaults.colors(indicatorColor = p.bleuPale, selectedIconColor = p.bleuFonce,
                            selectedTextColor = p.bleuFonce, unselectedIconColor = p.gravier, unselectedTextColor = p.gravier),
                    )
                }
            }
        }
    }
}

@Composable
private fun Bandeau(vue: Vue, urgent: Int, charge: Boolean, recharger: () -> Unit, aller: (Vue) -> Unit) {
    val p = Charte.p
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp))
            .background(Brush.linearGradient(listOf(p.degrade1, p.degrade2)))
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 8.dp, top = 8.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.logo_blanc), contentDescription = "Chantier Cockpit",
                modifier = Modifier.height(34.dp).clickable { aller(Vue.Accueil) })
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Chantier Cockpit", style = MaterialTheme.typography.titleSmall.copy(fontSize = with(LocalDensity.current) { 14.dp.toSp() }), color = Color.White, maxLines = 1, softWrap = false)
                Text(if (urgent > 0) "$urgent chose${if (urgent > 1) "s" else ""} urgente${if (urgent > 1) "s" else ""}" else "Rien d'urgent",
                    style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f), maxLines = 1)
            }
            RondBlanc(onClick = recharger) { Icon(Icons.Filled.Refresh, "Relire", tint = Color.White) }
            RondBlanc(onClick = { aller(Vue.Reglages) }) { Icon(Icons.Filled.Settings, "Réglages", tint = Color.White) }
        }
        if (charge) LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp), color = Color.White, trackColor = Color.Transparent)
    }
}

@Composable
private fun RondBlanc(onClick: () -> Unit, icone: @Composable () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.padding(horizontal = 2.dp).size(44.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f))) { icone() }
}

@Composable
private fun IconePastille(icone: ImageVector, rouge: Int, bleu: Int) {
    val p = Charte.p
    BadgedBox(badge = {
        when {
            rouge > 0 -> Badge(containerColor = p.rouge, contentColor = Color.White) { Text("$rouge", color = Color.White) }
            bleu > 0 -> Badge(containerColor = p.bleu, contentColor = Color.White) { Text("$bleu", color = Color.White) }
        }
    }) { Icon(icone, null) }
}

@Composable
private fun BandeauErreur(texte: String, recharger: () -> Unit) {
    val p = Charte.p
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp).clip(RayonBloc).background(p.rougePale).padding(start = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(texte, color = p.rouge, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(vertical = 12.dp))
        IconButton(onClick = recharger) { Icon(Icons.Filled.Refresh, "Réessayer", tint = p.rouge) }
    }
}

@Composable
private fun TitreOnglet(titre: String) {
    val taille = with(LocalDensity.current) { 11.dp.toSp() }
    Text(titre, style = MaterialTheme.typography.labelMedium.copy(fontSize = taille), maxLines = 1, softWrap = false, overflow = TextOverflow.Visible)
}
