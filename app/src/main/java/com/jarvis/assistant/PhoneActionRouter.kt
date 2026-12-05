package com.jarvis.assistant

import android.content.Context
import android.content.Intent
import android.provider.Settings
import java.util.Locale

/**
 * Handles a small, explicit set of safe Android navigation commands.
 * It opens system settings or launches an installed app; it does not change
 * protected device settings or perform purchases/deletions.
 */
class PhoneActionRouter(private val context: Context) {
    fun execute(rawCommand: String): String? {
        val command = rawCommand.trim().lowercase(Locale.ROOT)
        if (!looksLikeAction(command)) return null

        val settingsTarget = when {
            containsAny(command, "wifi", "wi-fi", "वाइफाइ", "वाईफाई", "internet", "इंटरनेट") ->
                Settings.ACTION_WIFI_SETTINGS
            containsAny(command, "bluetooth", "ब्लूटूथ") ->
                Settings.ACTION_BLUETOOTH_SETTINGS
            containsAny(command, "display", "brightness", "screen setting", "डिस्प्ले", "ब्राइटनेस") ->
                Settings.ACTION_DISPLAY_SETTINGS
            containsAny(command, "sound", "volume setting", "आवाज सेटिंग", "साउंड") ->
                Settings.ACTION_SOUND_SETTINGS
            containsAny(command, "battery", "बैटरी") ->
                Settings.ACTION_BATTERY_SAVER_SETTINGS
            containsAny(command, "location setting", "लोकेशन सेटिंग") ->
                Settings.ACTION_LOCATION_SOURCE_SETTINGS
            containsAny(command, "settings", "setting", "सेटिंग") ->
                Settings.ACTION_SETTINGS
            else -> null
        }

        if (settingsTarget != null) {
            return try {
                context.startActivity(Intent(settingsTarget).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                "Android settings open kar diye."
            } catch (_: Exception) {
                "Is setting ka page is device par available nahi hai."
            }
        }

        val appName = extractAppName(command) ?: return null
        val launchIntent = findLaunchIntent(appName) ?: return "Installed apps mein '$appName' nahi mila."
        return try {
            context.startActivity(launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            "'$appName' open kar diya."
        } catch (_: Exception) {
            "'$appName' open nahi ho paya."
        }
    }

    private fun looksLikeAction(command: String): Boolean =
        containsAny(command, "open", "launch", "start", "kholo", "khol", "chalao", "शुरू करो", "खोलो", "खोल दो")

    private fun extractAppName(command: String): String? {
        val cleaned = command
            .replace(Regex("^(please\\s+)?(open|launch|start)\\s+"), "")
            .replace(Regex("^(jarvis\\s+)?(kholo|khol do|khol|chalao)\\s*"), "")
            .replace(Regex("\\s+(please|now|app|application|kholo|khol do|khol|chalao|open)$"), "")
            .replace(Regex("^(मुझे\\s+)?"), "")
            .replace(Regex("\\s+(खोलो|खोल दो|शुरू करो)$"), "")
            .trim()
        return cleaned.takeIf { it.isNotBlank() && it.length <= 60 }
    }

    private fun findLaunchIntent(requestedName: String): Intent? {
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val matches = context.packageManager.queryIntentActivities(launcher, 0)
        val normalized = requestedName.lowercase(Locale.ROOT).replace(Regex("[^\\p{L}\\p{N}]"), "")
        val match = matches.firstOrNull { info ->
            val label = info.loadLabel(context.packageManager).toString()
                .lowercase(Locale.ROOT).replace(Regex("[^\\p{L}\\p{N}]"), "")
            label == normalized || label.contains(normalized) || normalized.contains(label)
        } ?: return null
        return context.packageManager.getLaunchIntentForPackage(match.activityInfo.packageName)
    }

    private fun containsAny(value: String, vararg terms: String): Boolean =
        terms.any { value.contains(it) }
}
