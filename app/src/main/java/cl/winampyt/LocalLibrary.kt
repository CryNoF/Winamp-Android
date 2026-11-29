package cl.winampyt

import android.content.Context
import android.net.Uri
import android.util.Base64
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/** Canciones locales que el usuario eligió con el selector de archivos (id -> uri). Se guarda en disco. */
object LocalLibrary {
    class Entry(val uri: Uri, val mime: String)

    private val map = HashMap<String, Entry>()
    private var file: File? = null

    @Synchronized
    fun init(ctx: Context) {
        if (file != null) return
        val f = File(ctx.filesDir, "local.json")
        file = f
        try {
            if (f.exists()) {
                val o = JSONObject(f.readText())
                for (k in o.keys()) {
                    val e = o.getJSONObject(k)
                    map[k] = Entry(Uri.parse(e.getString("u")), e.optString("m", "audio/mpeg"))
                }
            }
        } catch (_: Exception) {
        }
    }

    /** Id de 11 caracteres que empieza con L (los de YouTube también tienen 11), estable para el mismo archivo. */
    fun idFor(uri: Uri): String {
        val d = MessageDigest.getInstance("SHA-1").digest(uri.toString().toByteArray())
        val b = Base64.encodeToString(d, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
        return "L" + b.take(10)
    }

    @Synchronized
    fun put(id: String, uri: Uri, mime: String) {
        map[id] = Entry(uri, mime)
        val o = JSONObject()
        for ((k, v) in map) o.put(k, JSONObject().put("u", v.uri.toString()).put("m", v.mime))
        file?.writeText(o.toString())
    }

    @Synchronized
    fun get(id: String): Entry? = map[id]
}
