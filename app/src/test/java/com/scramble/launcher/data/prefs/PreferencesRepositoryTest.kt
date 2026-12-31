package com.scramble.launcher.data.prefs

import android.content.SharedPreferences
import com.scramble.launcher.domain.model.Anchor
import com.scramble.launcher.domain.model.AppDial
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class PreferencesRepositoryTest {
    @Test
    fun writesTypedJsonPreferencesWithoutThrowing() = runBlocking {
        val storage = MemorySharedPreferences()
        val repository = PreferencesRepository(storage)

        val anchors = listOf(Anchor("com.android.dialer", 0), Anchor("com.android.camera", 1))
        repository.setAnchors(anchors)
        repository.setDockApps(listOf("com.android.dialer", "com.android.camera"))
        repository.setDial("com.google.android.youtube", AppDial.ASK)
        repository.setQuietOptInPackages(setOf("com.google.android.youtube"))

        assertEquals(anchors, repository.anchors.first())
        assertEquals(listOf("com.android.dialer", "com.android.camera"), repository.dockApps.first())
        assertEquals(AppDial.ASK, repository.dials.first()["com.google.android.youtube"])
        assertEquals(setOf("com.google.android.youtube"), repository.quietOptInPackages.first())
    }
}

private class MemorySharedPreferences : SharedPreferences {
    private val values = mutableMapOf<String, Any>()

    override fun getAll(): MutableMap<String, *> = values.toMutableMap()
    override fun getString(key: String, defValue: String?): String? = values[key] as? String ?: defValue
    override fun getStringSet(key: String, defValues: MutableSet<String>?): MutableSet<String>? =
        (values[key] as? Set<*>)?.filterIsInstance<String>()?.toMutableSet() ?: defValues
    override fun getInt(key: String, defValue: Int): Int = values[key] as? Int ?: defValue
    override fun getLong(key: String, defValue: Long): Long = values[key] as? Long ?: defValue
    override fun getFloat(key: String, defValue: Float): Float = values[key] as? Float ?: defValue
    override fun getBoolean(key: String, defValue: Boolean): Boolean = values[key] as? Boolean ?: defValue
    override fun contains(key: String): Boolean = values.containsKey(key)
    override fun edit(): SharedPreferences.Editor = MemoryEditor()
    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) = Unit
    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) = Unit

    private inner class MemoryEditor : SharedPreferences.Editor {
        private val updates = mutableMapOf<String, Any>()
        private val removals = mutableSetOf<String>()
        private var clear = false

        override fun putString(key: String, value: String?): SharedPreferences.Editor = put(key, value)
        override fun putStringSet(key: String, values: MutableSet<String>?): SharedPreferences.Editor = put(key, values?.toSet())
        override fun putInt(key: String, value: Int): SharedPreferences.Editor = put(key, value)
        override fun putLong(key: String, value: Long): SharedPreferences.Editor = put(key, value)
        override fun putFloat(key: String, value: Float): SharedPreferences.Editor = put(key, value)
        override fun putBoolean(key: String, value: Boolean): SharedPreferences.Editor = put(key, value)
        override fun remove(key: String): SharedPreferences.Editor = apply { removals += key; updates.remove(key) }
        override fun clear(): SharedPreferences.Editor = apply { clear = true; updates.clear(); removals.clear() }
        override fun commit(): Boolean = applyChanges().let { true }
        override fun apply() { applyChanges() }

        private fun put(key: String, value: Any?): SharedPreferences.Editor = apply {
            if (value == null) remove(key) else { removals.remove(key); updates[key] = value }
        }

        private fun applyChanges() {
            if (clear) values.clear()
            removals.forEach(values::remove)
            values.putAll(updates)
        }
    }
}
