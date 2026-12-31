package io.github.henridus.chantier

// One icon per module. Unknown modules fall back to their first letter, so the server can add some without an app update.

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

data class Enseigne(val icone: ImageVector, val couleur: Color)

private fun dessin(nom: String, chemin: String) = ImageVector.Builder(nom, 24.dp, 24.dp, 24f, 24f)
    .addPath(addPathNodes(chemin), fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd).build()

private val Barres = dessin("Barres", "M4,12h4v8h-4z M10,4h4v16h-4z M16,8h4v12h-4z")
private val Machines = dessin("Machines", "M3,4h18v7h-18z M6,6.5h2v2h-2z M3,13h18v7h-18z M6,15.5h2v2h-2z")

@Composable
fun enseigneDe(id: String, nom: String): Enseigne? {
    val p = Charte.p
    val n = nom.lowercase()
    return when {
        "clients" in n -> Enseigne(Icons.Filled.AccountBox, Color(0xFF18232D))
        "notes" in n -> Enseigne(Icons.Filled.Share, Color(0xFF7A3FC2))
        "mails" in n -> Enseigne(Icons.Filled.Email, Color(0xFF0B7F8F))
        "équipe" in n -> Enseigne(Icons.Filled.Person, Color(0xFF9A3B6B))
        "machines" in n -> Enseigne(Machines, Color(0xFF4A5A6A))
        "agents" in n -> Enseigne(Icons.Filled.Face, Color(0xFF3F51B5))
        "décision" in n || id == "ia" -> Enseigne(Icons.Filled.CheckCircle, Color(0xFF5B4BD6))
        id == "prospection" -> Enseigne(Icons.Filled.Search, p.bleu)
        id == "pub" -> Enseigne(Icons.Filled.ThumbUp, p.orange)
        id == "gestion" -> Enseigne(Barres, p.vert)
        else -> null
    }
}
