package com.scramble.launcher.service

/** Pure notification grouping rules, separated for deterministic JVM tests. */
internal object DigestNotificationPolicy {
    fun isStale(
        groupKey: String?,
        digestGroup: String,
        notificationId: Int,
        summaryId: Int,
        notificationTag: String?,
        activeTags: Set<String>
    ): Boolean = groupKey == "com.scramble.launcher:$digestGroup" &&
        notificationId != summaryId && notificationTag !in activeTags
}
