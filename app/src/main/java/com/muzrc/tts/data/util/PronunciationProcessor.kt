package com.muzrc.tts.data.util

import com.muzrc.tts.data.model.PronunciationRule

object PronunciationProcessor {

    fun applyRules(text: String, rules: List<PronunciationRule>): String {
        if (text.isBlank() || rules.isEmpty()) return text
        var result = text
        for (rule in rules) {
            if (!rule.enabled || rule.find.isBlank()) continue
            val escaped = Regex.escape(rule.find)
            val startsWithWordChar = rule.find.first().isLetterOrDigit()
            val endsWithWordChar = rule.find.last().isLetterOrDigit()
            val pattern = buildString {
                if (startsWithWordChar) append("(?<![A-Za-z0-9_])")
                append(escaped)
                if (endsWithWordChar) append("(?![A-Za-z0-9_])")
            }
            val options = if (rule.ignoreCase) setOf(RegexOption.IGNORE_CASE) else emptySet()
            val regex = Regex(pattern, options)
            result = regex.replace(result) { rule.replaceWith }
        }
        return result
    }
}
