package com.zenvu.app.shindozk.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Armazenamento dos projetos de edição: metadados em JSON (SharedPreferences),
 * configuração de cada projeto em seu próprio arquivo de preferências e
 * miniatura em PNG no armazenamento interno do app.
 */
object ProjectStore {

    data class Project(
        var id: String = "",
        var name: String = "",
        var trackUri: String = "",
        var title: String = "",
        var artist: String = "",
        var durationMs: Long = 0L,
        var updatedAt: Long = 0L,
        var style: Int = 0,
        var aspectRatio: Int = 0
    )

    private const val PREFS = "zenvu_projects"
    private const val KEY = "list"

    fun load(ctx: Context): MutableList<Project> {
        val list = mutableListOf<Project>()
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null) ?: return list
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = o.optString("id")
                if (id.isNotEmpty()) {
                    list.add(
                        Project(
                            id = id,
                            name = o.optString("name"),
                            trackUri = o.optString("trackUri"),
                            title = o.optString("title"),
                            artist = o.optString("artist"),
                            durationMs = o.optLong("durationMs"),
                            updatedAt = o.optLong("updatedAt"),
                            style = o.optInt("style"),
                            aspectRatio = o.optInt("aspectRatio")
                        )
                    )
                }
            }
        } catch (_: Exception) {
        }
        sort(list)
        return list
    }

    fun save(ctx: Context, list: List<Project>) {
        val arr = JSONArray()
        for (p in list) {
            try {
                arr.put(
                    JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("trackUri", p.trackUri)
                        put("title", p.title)
                        put("artist", p.artist)
                        put("durationMs", p.durationMs)
                        put("updatedAt", p.updatedAt)
                        put("style", p.style)
                        put("aspectRatio", p.aspectRatio)
                    }
                )
            } catch (_: Exception) {
            }
        }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply()
    }

    fun stamp(): String = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(Date())

    fun defaultName(): String = "Zenvu_${stamp()}"

    fun create(ctx: Context, list: MutableList<Project>, defaultAspectRatio: Int = Config.RATIO_9_16): Project {
        val now = System.currentTimeMillis()
        val p = Project(
            id = "p$now${Random.nextInt(90)}",
            name = defaultName(),
            updatedAt = now,
            aspectRatio = defaultAspectRatio
        )
        list.add(0, p)
        save(ctx, list)
        return p
    }

    fun remove(ctx: Context, list: MutableList<Project>, p: Project) {
        list.removeAll { it.id == p.id }
        save(ctx, list)
        ctx.getSharedPreferences(cfgPrefs(p), Context.MODE_PRIVATE).edit().clear().apply()
        val f = thumbFile(ctx, p)
        if (f.exists()) f.delete()
        com.zenvu.app.shindozk.ai.AiChatStore.delete(ctx, p.id)
    }

    fun touch(list: MutableList<Project>, p: Project) {
        p.updatedAt = System.currentTimeMillis()
        sort(list)
    }

    fun sort(list: MutableList<Project>) {
        list.sortByDescending { it.updatedAt }
    }

    fun cfgPrefs(p: Project): String = "zenvu_cfg_${p.id}"

    fun thumbFile(ctx: Context, p: Project): File {
        val dir = File(ctx.filesDir, "thumbs")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "${p.id}.png")
    }

    fun saveThumb(ctx: Context, p: Project, bmp: Bitmap?) {
        if (bmp == null || bmp.isRecycled) return
        try {
            val w = bmp.width
            val h = bmp.height
            val scale = minOf(1f, 420f / max(w, h))
            val scaled = Bitmap.createScaledBitmap(
                bmp,
                max(2, (w * scale).roundToInt()),
                max(2, (h * scale).roundToInt()),
                true
            )
            FileOutputStream(thumbFile(ctx, p)).use { out ->
                scaled.compress(Bitmap.CompressFormat.PNG, 90, out)
            }
            if (scaled != bmp) scaled.recycle()
        } catch (_: Exception) {
        }
    }

    fun loadThumb(ctx: Context, p: Project): Bitmap? {
        val f = thumbFile(ctx, p)
        if (!f.exists()) return null
        return try {
            BitmapFactory.decodeFile(f.getAbsolutePath())
        } catch (_: Exception) {
            null
        }
    }
}
