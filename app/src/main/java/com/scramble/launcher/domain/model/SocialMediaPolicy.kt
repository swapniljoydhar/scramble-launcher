package com.scramble.launcher.domain.model

/** Social feeds can skip the pause only after a short, explicit pin confirmation. */
object SocialMediaPolicy {
    private val socialPackageMarkers = listOf(
        "com.facebook.katana",
        "com.instagram.android",
        "com.twitter.android",
        "com.zhiliaoapp.musically",
        "com.snapchat.android",
        "com.reddit.frontpage",
        "com.threads",
        "com.pinterest",
        "com.linkedin.android",
        "com.google.android.youtube"
    )

    fun requiresPinConfirmation(app: AppInfo): Boolean =
        socialPackageMarkers.any { app.packageName.contains(it, ignoreCase = true) }
}
