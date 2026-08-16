package com.example.engine.permission

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.content.ContextCompat

/**
 * Enumeration of system permission groups managed by Koni.
 */
enum class PermissionGroup(
    val title: String,
    val description: String,
    val rationale: String,
    val iconEmoji: String,
    val iconVector: ImageVector,
    val isCriticalForVoice: Boolean = false
) {
    VOICE_AND_AUDIO(
        title = "Voice & Microphone",
        description = "Speech recognition and 'Hey Con' background wake-word activation",
        rationale = "Koni needs microphone access to listen to your voice commands and wake-word triggers hands-free.",
        iconEmoji = "🎙️",
        iconVector = Icons.Default.Mic,
        isCriticalForVoice = true
    ),
    CALLS_AND_CONTACTS(
        title = "Phone Calls & Contacts",
        description = "Direct dialing, contacts search, and phone state detection",
        rationale = "Allows Koni to find contacts (e.g. 'Call Mom') and initiate phone calls hands-free.",
        iconEmoji = "📞",
        iconVector = Icons.Default.Call
    ),
    SMS_MESSAGING(
        title = "SMS & Text Messaging",
        description = "Compose and send text messages through voice commands",
        rationale = "Enables Koni to draft and send SMS messages to your contacts on command.",
        iconEmoji = "💬",
        iconVector = Icons.Default.Message
    ),
    CALENDAR_ACCESS(
        title = "Calendar & Scheduling",
        description = "Create, read, and organize calendar appointments and events",
        rationale = "Allows Koni to query your schedule and add upcoming meetings and reminders.",
        iconEmoji = "📅",
        iconVector = Icons.Default.CalendarMonth
    ),
    LOCATION_SERVICES(
        title = "Location & Navigation",
        description = "Show turn-by-turn navigation and location-based searches",
        rationale = "Used to provide accurate route navigation and nearby search results.",
        iconEmoji = "🗺️",
        iconVector = Icons.Default.LocationOn
    ),
    CAMERA_AND_HARDWARE(
        title = "Camera & Flashlight",
        description = "Torch control and quick camera launch",
        rationale = "Enables toggling the device flashlight and launching the camera on voice prompt.",
        iconEmoji = "📷",
        iconVector = Icons.Default.CameraAlt
    ),
    NOTIFICATIONS(
        title = "Notifications & Background Status",
        description = "Status alerts and persistent always-on voice controls",
        rationale = "Required on Android 13+ to display the active listening status and media playback controls.",
        iconEmoji = "🔔",
        iconVector = Icons.Default.Notifications
    );

    fun getManifestPermissions(): List<String> {
        return when (this) {
            VOICE_AND_AUDIO -> {
                val list = mutableListOf(Manifest.permission.RECORD_AUDIO)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    list.add(Manifest.permission.FOREGROUND_SERVICE_MICROPHONE)
                }
                list
            }
            CALLS_AND_CONTACTS -> listOf(
                Manifest.permission.CALL_PHONE,
                Manifest.permission.READ_PHONE_STATE,
                Manifest.permission.READ_CONTACTS
            )
            SMS_MESSAGING -> listOf(
                Manifest.permission.SEND_SMS,
                Manifest.permission.READ_SMS
            )
            CALENDAR_ACCESS -> listOf(
                Manifest.permission.READ_CALENDAR,
                Manifest.permission.WRITE_CALENDAR
            )
            LOCATION_SERVICES -> listOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
            CAMERA_AND_HARDWARE -> listOf(
                Manifest.permission.CAMERA
            )
            NOTIFICATIONS -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    listOf(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    emptyList()
                }
            }
        }
    }
}

/**
 * Centralized PermissionManager to inspect, organize, and orchestrate
 * complex Android system permissions across Koni features.
 */
object PermissionManager {

    /**
     * Checks if a single permission is granted.
     */
    fun isPermissionGranted(context: Context, permission: String): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Checks if a list of permissions are all granted.
     */
    fun arePermissionsGranted(context: Context, permissions: List<String>): Boolean {
        if (permissions.isEmpty()) return true
        return permissions.all { isPermissionGranted(context, it) }
    }

    /**
     * Checks if a specific PermissionGroup is fully granted.
     */
    fun isGroupGranted(context: Context, group: PermissionGroup): Boolean {
        return arePermissionsGranted(context, group.getManifestPermissions())
    }

    /**
     * Check if voice & microphone permissions are granted.
     */
    fun isVoiceAudioGranted(context: Context): Boolean {
        return isGroupGranted(context, PermissionGroup.VOICE_AND_AUDIO)
    }

    /**
     * Check if calling & contacts permissions are granted.
     */
    fun isCallingAndContactsGranted(context: Context): Boolean {
        return isPermissionGranted(context, Manifest.permission.CALL_PHONE) &&
                isPermissionGranted(context, Manifest.permission.READ_CONTACTS)
    }

    /**
     * Check if SMS permissions are granted.
     */
    fun isSmsGranted(context: Context): Boolean {
        return isPermissionGranted(context, Manifest.permission.SEND_SMS)
    }

    /**
     * Check if Calendar permissions are granted.
     */
    fun isCalendarGranted(context: Context): Boolean {
        return isPermissionGranted(context, Manifest.permission.READ_CALENDAR) &&
                isPermissionGranted(context, Manifest.permission.WRITE_CALENDAR)
    }

    /**
     * Check if Location permissions are granted.
     */
    fun isLocationGranted(context: Context): Boolean {
        return isPermissionGranted(context, Manifest.permission.ACCESS_FINE_LOCATION) ||
                isPermissionGranted(context, Manifest.permission.ACCESS_COARSE_LOCATION)
    }

    /**
     * Check if Camera permission is granted.
     */
    fun isCameraGranted(context: Context): Boolean {
        return isPermissionGranted(context, Manifest.permission.CAMERA)
    }

    /**
     * Returns all permissions required for complete system functionality.
     */
    fun getAllRequiredPermissions(): List<String> {
        val permissions = mutableListOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.CALL_PHONE,
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.SEND_SMS,
            Manifest.permission.READ_SMS,
            Manifest.permission.READ_CALENDAR,
            Manifest.permission.WRITE_CALENDAR,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.CAMERA
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            permissions.add(Manifest.permission.FOREGROUND_SERVICE_MICROPHONE)
        }

        return permissions.distinct()
    }

    /**
     * Returns list of missing permissions for a given group.
     */
    fun getMissingPermissionsForGroup(context: Context, group: PermissionGroup): List<String> {
        return group.getManifestPermissions().filter { !isPermissionGranted(context, it) }
    }

    /**
     * Returns all currently missing system permissions across all groups.
     */
    fun getMissingPermissions(context: Context): List<String> {
        return getAllRequiredPermissions().filter { !isPermissionGranted(context, it) }
    }

    /**
     * Opens device application details settings page.
     */
    fun openAppSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {}
    }
}
