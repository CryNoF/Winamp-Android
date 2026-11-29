package cl.winampyt

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.res.Configuration
import android.graphics.drawable.Icon
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONArray
import org.json.JSONObject
import android.os.Build
import android.util.Rational
import android.webkit.JavascriptInterface
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import java.lang.ref.WeakReference

class MainActivity : Activity() {

    companion object {
        var instance: MainActivity? = null
        private const val REQ_PICK = 42
    }

    private lateinit var web: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        instance = this

        web = WebView(this)
        setContentView(web)
        web.setBackgroundColor(0xFF111118.toInt())
        with(web.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            allowFileAccess = false
            allowContentAccess = false
            textZoom = 100
        }
        CookieManager.getInstance().setAcceptCookie(true)
        web.webChromeClient = WebChromeClient()
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val u = request.url
                if (u.host == "127.0.0.1") return false
                try { startActivity(Intent(Intent.ACTION_VIEW, u)) } catch (_: Exception) {}
                return true
            }
        }
        web.addJavascriptInterface(AndroidApp(), "AndroidApp")
        Bridge.web = WeakReference(web)

        // El servidor tiene que estar listo antes de cargar la página.
        val server = ServerHolder.start(this)
        startForegroundService(Intent(this, PlayerService::class.java))
        web.loadUrl("http://127.0.0.1:${server.listeningPort}/?k=${ServerHolder.token}")

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
    }

    /** Lo que llama el botón "minimizar" de la página. */
    inner class AndroidApp {
        @JavascriptInterface
        fun minimize() {
            runOnUiThread { this@MainActivity.minimize() }
        }

        @JavascriptInterface
        fun pickFiles() {
            runOnUiThread { this@MainActivity.pickFiles() }
        }
    }

    /** Botón 📁: abre el explorador de archivos para elegir canciones del teléfono. */
    private fun pickFiles() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "audio/*"
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        try {
            startActivityForResult(i, REQ_PICK)
        } catch (_: Exception) {
            web.evaluateJavascript("alert('No se pudo abrir el explorador de archivos')", null)
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQ_PICK || resultCode != RESULT_OK || data == null) return
        val uris = ArrayList<Uri>()
        data.clipData?.let { c -> for (k in 0 until c.itemCount) uris.add(c.getItemAt(k).uri) }
        if (uris.isEmpty()) data.data?.let { uris.add(it) }
        if (uris.isEmpty()) return
        Thread {
            val arr = JSONArray()
            for (u in uris) {
                try {
                    try {
                        contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    } catch (_: Exception) {
                    }
                    val id = LocalLibrary.idFor(u)
                    LocalLibrary.put(id, u, contentResolver.getType(u) ?: "audio/mpeg")
                    var name = ""
                    contentResolver.query(u, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                        if (c.moveToFirst()) name = c.getString(0) ?: ""
                    }
                    var title = ""
                    var artist = ""
                    var dur = 0L
                    val mmr = MediaMetadataRetriever()
                    try {
                        mmr.setDataSource(this, u)
                        title = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE) ?: ""
                        artist = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST) ?: ""
                        dur = (mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L) / 1000
                    } catch (_: Exception) {
                    } finally {
                        try { mmr.release() } catch (_: Exception) {}
                    }
                    if (title.isBlank()) title = name.substringBeforeLast('.').ifBlank { "Canción local" }
                    arr.put(JSONObject().put("id", id).put("title", title).put("ch", artist).put("dur", dur))
                } catch (_: Exception) {
                }
            }
            runOnUiThread {
                web.evaluateJavascript("window.__wy.addSongs(${arr})", null)
            }
        }.start()
    }

    private fun pipAction(act: String, icon: Int, title: String): RemoteAction {
        val pi = PendingIntent.getService(
            this, act.hashCode(), Intent(this, PlayerService::class.java).setAction(act),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return RemoteAction(Icon.createWithResource(this, icon), title, title, pi)
    }

    private fun pipParams(playing: Boolean): PictureInPictureParams =
        PictureInPictureParams.Builder()
            .setAspectRatio(Rational(2, 1))
            .setActions(
                listOf(
                    pipAction(PlayerService.ACT_PREV, android.R.drawable.ic_media_previous, "Anterior"),
                    pipAction(
                        PlayerService.ACT_TOGGLE,
                        if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                        if (playing) "Pausa" else "Play"
                    ),
                    pipAction(PlayerService.ACT_NEXT, android.R.drawable.ic_media_next, "Siguiente")
                )
            )
            .build()

    /** Minimizar = mini reproductor flotante (imagen en imagen). Si el teléfono no lo permite, va al fondo. */
    fun minimize() {
        if (packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) {
            try {
                enterPictureInPictureMode(pipParams(WinampWidget.playing))
                return
            } catch (_: Exception) {
            }
        }
        moveTaskToBack(true)
    }

    /** El servicio lo llama cuando cambia play/pausa, para actualizar los botones de la ventana flotante. */
    fun updatePip(playing: Boolean) {
        if (isInPictureInPictureMode) {
            try { setPictureInPictureParams(pipParams(playing)) } catch (_: Exception) {}
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        web.evaluateJavascript("document.body.classList.toggle('pip',$isInPictureInPictureMode)", null)
    }

    // Atrás = mandar la app al fondo; la música sigue sonando. Para cerrar: botón "Cerrar" de la notificación.
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        moveTaskToBack(true)
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        if (isFinishing) {
            stopService(Intent(this, PlayerService::class.java))
            ServerHolder.stop()
            Bridge.web = null
            web.destroy()
        }
        super.onDestroy()
    }
}
