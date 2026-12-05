package com.example.data.service

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.MediaStore
import com.example.data.model.AppCategory
import com.example.data.model.ConnectedAppInfo

data class LaunchOutcome(
    val launched: Boolean,
    val message: String,
    val usedFallbackWeb: Boolean = false
)

class AppLauncherService(private val context: Context) {

    val catalog: List<ConnectedAppInfo> = listOf(
        // Entertainment
        ConnectedAppInfo(
            id = "youtube",
            name = "YouTube",
            category = AppCategory.ENTERTAINMENT,
            packageName = "com.google.android.youtube",
            description = "Launch YouTube or search videos directly via Android Intent.",
            permissionsNote = "Uses Android ACTION_VIEW / Launch Intent (no background tracking).",
            availableActions = listOf("Open YouTube", "Search video"),
            fallbackUrl = "https://www.youtube.com"
        ),
        ConnectedAppInfo(
            id = "youtube_music",
            name = "YouTube Music",
            category = AppCategory.ENTERTAINMENT,
            packageName = "com.google.android.apps.youtube.music",
            description = "Open YouTube Music or jump to tracks and playlists.",
            permissionsNote = "Launch Intent only; does not read private playback history.",
            availableActions = listOf("Open YouTube Music", "Play/Search music"),
            fallbackUrl = "https://music.youtube.com"
        ),
        ConnectedAppInfo(
            id = "spotify",
            name = "Spotify",
            category = AppCategory.ENTERTAINMENT,
            packageName = "com.spotify.music",
            description = "Launch Spotify player or open curated music search.",
            permissionsNote = "Launch Intent / Spotify URI; no hidden data access.",
            availableActions = listOf("Open Spotify", "Search track"),
            fallbackUrl = "https://open.spotify.com"
        ),
        // Productivity
        ConnectedAppInfo(
            id = "google_calendar",
            name = "Google Calendar",
            category = AppCategory.PRODUCTIVITY,
            packageName = "com.google.android.calendar",
            description = "View schedule or compose new calendar events with pre-filled details.",
            permissionsNote = "Uses Calendar INSERT Intent so you review & save events.",
            availableActions = listOf("Open Calendar", "Create Event"),
            fallbackUrl = "https://calendar.google.com"
        ),
        ConnectedAppInfo(
            id = "clock",
            name = "Clock & Alarms",
            category = AppCategory.PRODUCTIVITY,
            packageName = "com.google.android.deskclock",
            description = "Launch Clock app or pre-fill alarms and countdown timers.",
            permissionsNote = "Uses system AlarmClock Intent.",
            availableActions = listOf("Open Clock", "Set Timer", "Set Alarm")
        ),
        ConnectedAppInfo(
            id = "notes",
            name = "Notes / Keep",
            category = AppCategory.PRODUCTIVITY,
            packageName = "com.google.android.keep",
            description = "Open Google Keep or manage notes in JARVIS Planner.",
            permissionsNote = "Zero-permission launch or cloud-synced JARVIS notes.",
            availableActions = listOf("Open Notes", "Draft Note"),
            fallbackUrl = "https://keep.google.com"
        ),
        ConnectedAppInfo(
            id = "gmail",
            name = "Gmail",
            category = AppCategory.PRODUCTIVITY,
            packageName = "com.google.android.gm",
            description = "Draft and hand off emails using secure MAILTO Intent.",
            permissionsNote = "Confirmation required before opening email composer.",
            availableActions = listOf("Open Gmail", "Draft Email"),
            sensitiveConfirmation = true,
            fallbackUrl = "https://mail.google.com"
        ),
        ConnectedAppInfo(
            id = "google_drive",
            name = "Google Drive",
            category = AppCategory.PRODUCTIVITY,
            packageName = "com.google.android.apps.docs",
            description = "Open Google Drive or pick documents via Android Storage Access.",
            permissionsNote = "Uses system document picker / launch Intent.",
            availableActions = listOf("Open Drive"),
            fallbackUrl = "https://drive.google.com"
        ),
        ConnectedAppInfo(
            id = "canva",
            name = "Canva",
            category = AppCategory.PRODUCTIVITY,
            packageName = "com.canva.editor",
            description = "Open Canva design editor or web workspace.",
            permissionsNote = "Launch Intent / HTTPS link only.",
            availableActions = listOf("Open Canva"),
            fallbackUrl = "https://www.canva.com"
        ),
        ConnectedAppInfo(
            id = "github",
            name = "GitHub",
            category = AppCategory.PRODUCTIVITY,
            packageName = "com.github.android",
            description = "Open GitHub repositories, gists, or mobile client.",
            permissionsNote = "Launch Intent / HTTPS web link.",
            availableActions = listOf("Open GitHub"),
            fallbackUrl = "https://github.com"
        ),
        // Communication
        ConnectedAppInfo(
            id = "messages",
            name = "Messaging",
            category = AppCategory.COMMUNICATION,
            packageName = null,
            description = "Prepare SMS/MMS drafts via Android SENDTO Intent.",
            permissionsNote = "Always asks confirmation before opening SMS composer.",
            availableActions = listOf("Compose Message"),
            sensitiveConfirmation = true
        ),
        ConnectedAppInfo(
            id = "dialer",
            name = "Phone / Dialer",
            category = AppCategory.COMMUNICATION,
            packageName = null,
            description = "Open system Dialer pre-populated with a number (never dials without your tap).",
            permissionsNote = "Uses ACTION_DIAL (zero CALL_PHONE permission needed) + confirmation.",
            availableActions = listOf("Open Dialer"),
            sensitiveConfirmation = true
        ),
        ConnectedAppInfo(
            id = "contacts",
            name = "Contacts",
            category = AppCategory.COMMUNICATION,
            packageName = "com.google.android.contacts",
            description = "Open device Contacts safely without reading contact database in background.",
            permissionsNote = "Launch / VIEW Intent only; no background contact scraping.",
            availableActions = listOf("Open Contacts")
        ),
        // Device
        ConnectedAppInfo(
            id = "camera",
            name = "Camera",
            category = AppCategory.DEVICE,
            packageName = null,
            description = "Launch system Camera capture flow.",
            permissionsNote = "Uses MediaStore IMAGE_CAPTURE Intent.",
            availableActions = listOf("Open Camera")
        ),
        ConnectedAppInfo(
            id = "voice_recorder",
            name = "Voice Recorder",
            category = AppCategory.DEVICE,
            packageName = null,
            description = "Use JARVIS Speech Engine or system audio recorder.",
            permissionsNote = "Requires RECORD_AUDIO only when microphone is active.",
            availableActions = listOf("Activate JARVIS Mic")
        ),
        ConnectedAppInfo(
            id = "gallery",
            name = "Gallery / Photos",
            category = AppCategory.DEVICE,
            packageName = "com.google.android.apps.photos",
            description = "Open Photos or select media safely with Android Photo Picker.",
            permissionsNote = "Zero storage permissions required (uses Photo Picker).",
            availableActions = listOf("Open Gallery")
        ),
        ConnectedAppInfo(
            id = "file_manager",
            name = "File Manager",
            category = AppCategory.DEVICE,
            packageName = null,
            description = "Open system Files / Storage Access Framework.",
            permissionsNote = "Uses ACTION_GET_CONTENT / SAF.",
            availableActions = listOf("Browse Files")
        ),
        ConnectedAppInfo(
            id = "google_maps",
            name = "Google Maps",
            category = AppCategory.DEVICE,
            packageName = "com.google.android.apps.maps",
            description = "Launch Google Maps for navigation, directions, or places.",
            permissionsNote = "Uses geo: / Maps HTTPS Intent.",
            availableActions = listOf("Open Maps", "Search Location"),
            fallbackUrl = "https://maps.google.com"
        ),
        ConnectedAppInfo(
            id = "browser",
            name = "Phone Browser",
            category = AppCategory.DEVICE,
            packageName = null,
            description = "Open websites in the device's default browser.",
            permissionsNote = "Uses standard ACTION_VIEW HTTPS Intent.",
            availableActions = listOf("Open Browser"),
            fallbackUrl = "https://www.google.com"
        )
    )

    fun isAppInstalled(packageName: String?): Boolean {
        if (packageName.isNullOrBlank()) return true
        return try {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    fun launchApp(appId: String, queryOrPayload: String = ""): LaunchOutcome {
        val app = catalog.find { it.id == appId }
            ?: return LaunchOutcome(false, "Unknown app integration: $appId")

        return try {
            when (app.id) {
                "dialer" -> {
                    val uri = if (queryOrPayload.isNotBlank()) Uri.parse("tel:${Uri.encode(queryOrPayload)}") else Uri.parse("tel:")
                    startIntent(Intent(Intent.ACTION_DIAL, uri))
                    LaunchOutcome(true, "Opened Phone Dialer.")
                }
                "messages" -> {
                    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")).apply {
                        if (queryOrPayload.isNotBlank()) putExtra("sms_body", queryOrPayload)
                    }
                    startIntent(intent)
                    LaunchOutcome(true, "Opened Messaging composer.")
                }
                "gmail" -> {
                    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
                        if (queryOrPayload.isNotBlank()) putExtra(Intent.EXTRA_SUBJECT, queryOrPayload)
                    }
                    startIntent(intent)
                    LaunchOutcome(true, "Opened Email composer.")
                }
                "google_calendar" -> {
                    if (queryOrPayload.isNotBlank()) {
                        val intent = Intent(Intent.ACTION_INSERT).apply {
                            data = CalendarContract.Events.CONTENT_URI
                            putExtra(CalendarContract.Events.TITLE, queryOrPayload)
                        }
                        startIntent(intent)
                        LaunchOutcome(true, "Opened Calendar event composer.")
                    } else {
                        launchPackageOrFallback(app)
                    }
                }
                "clock" -> {
                    if (queryOrPayload.equals("timer", ignoreCase = true)) {
                        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
                            putExtra(AlarmClock.EXTRA_LENGTH, 300)
                            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                        }
                        startIntent(intent)
                        LaunchOutcome(true, "Opened Clock Timer.")
                    } else {
                        launchPackageOrFallback(app)
                    }
                }
                "contacts" -> {
                    val intent = Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI)
                    startIntent(intent)
                    LaunchOutcome(true, "Opened Contacts.")
                }
                "camera" -> {
                    startIntent(Intent(MediaStore.ACTION_IMAGE_CAPTURE))
                    LaunchOutcome(true, "Opened Camera.")
                }
                "file_manager" -> {
                    val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                        type = "*/*"
                        addCategory(Intent.CATEGORY_OPENABLE)
                    }
                    startIntent(Intent.createChooser(intent, "Open File Manager"))
                    LaunchOutcome(true, "Opened File Manager.")
                }
                "google_maps" -> {
                    val uri = if (queryOrPayload.isNotBlank()) {
                        Uri.parse("geo:0,0?q=${Uri.encode(queryOrPayload)}")
                    } else {
                        Uri.parse("geo:0,0")
                    }
                    val intent = Intent(Intent.ACTION_VIEW, uri)
                    if (intent.resolveActivity(context.packageManager) != null) {
                        startIntent(intent)
                        LaunchOutcome(true, "Opened Google Maps.")
                    } else {
                        launchUrl("https://maps.google.com/?q=${Uri.encode(queryOrPayload)}")
                        LaunchOutcome(true, "Opened Maps in browser.", usedFallbackWeb = true)
                    }
                }
                "youtube" -> {
                    if (queryOrPayload.isNotBlank()) {
                        launchUrl("https://www.youtube.com/results?search_query=${Uri.encode(queryOrPayload)}")
                        LaunchOutcome(true, "Opened YouTube search for \"$queryOrPayload\".")
                    } else {
                        launchPackageOrFallback(app)
                    }
                }
                "spotify" -> {
                    if (queryOrPayload.isNotBlank()) {
                        launchUrl("https://open.spotify.com/search/${Uri.encode(queryOrPayload)}")
                        LaunchOutcome(true, "Opened Spotify search for \"$queryOrPayload\".")
                    } else {
                        launchPackageOrFallback(app)
                    }
                }
                "browser" -> {
                    val target = if (queryOrPayload.startsWith("http")) queryOrPayload
                    else if (queryOrPayload.isNotBlank()) "https://www.google.com/search?q=${Uri.encode(queryOrPayload)}"
                    else "https://www.google.com"
                    launchUrl(target)
                    LaunchOutcome(true, "Opened Browser.")
                }
                else -> launchPackageOrFallback(app)
            }
        } catch (e: Exception) {
            if (!app.fallbackUrl.isNullOrBlank()) {
                return try {
                    launchUrl(app.fallbackUrl)
                    LaunchOutcome(true, "Opened ${app.name} via web portal.", usedFallbackWeb = true)
                } catch (webErr: Exception) {
                    LaunchOutcome(false, "Unable to launch ${app.name}: ${webErr.localizedMessage}")
                }
            }
            LaunchOutcome(false, "Unable to launch ${app.name} on this device (${e.localizedMessage ?: "No handler found"}).")
        }
    }

    fun launchUrl(url: String) {
        val safeUrl = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        startIntent(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
    }

    private fun launchPackageOrFallback(app: ConnectedAppInfo): LaunchOutcome {
        val pkg = app.packageName
        if (!pkg.isNullOrBlank()) {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                return LaunchOutcome(true, "Launched ${app.name}.")
            }
        }
        return if (!app.fallbackUrl.isNullOrBlank()) {
            launchUrl(app.fallbackUrl)
            LaunchOutcome(true, "${app.name} app not installed; opened web version.", usedFallbackWeb = true)
        } else {
            LaunchOutcome(false, "${app.name} is not installed on this device.")
        }
    }

    private fun startIntent(intent: Intent) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}
