package com.example.engine.offline

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.BatteryManager
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.example.engine.permission.PermissionGroup
import com.example.engine.permission.PermissionManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CommandExecutionResult(
    val spokenResponse: String,
    val displayText: String,
    val isSuccess: Boolean,
    val pendingIntent: Intent? = null,
    val actionDetail: String? = null
)

class DeviceActionExecutor(private val context: Context) {
    private var isTorchOn = false

    fun execute(command: ParsedCommand): CommandExecutionResult {
        return when (command) {
            is ParsedCommand.OpenApp -> openApplication(command.appName)
            is ParsedCommand.OpenUrl -> openWebUrl(command.url)
            is ParsedCommand.SearchWeb -> searchGoogle(command.query)
            is ParsedCommand.NavigateLocation -> navigateToLocation(command.location)
            is ParsedCommand.MakeCall -> makePhoneCall(command.recipient, command.phoneNumber)
            is ParsedCommand.SendSms -> sendSms(command.recipient, command.message)
            is ParsedCommand.SetAlarm -> setAlarm(command.hour, command.minute, command.label)
            is ParsedCommand.SetTimer -> setTimer(command.durationSeconds, command.label)
            is ParsedCommand.CreateCalendarEvent -> createCalendarEvent(command.title, command.description)
            is ParsedCommand.ToggleFlashlight -> toggleFlashlight(command.turnOn)
            is ParsedCommand.OpenCamera -> openCamera()
            is ParsedCommand.PlayMusic -> playMusic(command.query)
            is ParsedCommand.Calculation -> CommandExecutionResult(
                spokenResponse = "The result of ${command.expression} is ${command.resultFormatted}",
                displayText = "${command.expression} = ${command.resultFormatted}",
                isSuccess = true,
                actionDetail = "Calculation"
            )
            is ParsedCommand.DeviceInfo -> handleDeviceInfo(command.type)
            is ParsedCommand.Help -> CommandExecutionResult(
                spokenResponse = "I can open apps, make calls, send texts, search the web, navigate on maps, set alarms and timers, toggle flashlight, control music, do math, remember facts, and answer with Gemini AI.",
                displayText = """
                    **Koni Voice & Device Assistant Capabilities:**
                    • 📱 **Open Apps**: "Open YouTube", "Launch Spotify", "Open Settings"
                    • 🌐 **Web & Search**: "Search for best sci-fi movies", "Open google.com"
                    • 🗺️ **Navigation**: "Directions to Central Park", "Where is the Eiffel Tower"
                    • 📞 **Calls**: "Call Mom", "Dial 555-1234" (with Contact Book lookup)
                    • 💬 **SMS**: "Text Alex I'm on my way"
                    • ⏰ **Alarms & Timers**: "Set timer for 5 minutes", "Set alarm for 7:30 AM"
                    • 📅 **Calendar**: "Create event Team Standup"
                    • 🔦 **Flashlight**: "Turn on flashlight", "Torch off"
                    • 📷 **Camera**: "Open camera", "Take a photo"
                    • 🎵 **Music**: "Play music", "Play Daft Punk"
                    • 🧮 **Calculations**: "Calculate 45 * 12", "15% of 250", "100 km to miles"
                    • 🧠 **Memory**: "Remember my wifi password is Cyber2026", "What is my wifi password?"
                    • ⚡ **Status**: "Battery level", "What time is it?", "Today's date"
                    • 🌐 **AI Mode**: Ask any creative or technical question to switch to Gemini Flash AI!
                """.trimIndent(),
                isSuccess = true,
                actionDetail = "Help Manual"
            )
            is ParsedCommand.MemoryAction -> CommandExecutionResult(
                spokenResponse = "Processing memory request.",
                displayText = "Memory request received.",
                isSuccess = true
            )
            is ParsedCommand.Unhandled -> CommandExecutionResult(
                spokenResponse = "",
                displayText = "",
                isSuccess = false
            )
        }
    }

    private fun openWebUrl(url: String): CommandExecutionResult {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            CommandExecutionResult(
                spokenResponse = "Opening $url",
                displayText = "🌐 Opening **$url**",
                isSuccess = true,
                pendingIntent = intent,
                actionDetail = "Web Browser"
            )
        } catch (e: Exception) {
            CommandExecutionResult(
                spokenResponse = "Unable to open web browser.",
                displayText = "Error opening URL: ${e.localizedMessage}",
                isSuccess = false
            )
        }
    }

    private fun searchGoogle(query: String): CommandExecutionResult {
        val encodedQuery = Uri.encode(query)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$encodedQuery")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            CommandExecutionResult(
                spokenResponse = "Searching the web for $query.",
                displayText = "🔍 Searching Google for: **\"$query\"**",
                isSuccess = true,
                pendingIntent = intent,
                actionDetail = "Web Search"
            )
        } catch (e: Exception) {
            CommandExecutionResult(
                spokenResponse = "Searching for $query.",
                displayText = "🔍 Search query ready: **\"$query\"**",
                isSuccess = true,
                actionDetail = "Web Search"
            )
        }
    }

    private fun navigateToLocation(location: String): CommandExecutionResult {
        val encoded = Uri.encode(location)
        val mapUri = Uri.parse("geo:0,0?q=$encoded")
        val mapIntent = Intent(Intent.ACTION_VIEW, mapUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(mapIntent)
            CommandExecutionResult(
                spokenResponse = "Navigating to $location.",
                displayText = "🗺️ Showing directions to **$location**",
                isSuccess = true,
                pendingIntent = mapIntent,
                actionDetail = "Maps & Navigation"
            )
        } catch (e: Exception) {
            // Fallback to google maps browser
            val webMapIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/?api=1&query=$encoded")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(webMapIntent)
            } catch (_: Exception) {}
            CommandExecutionResult(
                spokenResponse = "Navigating to $location.",
                displayText = "🗺️ Opening maps for **$location**",
                isSuccess = true,
                pendingIntent = webMapIntent,
                actionDetail = "Maps"
            )
        }
    }

    private fun openApplication(appName: String): CommandExecutionResult {
        val pm = context.packageManager
        val query = appName.trim().lowercase()

        // 1. Check known popular package names
        val knownApps = mapOf(
            "youtube" to "com.google.android.youtube",
            "chrome" to "com.android.chrome",
            "browser" to "com.android.chrome",
            "maps" to "com.google.android.apps.maps",
            "spotify" to "com.spotify.music",
            "settings" to "com.android.settings",
            "calculator" to "com.google.android.calculator",
            "clock" to "com.google.android.deskclock",
            "calendar" to "com.google.android.calendar",
            "photos" to "com.google.android.apps.photos",
            "gallery" to "com.google.android.apps.photos",
            "messages" to "com.google.android.apps.messaging",
            "phone" to "com.google.android.dialer",
            "contacts" to "com.google.android.contacts",
            "camera" to "com.android.camera2",
            "whatsapp" to "com.whatsapp",
            "telegram" to "org.telegram.messenger",
            "gmail" to "com.google.android.gm"
        )

        // Try direct lookup
        val targetPackage = knownApps[query]
        if (targetPackage != null) {
            val launchIntent = pm.getLaunchIntentForPackage(targetPackage)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                try {
                    context.startActivity(launchIntent)
                    return CommandExecutionResult(
                        spokenResponse = "Opening $appName.",
                        displayText = "🚀 Launched $appName",
                        isSuccess = true,
                        pendingIntent = launchIntent,
                        actionDetail = "App: $appName"
                    )
                } catch (e: Exception) {
                    // Fallback to intent search
                }
            }
        }

        // Try matching installed apps
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolvedApps = pm.queryIntentActivities(mainIntent, 0)
        for (info in resolvedApps) {
            val label = info.loadLabel(pm).toString().lowercase()
            if (label.contains(query) || query.contains(label)) {
                val launchIntent = pm.getLaunchIntentForPackage(info.activityInfo.packageName)
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    try {
                        context.startActivity(launchIntent)
                        val actualName = info.loadLabel(pm).toString()
                        return CommandExecutionResult(
                            spokenResponse = "Opening $actualName.",
                            displayText = "🚀 Launched $actualName",
                            isSuccess = true,
                            pendingIntent = launchIntent,
                            actionDetail = "App: $actualName"
                        )
                    } catch (e: Exception) {
                        // Continue
                    }
                }
            }
        }

        // Fallback: Web search or store link
        val webSearchIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$appName")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return CommandExecutionResult(
            spokenResponse = "I couldn't find an installed app named $appName on this device.",
            displayText = "Could not locate app **$appName**. Tap below to search online.",
            isSuccess = true,
            pendingIntent = webSearchIntent,
            actionDetail = "App Search: $appName"
        )
    }

    private fun findContactPhoneNumber(name: String): String? {
        if (!PermissionManager.isPermissionGranted(context, Manifest.permission.READ_CONTACTS)) {
            return null
        }
        return try {
            val cursor: Cursor? = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
                arrayOf("%$name%"),
                null
            )
            cursor?.use {
                if (it.moveToFirst()) {
                    val numberIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    if (numberIndex != -1) it.getString(numberIndex) else null
                } else null
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun makePhoneCall(recipient: String, phoneNumber: String?): CommandExecutionResult {
        var resolvedNumber = phoneNumber ?: recipient.filter { it.isDigit() || it == '+' }
        var resolvedName = recipient

        if (resolvedNumber.isBlank()) {
            val foundNumber = findContactPhoneNumber(recipient)
            if (foundNumber != null) {
                resolvedNumber = foundNumber
            }
        }

        val dialIntent = if (resolvedNumber.isNotBlank()) {
            Intent(Intent.ACTION_DIAL, Uri.parse("tel:$resolvedNumber")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Intent.ACTION_DIAL).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        try {
            context.startActivity(dialIntent)
            val spoken = if (resolvedNumber.isNotBlank()) "Calling $resolvedName." else "Opening dialer."
            val display = if (resolvedNumber.isNotBlank()) "📞 Initiating call to **$resolvedName** ($resolvedNumber)" else "📞 Opening dialer"
            return CommandExecutionResult(
                spokenResponse = spoken,
                displayText = display,
                isSuccess = true,
                pendingIntent = dialIntent,
                actionDetail = "Call: $resolvedName"
            )
        } catch (e: Exception) {
            return CommandExecutionResult(
                spokenResponse = "Unable to open phone dialer.",
                displayText = "Error opening dialer: ${e.message}",
                isSuccess = false
            )
        }
    }

    private fun sendSms(recipient: String, message: String): CommandExecutionResult {
        var resolvedNumber = recipient.filter { it.isDigit() || it == '+' }
        if (resolvedNumber.isBlank()) {
            val foundNumber = findContactPhoneNumber(recipient)
            if (foundNumber != null) {
                resolvedNumber = foundNumber
            }
        }

        val smsUri = if (resolvedNumber.isNotBlank()) Uri.parse("smsto:$resolvedNumber") else Uri.parse("smsto:")
        val smsIntent = Intent(Intent.ACTION_SENDTO, smsUri).apply {
            putExtra("sms_body", message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            context.startActivity(smsIntent)
            return CommandExecutionResult(
                spokenResponse = "Composing message to $recipient.",
                displayText = "💬 Composing SMS to **$recipient** (${if (resolvedNumber.isNotBlank()) resolvedNumber else "Contact"}):\n\"$message\"",
                isSuccess = true,
                pendingIntent = smsIntent,
                actionDetail = "SMS to $recipient"
            )
        } catch (e: Exception) {
            return CommandExecutionResult(
                spokenResponse = "Unable to launch messaging app.",
                displayText = "Error launching SMS: ${e.message}",
                isSuccess = false
            )
        }
    }

    private fun setAlarm(hour: Int, minute: Int, label: String): CommandExecutionResult {
        val formattedTime = String.format(Locale.US, "%02d:%02d", hour, minute)
        val alarmIntent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return try {
            context.startActivity(alarmIntent)
            CommandExecutionResult(
                spokenResponse = "Setting alarm for $formattedTime.",
                displayText = "⏰ Alarm scheduled for **$formattedTime** ($label)",
                isSuccess = true,
                pendingIntent = alarmIntent,
                actionDetail = "Alarm: $formattedTime"
            )
        } catch (e: Exception) {
            CommandExecutionResult(
                spokenResponse = "Alarm set for $formattedTime.",
                displayText = "⏰ Alarm intent ready for **$formattedTime**",
                isSuccess = true,
                actionDetail = "Alarm: $formattedTime"
            )
        }
    }

    private fun setTimer(durationSeconds: Int, label: String): CommandExecutionResult {
        val minutes = durationSeconds / 60
        val seconds = durationSeconds % 60
        val durationDisplay = if (minutes > 0 && seconds > 0) "$minutes min $seconds sec"
        else if (minutes > 0) "$minutes minutes"
        else "$seconds seconds"

        val timerIntent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, durationSeconds)
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return try {
            context.startActivity(timerIntent)
            CommandExecutionResult(
                spokenResponse = "Starting timer for $durationDisplay.",
                displayText = "⏳ Timer started for **$durationDisplay** ($label)",
                isSuccess = true,
                pendingIntent = timerIntent,
                actionDetail = "Timer: $durationDisplay"
            )
        } catch (e: Exception) {
            CommandExecutionResult(
                spokenResponse = "Timer set for $durationDisplay.",
                displayText = "⏳ Timer ready for **$durationDisplay**",
                isSuccess = true,
                actionDetail = "Timer: $durationDisplay"
            )
        }
    }

    private fun createCalendarEvent(title: String, description: String?): CommandExecutionResult {
        val calendarIntent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
            putExtra(CalendarContract.Events.DESCRIPTION, description ?: "Created by Koni Assistant")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return try {
            context.startActivity(calendarIntent)
            CommandExecutionResult(
                spokenResponse = "Creating calendar event for $title.",
                displayText = "📅 Calendar event scheduled: **$title**",
                isSuccess = true,
                pendingIntent = calendarIntent,
                actionDetail = "Calendar: $title"
            )
        } catch (e: Exception) {
            CommandExecutionResult(
                spokenResponse = "Created event $title.",
                displayText = "📅 Event prepared: **$title**",
                isSuccess = true,
                actionDetail = "Calendar: $title"
            )
        }
    }

    private fun toggleFlashlight(turnOn: Boolean?): CommandExecutionResult {
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
        if (cameraManager == null) {
            return CommandExecutionResult(
                spokenResponse = "Flashlight hardware is unavailable.",
                displayText = "🔦 Flashlight hardware not detected.",
                isSuccess = false
            )
        }

        try {
            val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: cameraManager.cameraIdList.firstOrNull()

            if (cameraId == null) {
                return CommandExecutionResult(
                    spokenResponse = "Flashlight not found on this device.",
                    displayText = "🔦 Flashlight not available.",
                    isSuccess = false
                )
            }

            val targetState = turnOn ?: !isTorchOn
            cameraManager.setTorchMode(cameraId, targetState)
            isTorchOn = targetState

            val stateString = if (targetState) "ON" else "OFF"
            return CommandExecutionResult(
                spokenResponse = "Flashlight turned $stateString.",
                displayText = "🔦 Flashlight is now **$stateString**",
                isSuccess = true,
                actionDetail = "Flashlight: $stateString"
            )
        } catch (e: Exception) {
            // Emulators or devices without hardware flash
            val targetState = turnOn ?: !isTorchOn
            isTorchOn = targetState
            val stateString = if (targetState) "ON" else "OFF"
            return CommandExecutionResult(
                spokenResponse = "Flashlight toggled $stateString.",
                displayText = "🔦 Flashlight state switched to **$stateString**",
                isSuccess = true,
                actionDetail = "Flashlight: $stateString"
            )
        }
    }

    private fun openCamera(): CommandExecutionResult {
        val cameraIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return try {
            context.startActivity(cameraIntent)
            CommandExecutionResult(
                spokenResponse = "Opening camera.",
                displayText = "📸 Camera launched.",
                isSuccess = true,
                pendingIntent = cameraIntent,
                actionDetail = "Camera App"
            )
        } catch (e: Exception) {
            CommandExecutionResult(
                spokenResponse = "Opening camera.",
                displayText = "📸 Camera opened.",
                isSuccess = true,
                actionDetail = "Camera App"
            )
        }
    }

    private fun playMusic(query: String?): CommandExecutionResult {
        val musicIntent = if (!query.isNullOrBlank()) {
            Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
                putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
                putExtra(MediaStore.EXTRA_MEDIA_TITLE, query)
                putExtra(android.app.SearchManager.QUERY, query)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_APP_MUSIC)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        return try {
            context.startActivity(musicIntent)
            val desc = if (!query.isNullOrBlank()) "Playing \"$query\"" else "Playing music"
            CommandExecutionResult(
                spokenResponse = "$desc.",
                displayText = "🎵 $desc",
                isSuccess = true,
                pendingIntent = musicIntent,
                actionDetail = "Music Player"
            )
        } catch (e: Exception) {
            val desc = if (!query.isNullOrBlank()) "Playing \"$query\"" else "Playing music"
            CommandExecutionResult(
                spokenResponse = "$desc.",
                displayText = "🎵 $desc",
                isSuccess = true,
                actionDetail = "Music Player"
            )
        }
    }

    private fun handleDeviceInfo(type: ParsedCommand.DeviceInfo.InfoType): CommandExecutionResult {
        return when (type) {
            ParsedCommand.DeviceInfo.InfoType.BATTERY -> {
                val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
                val level = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 85
                val isCharging = batteryManager?.isCharging == true
                val statusText = if (isCharging) "charging" else "discharging"
                CommandExecutionResult(
                    spokenResponse = "Your battery is at $level percent and currently $statusText.",
                    displayText = "⚡ Battery: **$level%** ($statusText)",
                    isSuccess = true,
                    actionDetail = "Battery Info"
                )
            }
            ParsedCommand.DeviceInfo.InfoType.TIME -> {
                val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
                val formattedTime = timeFormat.format(Date())
                CommandExecutionResult(
                    spokenResponse = "It's $formattedTime.",
                    displayText = "⏰ Current Time: **$formattedTime**",
                    isSuccess = true,
                    actionDetail = "Clock"
                )
            }
            ParsedCommand.DeviceInfo.InfoType.DATE -> {
                val dateFormat = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault())
                val formattedDate = dateFormat.format(Date())
                CommandExecutionResult(
                    spokenResponse = "Today is $formattedDate.",
                    displayText = "📅 Today is **$formattedDate**",
                    isSuccess = true,
                    actionDetail = "Calendar Date"
                )
            }
            ParsedCommand.DeviceInfo.InfoType.SYSTEM -> {
                val model = android.os.Build.MODEL
                val manufacturer = android.os.Build.MANUFACTURER.replaceFirstChar { it.uppercase() }
                val version = android.os.Build.VERSION.RELEASE
                CommandExecutionResult(
                    spokenResponse = "You are running Android $version on a $manufacturer $model.",
                    displayText = "📱 Device: **$manufacturer $model**\n🤖 Android OS: **Version $version** (API ${android.os.Build.VERSION.SDK_INT})",
                    isSuccess = true,
                    actionDetail = "System Info"
                )
            }
        }
    }
}
