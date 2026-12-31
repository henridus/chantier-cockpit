package io.github.henridus.chantier

// Building blocks: one card shape, one button shape.

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val RayonCarte = RoundedCornerShape(18.dp)
val RayonBloc = RoundedCornerShape(14.dp)

@Composable
fun FondApp(modifier: Modifier = Modifier, contenu: @Composable () -> Unit) {
    val p = Charte.p
    Box(modifier.background(Brush.verticalGradient(listOf(p.fond1, p.fond2, p.fond3)))) { contenu() }
}

@Composable
fun CarteVerre(
    modifier: Modifier = Modifier,
    accent: Color? = null,
    onClick: (() -> Unit)? = null,
    interieur: PaddingValues = PaddingValues(18.dp),
    contenu: @Composable () -> Unit,
) {
    val p = Charte.p
    Box(
        modifier
            .fillMaxWidth()
            .shadow(if (p.sombre) 0.dp else 10.dp, RayonCarte, ambientColor = Color(0x33003868), spotColor = Color(0x4D003868))
            .clip(RayonCarte)
            .background(if (p.sombre) p.carte else Color.White.copy(alpha = 0.86f))
            .border(BorderStroke(1.dp, accent ?: p.bordVerre), RayonCarte)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(interieur),
    ) { contenu() }
}

@Composable
fun BoutonPlein(texte: String, modifier: Modifier = Modifier, actif: Boolean = true, fond: Color? = null, onClick: () -> Unit) {
    val p = Charte.p
    Button(
        onClick = onClick, enabled = actif, modifier = modifier.heightIn(min = 48.dp), shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = fond ?: p.bouton, contentColor = p.surBouton),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
    ) { Text(texte, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center) }
}

@Composable
fun BoutonLigne(texte: String, modifier: Modifier = Modifier, actif: Boolean = true, couleur: Color? = null, onClick: () -> Unit) {
    val p = Charte.p
    val c = couleur ?: p.bleuFonce
    OutlinedButton(
        onClick = onClick, enabled = actif, modifier = modifier.heightIn(min = 48.dp), shape = CircleShape,
        border = BorderStroke(1.5.dp, if (actif) c else p.trait),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = c),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    ) { Text(texte, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center) }
}

@Composable
fun BoutonDiscret(texte: String, modifier: Modifier = Modifier, actif: Boolean = true, couleur: Color? = null, onClick: () -> Unit) {
    TextButton(onClick = onClick, enabled = actif, modifier = modifier.heightIn(min = 48.dp), shape = CircleShape,
        colors = ButtonDefaults.textButtonColors(contentColor = couleur ?: Charte.p.texte)) {
        Text(texte, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun Libelle(texte: String, modifier: Modifier = Modifier, couleur: Color? = null) {
    Text(texte.uppercase(), modifier = modifier, style = MaterialTheme.typography.labelSmall, color = couleur ?: Charte.p.gravier)
}

@Composable
fun Puce(texte: String, couleur: Color, fond: Color, point: Boolean = true) {
    Row(
        Modifier.clip(CircleShape).background(fond).padding(horizontal = 11.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (point) { Box(Modifier.size(7.dp).clip(CircleShape).background(couleur)); Spacer(Modifier.width(6.dp)) }
        Text(texte, color = couleur, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun PuceUrgence(u: String) {
    val p = Charte.p
    when (u) {
        "haute" -> Puce("Haute", p.rouge, p.rougePale)
        "elevee" -> Puce("Élevée", p.orange, p.orangePale)
        "normale" -> Puce("Normale", p.bleuFonce, p.bleuPale)
        else -> Puce("Info", p.gravier, p.trait.copy(alpha = 0.5f))
    }
}

@Composable
fun PastilleRouge(n: Int, modifier: Modifier = Modifier) {
    if (n <= 0) return
    Box(modifier.size(24.dp).clip(CircleShape).background(Charte.p.rouge), contentAlignment = Alignment.Center) {
        Text(if (n > 9) "9+" else "$n", color = Color.White, fontSize = with(LocalDensity.current) { 12.dp.toSp() }, lineHeight = with(LocalDensity.current) { 14.dp.toSp() },
            fontWeight = FontWeight.Bold, fontFamily = Montserrat)
    }
}

@Composable
fun Conseil(titre: String, texte: String) {
    val p = Charte.p
    Column(Modifier.fillMaxWidth().clip(RayonBloc).background(p.conseil).padding(16.dp)) {
        Libelle(titre, couleur = p.surConseil)
        Spacer(Modifier.height(6.dp))
        Text(texte, style = MaterialTheme.typography.bodyLarge, color = p.surConseil)
    }
}

@Composable
fun Note(texte: String, ton: String = "info") {
    val p = Charte.p
    val (c, f) = when (ton) { "warn" -> p.orange to p.orangePale; "bad" -> p.rouge to p.rougePale; "good" -> p.vert to p.vertPale; else -> p.bleuFonce to p.bleuPale }
    Text(texte, style = MaterialTheme.typography.bodyMedium, color = c,
        modifier = Modifier.fillMaxWidth().clip(RayonBloc).background(f).padding(horizontal = 14.dp, vertical = 12.dp))
}

@Composable
fun Rond(texte: String, couleur: Color, taille: Dp = 44.dp, plein: Boolean = true) {
    Box(
        Modifier.size(taille).clip(CircleShape).background(if (plein) couleur else Color.Transparent)
            .border(if (plein) 0.dp else 1.5.dp, couleur, CircleShape),
        contentAlignment = Alignment.Center,
    ) { Text(texte, color = if (plein) Color.White else couleur, fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = (taille.value * 0.38f).sp) }
}

@Composable
fun Chargement() {
    Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = Charte.p.bleu, strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
    }
}

@Composable
fun TitrePage(titre: String, sous: String? = null) {
    Column(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(titre, style = MaterialTheme.typography.headlineLarge)
        if (!sous.isNullOrBlank()) Text(sous, style = MaterialTheme.typography.bodyMedium, color = Charte.p.gravier)
    }
}

@Composable
fun EnteteSection(titre: String, compte: String? = null, lien: String? = null, onLien: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(titre, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        if (compte != null) Text(compte, style = MaterialTheme.typography.labelMedium, color = Charte.p.gravier)
        if (lien != null && onLien != null) Text(lien, style = MaterialTheme.typography.labelMedium, color = Charte.p.bleu,
            modifier = Modifier.clip(CircleShape).clickable(onClick = onLien).padding(horizontal = 8.dp, vertical = 10.dp))
    }
}

@Composable
fun SigneAvis(verdict: String, taille: Dp = 28.dp) {
    val p = Charte.p
    val (c, f, nom) = when (verdict) {
        "pour" -> Triple(p.vert, p.vertPale, "D'accord")
        "mitige" -> Triple(p.orange, p.orangePale, "Mitigé")
        "contre" -> Triple(p.rouge, p.rougePale, "Contre")
        "neutre" -> Triple(p.gravier, p.trait.copy(alpha = 0.5f), "Sans avis")
        else -> return
    }
    Box(Modifier.size(taille).clip(CircleShape).background(f), contentAlignment = Alignment.Center) {
        val icone = Modifier.size(taille * 0.6f)
        when (verdict) {
            "pour" -> Icon(Icons.Filled.Check, nom, tint = c, modifier = icone)
            "mitige" -> Icon(Icons.Filled.ThumbUp, nom, tint = c, modifier = icone.rotate(-90f))
            "contre" -> Icon(Icons.Filled.ThumbUp, nom, tint = c, modifier = icone.rotate(180f))
            else -> Text("–", color = c, fontFamily = Montserrat, fontWeight = FontWeight.Bold)
        }
    }
}
