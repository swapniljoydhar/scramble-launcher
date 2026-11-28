package com.scramble.launcher.data.icons

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.util.concurrent.ConcurrentHashMap

data class IconPackInfo(val packageName: String, val label: String)

/** Minimal ADW-compatible icon pack reader with system-icon fallback at the call site. */
class IconPackManager private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val packageManager = appContext.packageManager
    private val mappingCache = ConcurrentHashMap<String, Map<String, Int>>()

    @Suppress("DEPRECATION")
    fun installedPacks(): List<IconPackInfo> {
        val packs = linkedMapOf<String, IconPackInfo>()
        THEME_ACTIONS.forEach { action ->
            val intent = Intent(action)
            packageManager.queryIntentActivities(intent, 0).forEach { resolved ->
                val packageName = resolved.activityInfo?.packageName ?: return@forEach
                val label = runCatching { resolved.loadLabel(packageManager).toString() }
                    .getOrDefault(packageName)
                packs.putIfAbsent(packageName, IconPackInfo(packageName, label))
            }
        }
        return packs.values
            .filter { mappingsFor(it.packageName).isNotEmpty() }
            .sortedBy { it.label.lowercase() }
    }

    fun loadIcon(packPackage: String, appPackage: String, componentName: String?): Bitmap? =
        runCatching {
            val mappings = mappingsFor(packPackage)
            val resourceId = componentName?.let(::normalizeIconPackComponent)?.let(mappings::get)
                ?: mappings.entries.firstOrNull { it.key.startsWith("$appPackage/") }?.value
                ?: return null
            val resources = packageManager.getResourcesForApplication(packPackage)
            val drawable = resources.getDrawable(resourceId, appContext.theme)
            val intrinsic = maxOf(drawable.intrinsicWidth, drawable.intrinsicHeight)
            val edge = intrinsic.coerceIn(96, 512)
            Bitmap.createBitmap(edge, edge, Bitmap.Config.ARGB_8888).also { bitmap ->
                drawable.setBounds(0, 0, edge, edge)
                drawable.draw(Canvas(bitmap))
            }
        }.getOrNull()

    private fun readMappings(packageName: String): Map<String, Int> = runCatching {
        val resources = packageManager.getResourcesForApplication(packageName)
        val appFilterId = resources.getIdentifier("appfilter", "xml", packageName)
        val rawFilterId = resources.getIdentifier("appfilter", "raw", packageName)
        val mappings = linkedMapOf<String, Int>()
        if (appFilterId != 0) {
            resources.getXml(appFilterId).use { parser -> parseMappings(parser, packageName, resources, mappings) }
        } else if (rawFilterId != 0) {
            resources.openRawResource(rawFilterId).use { input ->
                val parser = Xml.newPullParser().apply {
                    setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false)
                    setInput(input, "UTF-8")
                }
                parseMappings(parser, packageName, resources, mappings)
            }
        } else {
            appContext.createPackageContext(packageName, 0).assets.open("appfilter.xml").use { input ->
                val parser = Xml.newPullParser().apply {
                    setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false)
                    setInput(input, "UTF-8")
                }
                parseMappings(parser, packageName, resources, mappings)
            }
        }
        mappings
    }.getOrDefault(emptyMap())

    private fun mappingsFor(packageName: String): Map<String, Int> =
        mappingCache[packageName] ?: synchronized(mappingCache) {
            mappingCache[packageName] ?: readMappings(packageName).also {
                mappingCache[packageName] = it
            }
        }

    private fun parseMappings(
        parser: XmlPullParser,
        packageName: String,
        resources: android.content.res.Resources,
        mappings: MutableMap<String, Int>
    ) {
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType != XmlPullParser.START_TAG || parser.name != "item") continue
            val component = normalizeIconPackComponent(parser.getAttributeValue(null, "component")) ?: continue
            val drawableName = parser.getAttributeValue(null, "drawable")
                ?.substringAfter("drawable/", parser.getAttributeValue(null, "drawable"))
                ?.removePrefix("@") ?: continue
            val drawableId = resources.getIdentifier(drawableName, "drawable", packageName)
            if (drawableId != 0) mappings[component] = drawableId
        }
    }

    companion object {
        private val THEME_ACTIONS = listOf(
            "org.adw.launcher.THEMES",
            "org.adw.ActivityStarter.THEMES",
            "com.novalauncher.THEME",
            "com.teslacoilsw.launcher.THEME",
            "com.anddoes.launcher.THEME",
            "com.gau.go.launcherex.theme",
            "com.dlto.atom.launcher.THEME",
            "org.adw.launcher.THEME"
        )

        @Volatile private var instance: IconPackManager? = null

        fun getInstance(context: Context): IconPackManager = instance ?: synchronized(this) {
            instance ?: IconPackManager(context).also { instance = it }
        }
    }
}

internal fun normalizeIconPackComponent(rawValue: String?): String? {
    val value = rawValue?.removePrefix("ComponentInfo{")?.removeSuffix("}") ?: return null
    val packageName = value.substringBefore('/', missingDelimiterValue = "")
    val rawClass = value.substringAfter('/', missingDelimiterValue = "")
    if (packageName.isBlank() || rawClass.isBlank()) return null
    val className = when {
        rawClass.startsWith('.') -> packageName + rawClass
        '.' !in rawClass -> "$packageName.$rawClass"
        else -> rawClass
    }
    return "$packageName/$className"
}
