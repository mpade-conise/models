package com.example.engine.voice

import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/**
 * Result of hotword analysis on audio speech text.
 */
data class HotwordMatchResult(
    val isMatched: Boolean,
    val matchedKeyword: String = "",
    val confidence: Float = 0.0f,
    val cleanedPrompt: String = "",
    val isImmediateCommand: Boolean = false
)

/**
 * Lightweight Keyword & Hotword Detection Engine for 'Hey con' / 'Hey Con' voice activation.
 * Supports exact prefix matching, regex token analysis, and phonetic fuzzy similarity
 * to capture common SpeechRecognizer transcriptions (e.g. "hey con", "hey conn", "hey kahn", "hey connie").
 */
object HotwordDetector {

    val PRIMARY_HOTWORD = "Hey con"

    val DEFAULT_TRIGGER_VARIANTS = listOf(
        "hey con",
        "hey conn",
        "hey khan",
        "hey kahn",
        "hey connie",
        "hey koni",
        "hey corn",
        "hey conrad",
        "hey calm",
        "hay con",
        "a con",
        "hey icon",
        "hi con",
        "ok con",
        "con"
    )

    private val HOTWORD_PREFIX_REGEX = Regex(
        """^(?:hey|hi|ok|okay|yo|hello)?\s*(?:con|conn|kahn|khan|connie|koni|corn)\s*[,:]?\s*""",
        RegexOption.IGNORE_CASE
    )

    /**
     * Evaluates a recognized speech transcript against configured hotwords.
     */
    fun evaluate(
        transcript: String,
        customHotword: String = PRIMARY_HOTWORD,
        fuzzyThreshold: Double = 0.75
    ): HotwordMatchResult {
        val trimmed = transcript.trim()
        if (trimmed.isEmpty()) {
            return HotwordMatchResult(isMatched = false)
        }

        val lower = trimmed.lowercase(Locale.ROOT)
        val normalizedCustom = customHotword.trim().lowercase(Locale.ROOT)

        // 1. Direct contains check with primary custom hotword or variants
        val candidateVariants = if (normalizedCustom.isNotEmpty() && normalizedCustom != PRIMARY_HOTWORD.lowercase()) {
            listOf(normalizedCustom) + DEFAULT_TRIGGER_VARIANTS
        } else {
            DEFAULT_TRIGGER_VARIANTS
        }

        for (variant in candidateVariants) {
            if (lower.startsWith(variant)) {
                val remainder = trimmed.substring(variant.length).replace(Regex("""^[\s,.:;!?-]+"""), "").trim()
                return HotwordMatchResult(
                    isMatched = true,
                    matchedKeyword = variant,
                    confidence = 1.0f,
                    cleanedPrompt = remainder,
                    isImmediateCommand = remainder.isNotBlank()
                )
            }
            if (lower.contains(variant)) {
                val cleaned = lower.replace(variant, "").trim()
                return HotwordMatchResult(
                    isMatched = true,
                    matchedKeyword = variant,
                    confidence = 0.95f,
                    cleanedPrompt = cleaned,
                    isImmediateCommand = cleaned.isNotBlank()
                )
            }
        }

        // 2. Regex prefix extraction
        val regexMatch = HOTWORD_PREFIX_REGEX.find(trimmed)
        if (regexMatch != null && regexMatch.range.first == 0) {
            val matchedPrefix = regexMatch.value
            val remainder = trimmed.substring(matchedPrefix.length).trim()
            return HotwordMatchResult(
                isMatched = true,
                matchedKeyword = matchedPrefix.trim(),
                confidence = 0.9f,
                cleanedPrompt = remainder,
                isImmediateCommand = remainder.isNotBlank()
            )
        }

        // 3. Fuzzy Levenshtein token analysis for first 2-3 words
        val words = lower.split(Regex("""\s+"""))
        if (words.isNotEmpty()) {
            val firstOne = words[0]
            val firstTwo = words.take(2).joinToString(" ")
            val firstThree = words.take(3).joinToString(" ")

            for (candidate in listOf(firstTwo, firstOne, firstThree)) {
                for (target in candidateVariants.take(6)) {
                    val similarity = calculateSimilarity(candidate, target)
                    if (similarity >= fuzzyThreshold) {
                        val wordCount = candidate.split(" ").size
                        val remainder = words.drop(wordCount).joinToString(" ").trim()
                        return HotwordMatchResult(
                            isMatched = true,
                            matchedKeyword = target,
                            confidence = similarity.toFloat(),
                            cleanedPrompt = remainder,
                            isImmediateCommand = remainder.isNotBlank()
                        )
                    }
                }
            }
        }

        return HotwordMatchResult(isMatched = false, cleanedPrompt = trimmed)
    }

    /**
     * Computes Normalized Levenshtein similarity between two strings (0.0 to 1.0).
     */
    fun calculateSimilarity(s1: String, s2: String): Double {
        if (s1 == s2) return 1.0
        val len1 = s1.length
        val len2 = s2.length
        if (len1 == 0 || len2 == 0) return 0.0

        val dp = Array(len1 + 1) { IntArray(len2 + 1) }
        for (i in 0..len1) dp[i][0] = i
        for (j in 0..len2) dp[0][j] = j

        for (i in 1..len1) {
            for (j in 1..len2) {
                val cost = if (s1[i - 1] == s2[j - 1]) 0 else 1
                dp[i][j] = min(
                    min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                    dp[i - 1][j - 1] + cost
                )
            }
        }

        val distance = dp[len1][len2]
        val maxLen = max(len1, len2)
        return 1.0 - (distance.toDouble() / maxLen)
    }
}
