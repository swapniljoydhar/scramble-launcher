package com.scramble.launcher.data.prefs

import android.content.Context
import com.scramble.launcher.domain.model.HomeFolder
import org.json.JSONArray
import org.json.JSONObject

class HomeFolderStore(context: Context) {
    private val preferences = context.getSharedPreferences("home_folders", Context.MODE_PRIVATE)

    fun load(): List<HomeFolder> = runCatching {
        val array = JSONArray(preferences.getString(KEY_FOLDERS, "[]"))
        (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            HomeFolder(
                id = item.optString("id"),
                name = item.optString("name", "Folder"),
                packageNames = item.optJSONArray("packages").toStringList(),
                page = item.optInt("page", 1),
                row = item.optInt("row"),
                col = item.optInt("col")
            ).takeIf { it.id.isNotBlank() && it.packageNames.isNotEmpty() }
        }
    }.getOrDefault(emptyList())

    fun save(folders: List<HomeFolder>) {
        val array = JSONArray()
        folders.forEach { folder ->
            array.put(JSONObject().apply {
                put("id", folder.id)
                put("name", folder.name)
                put("packages", JSONArray(folder.packageNames))
                put("page", folder.page)
                put("row", folder.row)
                put("col", folder.col)
            })
        }
        preferences.edit().putString(KEY_FOLDERS, array.toString()).apply()
    }

    private fun JSONArray?.toStringList(): List<String> = this?.let { array ->
        (0 until array.length()).mapNotNull { array.optString(it).takeIf(String::isNotBlank) }
    }.orEmpty()

    private companion object {
        const val KEY_FOLDERS = "folders"
    }
}
