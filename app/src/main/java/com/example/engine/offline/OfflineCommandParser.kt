package com.example.engine.offline

import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.sqrt

sealed class ParsedCommand {
    data class OpenApp(val appName: String) : ParsedCommand()
    data class OpenUrl(val url: String) : ParsedCommand()
    data class SearchWeb(val query: String) : ParsedCommand()
    data class NavigateLocation(val location: String) : ParsedCommand()
    data class MakeCall(val recipient: String, val phoneNumber: String?) : ParsedCommand()
    data class SendSms(val recipient: String, val message: String) : ParsedCommand()
    data class SetAlarm(val hour: Int, val minute: Int, val label: String) : ParsedCommand()
    data class SetTimer(val durationSeconds: Int, val label: String) : ParsedCommand()
    data class CreateCalendarEvent(val title: String, val description: String?) : ParsedCommand()
    data class ToggleFlashlight(val turnOn: Boolean?) : ParsedCommand() // null means toggle
    object OpenCamera : ParsedCommand()
    data class PlayMusic(val query: String?) : ParsedCommand()
    data class Calculation(val expression: String, val resultFormatted: String) : ParsedCommand()
    data class DeviceInfo(val type: InfoType) : ParsedCommand() {
        enum class InfoType { BATTERY, TIME, DATE, SYSTEM }
    }
    data class MemoryAction(val actionType: MemoryActionType, val key: String?, val value: String?) : ParsedCommand() {
        enum class MemoryActionType { STORE, RETRIEVE, LIST_ALL, CLEAR }
    }
    object Help : ParsedCommand()
    data class Unhandled(val rawQuery: String) : ParsedCommand()
}

object OfflineCommandParser {

    fun parse(input: String): ParsedCommand {
        val trimmed = input.trim()
        // Strip common wake words like "hey con", "hey koni", "hey connie", "con", "koni"
        val cleanInput = trimmed.replace(
            Regex("""^(?:hey\s+(?:con|koni|connie|assistant)|con|koni)\s*[,:]?\s*""", RegexOption.IGNORE_CASE),
            ""
        ).trim()

        val lower = cleanInput.lowercase(Locale.ROOT)

        // 1. Help Commands
        if (lower in listOf("help", "what can you do", "commands", "show commands", "what are your capabilities", "offline commands")) {
            return ParsedCommand.Help
        }

        // Web Search & Navigation
        val searchMatch = Regex("""^(?:search(?:\s+for|\s+web|\s+the\s+web|\s+google)?|google|look\s+up|find)\s+(.+)""", RegexOption.IGNORE_CASE).find(lower)
        if (searchMatch != null) {
            val query = searchMatch.groupValues[1].trim()
            if (query.isNotBlank() && !query.startsWith("my ") && !query.contains("alarm") && !query.contains("timer")) {
                return ParsedCommand.SearchWeb(query)
            }
        }

        val navigateMatch = Regex("""^(?:navigate\s+to|directions\s+to|how\s+to\s+get\s+to|take\s+me\s+to|where\s+is)\s+(.+)""", RegexOption.IGNORE_CASE).find(lower)
        if (navigateMatch != null) {
            val destination = navigateMatch.groupValues[1].trim()
            if (destination.isNotBlank()) {
                return ParsedCommand.NavigateLocation(destination)
            }
        }

        // Open URL / Website
        if (lower.startsWith("open ") && (lower.contains(".com") || lower.contains(".org") || lower.contains(".net") || lower.contains(".io") || lower.contains("http"))) {
            val rawUrl = cleanInput.removePrefix("open ").removePrefix("Open ").trim()
            val url = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) rawUrl else "https://$rawUrl"
            return ParsedCommand.OpenUrl(url)
        }

        // 2. Device Info: Battery, Time, Date
        if (lower.contains("battery") || lower.contains("battery level") || lower.contains("battery percentage")) {
            return ParsedCommand.DeviceInfo(ParsedCommand.DeviceInfo.InfoType.BATTERY)
        }
        if (lower in listOf("time", "what time is it", "current time", "tell me the time", "clock")) {
            return ParsedCommand.DeviceInfo(ParsedCommand.DeviceInfo.InfoType.TIME)
        }
        if (lower in listOf("date", "what is today's date", "what is the date", "what day is today", "today's date")) {
            return ParsedCommand.DeviceInfo(ParsedCommand.DeviceInfo.InfoType.DATE)
        }
        if (lower.contains("device info") || lower.contains("system info") || lower.contains("phone stats")) {
            return ParsedCommand.DeviceInfo(ParsedCommand.DeviceInfo.InfoType.SYSTEM)
        }

        // 3. Flashlight / Torch
        if (lower.contains("flashlight") || lower.contains("torch")) {
            return when {
                lower.contains("on") || lower.contains("enable") || lower.contains("start") ->
                    ParsedCommand.ToggleFlashlight(turnOn = true)
                lower.contains("off") || lower.contains("disable") || lower.contains("stop") ->
                    ParsedCommand.ToggleFlashlight(turnOn = false)
                else -> ParsedCommand.ToggleFlashlight(turnOn = null) // toggle
            }
        }

        // 4. Camera
        if (lower.contains("open camera") || lower.contains("launch camera") || lower.contains("take a picture") ||
            lower.contains("take a photo") || lower.contains("take photo") || lower.contains("take picture") || lower.contains("take selfie")) {
            return ParsedCommand.OpenCamera
        }

        // 5. Timers
        val timerMatch = Regex("""(?:set\s+(?:a\s+)?)?timer(?:\s+for)?\s+(\d+)\s*(minute|min|m|second|sec|s|hour|hr|h)s?(?:\s+(?:called|for|labeled)\s+(.*))?""", RegexOption.IGNORE_CASE).find(lower)
        if (timerMatch != null) {
            val amount = timerMatch.groupValues[1].toIntOrNull() ?: 1
            val unit = timerMatch.groupValues[2].lowercase()
            val label = timerMatch.groupValues.getOrNull(3)?.trim() ?: "Timer"
            val totalSeconds = when {
                unit.startsWith("h") -> amount * 3600
                unit.startsWith("m") -> amount * 60
                else -> amount
            }
            return ParsedCommand.SetTimer(totalSeconds, label)
        }

        // Quick timer check like "5 minute timer"
        val quickTimerMatch = Regex("""(\d+)\s*(minute|min|m|second|sec|s)\s+timer""", RegexOption.IGNORE_CASE).find(lower)
        if (quickTimerMatch != null) {
            val amount = quickTimerMatch.groupValues[1].toIntOrNull() ?: 1
            val unit = quickTimerMatch.groupValues[2].lowercase()
            val totalSeconds = if (unit.startsWith("m")) amount * 60 else amount
            return ParsedCommand.SetTimer(totalSeconds, "Timer")
        }

        // 6. Alarms
        val alarmMatch = Regex("""(?:set\s+(?:an?\s+)?)?alarm(?:\s+for)?\s+(\d{1,2})(?::(\d{2}))?\s*(am|pm)?""", RegexOption.IGNORE_CASE).find(lower)
        if (alarmMatch != null) {
            var hour = alarmMatch.groupValues[1].toIntOrNull() ?: 7
            val minute = alarmMatch.groupValues[2].toIntOrNull() ?: 0
            val amPm = alarmMatch.groupValues[3].lowercase()
            if (amPm == "pm" && hour < 12) hour += 12
            if (amPm == "am" && hour == 12) hour = 0
            return ParsedCommand.SetAlarm(hour, minute, "Alarm")
        }

        // 7. Calendar Events
        val calendarMatch = Regex("""(?:create|add|schedule|set)\s+(?:a\s+)?(?:calendar\s+)?event\s+(.*)""", RegexOption.IGNORE_CASE).find(lower)
        if (calendarMatch != null) {
            val eventTitle = calendarMatch.groupValues[1].trim()
            return ParsedCommand.CreateCalendarEvent(eventTitle, null)
        }

        // 8. Phone Calls
        val callMatch = Regex("""(?:call|dial|phone)\s+([\w\s\+\-\d]+)""", RegexOption.IGNORE_CASE).find(lower)
        if (callMatch != null) {
            val target = callMatch.groupValues[1].trim()
            val isDigitsOnly = target.replace(Regex("""[\s\-\+\(\)]"""), "").all { it.isDigit() }
            return ParsedCommand.MakeCall(target, if (isDigitsOnly) target else null)
        }

        // 9. SMS Messages
        val smsMatch = Regex("""(?:text|send\s+sms\s+to|message)\s+([\w\d\s\-\+]+?)\s+(?:that|message|saying|text)?\s*(.+)""", RegexOption.IGNORE_CASE).find(lower)
        if (smsMatch != null) {
            val recipient = smsMatch.groupValues[1].trim()
            val message = smsMatch.groupValues[2].trim()
            return ParsedCommand.SendSms(recipient, message)
        }

        // 10. Play Music
        if (lower.startsWith("play music") || lower.startsWith("play song") || lower.startsWith("play track") || lower.startsWith("play ")) {
            val query = lower.removePrefix("play music").removePrefix("play song").removePrefix("play").trim()
            return ParsedCommand.PlayMusic(if (query.isBlank()) null else query)
        }

        // 11. Open Apps
        val openAppMatch = Regex("""(?:open|launch|start|run)\s+([a-zA-Z0-9\s]+)""", RegexOption.IGNORE_CASE).find(lower)
        if (openAppMatch != null) {
            val rawApp = openAppMatch.groupValues[1].trim()
            // Make sure it's not a generic word like "flashlight" or "camera"
            if (rawApp !in listOf("flashlight", "torch", "music", "alarm", "timer")) {
                return ParsedCommand.OpenApp(rawApp)
            }
        }

        // 12. Math & Calculations
        val mathResult = tryEvaluateMath(lower)
        if (mathResult != null) {
            return mathResult
        }

        // 13. Memory Store & Recall
        val rememberMatch = Regex("""(?:remember\s+(?:that\s+)?|save\s+(?:memory\s+)?)(.+)""", RegexOption.IGNORE_CASE).find(trimmed)
        if (rememberMatch != null) {
            val content = rememberMatch.groupValues[1].trim()
            // check for "my X is Y"
            val myPattern = Regex("""my\s+([a-zA-Z0-9\s_]+)\s+is\s+(.+)""", RegexOption.IGNORE_CASE).find(content)
            return if (myPattern != null) {
                val key = myPattern.groupValues[1].trim()
                val value = myPattern.groupValues[2].trim()
                ParsedCommand.MemoryAction(ParsedCommand.MemoryAction.MemoryActionType.STORE, key, value)
            } else {
                ParsedCommand.MemoryAction(ParsedCommand.MemoryAction.MemoryActionType.STORE, "note_${System.currentTimeMillis() % 10000}", content)
            }
        }

        val recallMatch = Regex("""(?:what\s+is\s+my|recall|where\s+is\s+my|tell\s+me\s+my)\s+([a-zA-Z0-9\s_]+)""", RegexOption.IGNORE_CASE).find(trimmed)
        if (recallMatch != null) {
            val key = recallMatch.groupValues[1].replace("?", "").trim()
            return ParsedCommand.MemoryAction(ParsedCommand.MemoryAction.MemoryActionType.RETRIEVE, key, null)
        }

        if (lower in listOf("show memories", "list memories", "my memories", "what do you remember", "show all memories")) {
            return ParsedCommand.MemoryAction(ParsedCommand.MemoryAction.MemoryActionType.LIST_ALL, null, null)
        }
        if (lower in listOf("clear memories", "forget everything", "delete all memories", "clear all memory")) {
            return ParsedCommand.MemoryAction(ParsedCommand.MemoryAction.MemoryActionType.CLEAR, null, null)
        }

        return ParsedCommand.Unhandled(trimmed)
    }

    private fun tryEvaluateMath(text: String): ParsedCommand.Calculation? {
        val lower = text.lowercase().trim()
            .removePrefix("calculate")
            .removePrefix("solve")
            .removePrefix("what is")
            .removePrefix("compute")
            .removePrefix("what's")
            .trim()
            .removeSuffix("?")

        // 1. Percentage check: "15% of 250"
        val percentMatch = Regex("""(\d+(?:\.\d+)?)\s*%\s*of\s*(\d+(?:\.\d+)?)""").find(lower)
        if (percentMatch != null) {
            val percent = percentMatch.groupValues[1].toDoubleOrNull() ?: return null
            val base = percentMatch.groupValues[2].toDoubleOrNull() ?: return null
            val result = (percent / 100.0) * base
            val formatted = formatNumber(result)
            return ParsedCommand.Calculation("$percent% of $base", "$formatted")
        }

        // 2. Square Root: "sqrt of 144" or "square root of 144"
        val sqrtMatch = Regex("""(?:sqrt|square\s+root)(?:\s+of)?\s+(\d+(?:\.\d+)?)""").find(lower)
        if (sqrtMatch != null) {
            val num = sqrtMatch.groupValues[1].toDoubleOrNull() ?: return null
            val result = sqrt(num)
            return ParsedCommand.Calculation("√$num", formatNumber(result))
        }

        // 3. Unit Conversion: "100 km to miles", "5 kg to lbs", "30 c to f"
        val unitMatch = Regex("""(\d+(?:\.\d+)?)\s*(km|miles|mi|kg|lbs|pounds|celsius|c|fahrenheit|f|meters|feet|ft)\s*(?:to|in)\s*(km|miles|mi|kg|lbs|pounds|celsius|c|fahrenheit|f|meters|feet|ft)""").find(lower)
        if (unitMatch != null) {
            val value = unitMatch.groupValues[1].toDoubleOrNull() ?: return null
            val fromUnit = unitMatch.groupValues[2]
            val toUnit = unitMatch.groupValues[3]
            val converted = convertUnit(value, fromUnit, toUnit)
            if (converted != null) {
                return ParsedCommand.Calculation("$value $fromUnit to $toUnit", converted)
            }
        }

        // 4. Arithmetic parser (e.g. "45 * 12 + 100", "500 / 4", "12 + 34")
        if (lower.matches(Regex("""^[\d\s\+\-\*\/\^\(\)\.]+$""")) && lower.any { it in "+-*/^" }) {
            try {
                val evaluated = evaluateSimpleExpression(lower)
                if (evaluated != null) {
                    return ParsedCommand.Calculation(lower, formatNumber(evaluated))
                }
            } catch (e: Exception) {
                // Not a clean math expression
            }
        }

        return null
    }

    private fun formatNumber(number: Double): String {
        return if (number == number.toLong().toDouble()) {
            number.toLong().toString()
        } else {
            String.format(Locale.US, "%.3f", number).trimEnd('0').trimEnd('.')
        }
    }

    private fun convertUnit(value: Double, from: String, to: String): String? {
        val f = from.lowercase()
        val t = to.lowercase()

        return when {
            // Distance
            (f == "km" && (t == "miles" || t == "mi")) -> "${formatNumber(value * 0.621371)} miles"
            ((f == "miles" || f == "mi") && t == "km") -> "${formatNumber(value * 1.60934)} km"
            (f == "meters" && (t == "feet" || t == "ft")) -> "${formatNumber(value * 3.28084)} feet"
            ((f == "feet" || f == "ft") && t == "meters") -> "${formatNumber(value * 0.3048)} meters"

            // Weight
            (f == "kg" && (t == "lbs" || t == "pounds")) -> "${formatNumber(value * 2.20462)} lbs"
            ((f == "lbs" || f == "pounds") && t == "kg") -> "${formatNumber(value * 0.453592)} kg"

            // Temperature
            ((f == "celsius" || f == "c") && (t == "fahrenheit" || t == "f")) -> "${formatNumber((value * 9 / 5) + 32)}°F"
            ((f == "fahrenheit" || f == "f") && (t == "celsius" || t == "c")) -> "${formatNumber((value - 32) * 5 / 9)}°C"

            else -> null
        }
    }

    private fun evaluateSimpleExpression(expr: String): Double? {
        val sanitized = expr.replace(" ", "")
        // Simple token evaluation for basic arithmetic (+, -, *, /)
        val tokens = mutableListOf<String>()
        var currentNum = StringBuilder()

        for (ch in sanitized) {
            if (ch.isDigit() || ch == '.') {
                currentNum.append(ch)
            } else if (ch in "+-*/^") {
                if (currentNum.isNotEmpty()) {
                    tokens.add(currentNum.toString())
                    currentNum = StringBuilder()
                }
                tokens.add(ch.toString())
            }
        }
        if (currentNum.isNotEmpty()) {
            tokens.add(currentNum.toString())
        }

        if (tokens.isEmpty()) return null

        // Process * and / first
        var i = 0
        while (i < tokens.size) {
            if (tokens[i] == "*" || tokens[i] == "/") {
                val op = tokens[i]
                val prev = tokens.getOrNull(i - 1)?.toDoubleOrNull() ?: return null
                val next = tokens.getOrNull(i + 1)?.toDoubleOrNull() ?: return null
                val res = if (op == "*") prev * next else (if (next == 0.0) return null else prev / next)
                tokens[i - 1] = res.toString()
                tokens.removeAt(i) // remove op
                tokens.removeAt(i) // remove next
                i--
            } else {
                i++
            }
        }

        // Process + and -
        i = 0
        var total = tokens.firstOrNull()?.toDoubleOrNull() ?: return null
        var idx = 1
        while (idx < tokens.size) {
            val op = tokens[idx]
            val next = tokens.getOrNull(idx + 1)?.toDoubleOrNull() ?: return null
            if (op == "+") total += next
            if (op == "-") total -= next
            idx += 2
        }

        return total
    }
}
