package com.scramble.launcher.domain.model

/** Picks familiar system essentials for the first dock, without assuming every OEM ships them. */
object DefaultDockApps {
    fun select(apps: List<AppInfo>): List<String> {
        val selected = linkedSetOf<String>()

        fun addFirst(match: (AppInfo) -> Boolean) {
            apps.firstOrNull { it.packageName !in selected && match(it) }
                ?.let { selected += it.packageName }
        }

        addFirst { it.label.equals("Phone", ignoreCase = true) ||
            it.packageName.contains("dialer", ignoreCase = true) }
        addFirst { it.label.equals("Messages", ignoreCase = true) ||
            it.packageName.contains("messaging", ignoreCase = true) ||
            it.packageName.contains(".mms", ignoreCase = true) }
        addFirst { it.label.equals("Camera", ignoreCase = true) ||
            it.packageName.contains("camera", ignoreCase = true) }
        addFirst { it.label.equals("Gallery", ignoreCase = true) ||
            it.label.equals("Photos", ignoreCase = true) ||
            it.packageName.contains("gallery", ignoreCase = true) }

        return selected.toList()
    }
}
