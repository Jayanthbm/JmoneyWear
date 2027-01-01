package com.jayanth.jmoney.wear.presentation.utils

/**
 * Lightweight parser for watch voice/dictation quick entry.
 * Example: "coffee 180" -> ParsedVoiceExpense(amount = 180.0, keyword = "coffee")
 */
object VoiceExpenseParser {
    data class ParsedVoiceExpense(
        val amount: Double,
        val keyword: String
    )

    private val numberRegex = Regex("""(?:₹|rs\.?\s*)?(\d+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE)

    fun parse(spokenText: String): ParsedVoiceExpense? {
        val cleaned = spokenText.trim()
        if (cleaned.isEmpty()) return null

        val match = numberRegex.find(cleaned) ?: return null
        val amount = match.groupValues[1].toDoubleOrNull() ?: return null
        if (amount <= 0.0) return null

        val keyword = cleaned
            .removeRange(match.range)
            .replace(Regex("""\s+"""), " ")
            .trim()
            .replace(Regex("""^(for|at|on|spent|rupees|rs\.?)\s+""", RegexOption.IGNORE_CASE), "")
            .trim()

        return ParsedVoiceExpense(amount = amount, keyword = keyword)
    }
}
