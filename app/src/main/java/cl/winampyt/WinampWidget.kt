package cl.winampyt

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.SizeF
import android.widget.RemoteViews
import android.widget.Toast

/** Widget de pantalla de inicio: título + anterior / play-pausa / siguiente. */
class WinampWidget : AppWidgetProvider() {

    companion object {
        private const val A_PREV = "cl.winampyt.W_PREV"
        private const val A_TOGGLE = "cl.winampyt.W_TOGGLE"
        private const val A_NEXT = "cl.winampyt.W_NEXT"

        @Volatile var title = "WinampYT"
        @Volatile var playing = false

        fun refresh(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, WinampWidget::class.java))
            if (ids.isNotEmpty()) mgr.updateAppWidget(ids, build(ctx))
        }

        private fun pi(ctx: Context, act: String): PendingIntent =
            PendingIntent.getBroadcast(
                ctx, act.hashCode(), Intent(ctx, WinampWidget::class.java).setAction(act),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

        private fun fill(ctx: Context, v: RemoteViews) {
            v.setTextViewText(R.id.w_title, title)
            v.setImageViewResource(
                R.id.w_toggle,
                if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
            )
            v.setOnClickPendingIntent(R.id.w_prev, pi(ctx, A_PREV))
            v.setOnClickPendingIntent(R.id.w_toggle, pi(ctx, A_TOGGLE))
            v.setOnClickPendingIntent(R.id.w_next, pi(ctx, A_NEXT))
            v.setOnClickPendingIntent(
                R.id.w_title,
                PendingIntent.getActivity(
                    ctx, 0, Intent(ctx, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            )
        }

        private fun make(ctx: Context, layout: Int): RemoteViews =
            RemoteViews(ctx.packageName, layout).also { fill(ctx, it) }

        /** Android 12+: el widget cambia de formato según el tamaño. Antes: un solo formato. */
        private fun build(ctx: Context): RemoteViews =
            if (Build.VERSION.SDK_INT >= 31) {
                RemoteViews(
                    mapOf(
                        SizeF(110f, 40f) to make(ctx, R.layout.widget_player_mini),
                        SizeF(230f, 40f) to make(ctx, R.layout.widget_player)
                    )
                )
            } else {
                make(ctx, R.layout.widget_player)
            }
    }

    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        mgr.updateAppWidget(ids, build(ctx))
    }

    override fun onReceive(ctx: Context, intent: Intent) {
        super.onReceive(ctx, intent)
        val act = when (intent.action) {
            A_PREV -> PlayerService.ACT_PREV
            A_TOGGLE -> PlayerService.ACT_TOGGLE
            A_NEXT -> PlayerService.ACT_NEXT
            else -> return
        }
        if (Bridge.web?.get() == null) {
            Toast.makeText(ctx, "Abre WinampYT primero", Toast.LENGTH_SHORT).show()
            return
        }
        ctx.startService(Intent(ctx, PlayerService::class.java).setAction(act))
    }
}
