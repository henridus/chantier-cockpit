package io.github.henridus.chantier

// Background watch: every 15 minutes, notify only when a NEW urgent item shows up, never twice for the same one.

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

class Veille(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        return try {
            val d = Api(applicationContext).lire("/api/modules")
            Urgences.depuis(d).let { verifier(applicationContext, it) }
            Result.success()
        } catch (e: Exception) {
            Result.success()
        }
    }

    companion object {
        private const val CANAL = "urgences"
        private const val NOTIF = 1

        fun planifier(ctx: Context) {
            val req = PeriodicWorkRequestBuilder<Veille>(15, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(ctx).enqueueUniquePeriodicWork("veille-urgences", ExistingPeriodicWorkPolicy.KEEP, req)
        }

        fun canal(ctx: Context) {
            if (Build.VERSION.SDK_INT >= 26) {
                val c = NotificationChannel(CANAL, "Urgences", NotificationManager.IMPORTANCE_HIGH)
                c.description = "Seulement ce qui est urgent et attend ton clic"
                ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(c)
            }
        }

        fun verifier(ctx: Context, u: Urgences) {
            val prefs = ctx.getSharedPreferences("app", Context.MODE_PRIVATE)
            val signature = u.lignes.joinToString("|") { it.id + ":" + it.ids.sorted().joinToString(",") }
            val deja = prefs.getString("notifie", "") ?: ""
            val nm = NotificationManagerCompat.from(ctx)
            if (u.total == 0) {
                nm.cancel(NOTIF); prefs.edit().putString("notifie", "").apply(); return
            }
            val nouvelles = signature.split("|").toSet() - deja.split("|").toSet()
            if (nouvelles.isEmpty() || nouvelles == setOf("")) return
            prefs.edit().putString("notifie", signature).apply()
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
            canal(ctx)
            val ouvrir = PendingIntent.getActivity(
                ctx, 0, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val titre = if (u.total == 1) "1 chose urgente" else "${u.total} choses urgentes"
            val n = NotificationCompat.Builder(ctx, CANAL)
                .setSmallIcon(R.drawable.ic_notif)
                .setColor(0xFFC0392B.toInt())
                .setContentTitle(titre)
                .setContentText(u.lignes.joinToString(" · ") { it.texte })
                .setStyle(NotificationCompat.BigTextStyle().bigText(u.lignes.joinToString("\n") { "• " + it.texte }))
                .setNumber(u.total)
                .setContentIntent(ouvrir)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()
            try { nm.notify(NOTIF, n) } catch (e: SecurityException) { }
        }
    }
}

data class LigneUrgente(val id: String, val nom: String, val n: Int, val texte: String, val ids: List<String>)

data class Urgences(val lignes: List<LigneUrgente>, val attente: Map<String, String>) {
    val total get() = lignes.sumOf { it.n }
    fun de(module: String) = lignes.firstOrNull { it.id == module }

    companion object {
        fun depuis(d: org.json.JSONObject): Urgences {
            val mods = d.liste("modules")
            val lignes = mods.mapNotNull { m ->
                val u = m.obj("urgent") ?: return@mapNotNull null
                val n = u.optInt("n", 0)
                if (n <= 0) null else LigneUrgente(m.txt("id"), m.txt("nom"), n, u.txt("texte"), u.textes("ids"))
            }
            val att = mods.mapNotNull { m -> m.obj("attente")?.takeIf { it.optInt("n", 0) > 0 }?.let { m.txt("id") to it.txt("texte") } }.toMap()
            return Urgences(lignes, att)
        }
    }
}
