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
                col = item.optInt("col"),
                grayscaleEnabled = if (item.has("grayscaleEnabled")) item.optBoolean("grayscaleEnabled") else null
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
                folder.grayscaleEnabled?.let { put("grayscaleEnabled", it) }
            })
        }
        preferences.edit().putString(KEY_FOLDERS, array.toString()).apply()
    }

    fun loadHiddenHomePackages(): Set<String> = runCatching {
        JSONArray(preferences.getString(KEY_HIDDEN_HOME_PACKAGES, "[]")).toStringList().toSet()
    }.getOrDefault(emptySet())

    fun saveHiddenHomePackages(packages: Set<String>) {
        preferences.edit()
            .putString(KEY_HIDDEN_HOME_PACKAGES, JSONArray(packages.sorted()).toString())
            .apply()
    }

    private fun JSONArray?.toStringList(): List<String> = this?.let { array ->
        (0 until array.length()).mapNotNull { array.optString(it).takeIf(String::isNotBlank) }
    }.orEmpty()

    private companion object {
        const val KEY_FOLDERS = "folders"
        const val KEY_HIDDEN_HOME_PACKAGES = "hidden_home_packages"
    }
}
