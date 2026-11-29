package io.github.abusaeedbd.unseen.data

import android.content.Context
import android.content.pm.PackageManager
import android.os.Process
import java.util.concurrent.ConcurrentHashMap

/** Turns the Linux user id that owns a connection into a package name and a readable label. */
object AppNames {
    /**
     * Prefix for requests Android could not attribute, credited to the only app that
     * contacted the same server today. Shown as "Probably <app>".
     */
    const val PROBABLY = "probably:"

    private val packageByUid = ConcurrentHashMap<Int, String>()
    private val labelByPackage = ConcurrentHashMap<String, String>()

    /** Friendly names for well-known apps, used when they are not installed on this phone. */
    private val KNOWN = mapOf(
        "com.bKash.customerapp" to "bKash",
        "com.konasl.nagad" to "Nagad",
        "com.dbbl.mbs.apps.main" to "Rocket",
        "com.snaptube.premium" to "Snaptube",
    )

    fun packageFor(context: Context, uid: Int): String {
        if (uid < 0) return "unknown"
        return packageByUid.getOrPut(uid) {
            when (uid) {
                Process.SYSTEM_UID -> "android"
                else -> context.packageManager.getPackagesForUid(uid)?.firstOrNull() ?: "uid:$uid"
            }
        }
    }

    /** The real package behind a key, without the "probably" prefix. */
    fun realPackage(key: String): String = key.removePrefix(PROBABLY)

    fun isGuess(key: String): Boolean = key.startsWith(PROBABLY)

    fun label(context: Context, packageName: String): String = labelByPackage.getOrPut(packageName) {
        when {
            packageName.startsWith(PROBABLY) -> "Probably ${label(context, realPackage(packageName))}"
            packageName == "android" -> "Android system"
            packageName == "uid:1051" -> "Android DNS service"
            packageName == "unknown" || packageName.startsWith("uid:") -> "Unknown app"
            else -> try {
                val pm = context.packageManager
                pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
            } catch (e: PackageManager.NameNotFoundException) {
                KNOWN[packageName] ?: packageName
            }
        }
    }

    /** True when the app is installed on this phone. */
    fun isInstalled(context: Context, packageName: String): Boolean = try {
        context.packageManager.getApplicationInfo(packageName, 0)
        true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }
}
