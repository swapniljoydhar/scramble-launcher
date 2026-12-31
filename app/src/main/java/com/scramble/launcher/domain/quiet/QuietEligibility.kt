package com.scramble.launcher.domain.quiet

import com.scramble.launcher.domain.model.AppDial
import com.scramble.launcher.domain.model.AppInfo

/**
 * One source of truth for which apps may hold notifications while Quiet Mode is on.
 *
 * Held apps are the deliberate-friction set: apps the user gated (Ask or Maze) that are
 * not messaging apps. This object is pure so the policy is unit-testable; the notification
 * listener re-checks it at hold time (never trusting a stale opt-in list), and Settings
 * shows exactly this set.
 */
object QuietEligibility {

    /** Messaging apps are unreachable while gated — friction must never hide real people. */
    fun isMessagingApp(app: AppInfo): Boolean {
        val label = app.label.lowercase()
        val pkg = app.packageName.lowercase()
        return label.contains("message") ||
            label.contains("sms") ||
            label.contains("mms") ||
            label.contains("chat") ||
            pkg.contains("message") ||
            pkg.contains("sms") ||
            pkg.contains("mms") ||
            pkg.contains("whatsapp") ||
            pkg.contains("telegram") ||
            pkg.contains("signal")
    }

    /** An app may be opted into held notifications only while it is gated and non-conversational. */
    fun isQuietEligible(app: AppInfo): Boolean =
        (app.frictionDial == AppDial.ASK || app.frictionDial == AppDial.MAZE) && !isMessagingApp(app)

    /**
     * Drop opt-ins that no longer qualify: the app was uninstalled, or its dial was moved
     * back to Move/Anchor since the opt-in. Returns a new set — never mutates in place.
     */
    fun pruneIneligible(optIn: Set<String>, apps: List<AppInfo>): Set<String> {
        val eligible = apps.filter(::isQuietEligible).mapTo(HashSet()) { it.packageName }
        return optIn.filterTo(LinkedHashSet()) { it in eligible }
    }
}
