package io.github.mobilforexe.engine

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/** Keeps imported executables (a private copy of each file plus a JSON index) in app storage. */
class LibraryStore(context: Context) {
    private val ctx = context.applicationContext
    private val dir = File(ctx.filesDir, "library").apply { mkdirs() }
    private val index = File(dir, "index.json")

    fun load(): List<ExeEntry> = runCatching {
        val arr = JSONArray(index.readText())
        (0 until arr.length()).map { arr.getJSONObject(it).toEntry() }
    }.getOrDefault(emptyList())

    fun save(entries: List<ExeEntry>) {
        index.writeText(JSONArray(entries.map { it.toJson() }).toString())
    }

    /** Copies the picked file into app storage and analyzes it. */
    fun import(uri: Uri): ExeEntry? {
        val name = ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        } ?: uri.lastPathSegment?.substringAfterLast('/') ?: "program.exe"
        val id = UUID.randomUUID().toString()
        val file = File(dir, "$id/$name").apply { parentFile?.mkdirs() }
        ctx.contentResolver.openInputStream(uri)?.use { input -> file.outputStream().use { input.copyTo(it) } } ?: return null
        val info = file.inputStream().use(PeAnalyzer::analyze)
        return ExeEntry(id, name, info, file.absolutePath)
    }

    fun delete(entry: ExeEntry) { File(dir, entry.id).deleteRecursively() }

    private fun ExeEntry.toJson() = JSONObject().apply {
        put("id", id); put("name", name); put("localPath", localPath); put("containerId", containerId)
        when (val i = info) {
            is PeInfo.Valid -> { put("arch", i.arch.name); put("gui", i.isGui) }
            is PeInfo.Invalid -> put("invalid", i.reason)
        }
    }

    private fun JSONObject.toEntry(): ExeEntry {
        val info = if (has("invalid")) PeInfo.Invalid(getString("invalid"))
                   else PeInfo.Valid(Arch.valueOf(getString("arch")), getBoolean("gui"))
        return ExeEntry(getString("id"), getString("name"), info, optString("localPath"), optInt("containerId"))
    }
}
