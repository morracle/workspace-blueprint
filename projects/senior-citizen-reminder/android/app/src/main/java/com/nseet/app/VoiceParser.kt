package com.nseet.app

// Extract a task and an optional user-spoken duration from a transcript.
// Port of prototype/src/voice.js (pure Kotlin, no Android imports) so it can be unit tested.

data class ParsedSpeech(val task: String, val minutes: Int?)
data class FoundDuration(val minutes: Int, val start: Int, val end: Int)

private val EN_NUMBER_WORDS: Map<String, Int> = mapOf(
    "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5, "six" to 6, "seven" to 7,
    "eight" to 8, "nine" to 9, "ten" to 10, "eleven" to 11, "twelve" to 12, "thirteen" to 13,
    "fourteen" to 14, "fifteen" to 15, "sixteen" to 16, "seventeen" to 17, "eighteen" to 18,
    "nineteen" to 19, "twenty" to 20, "thirty" to 30, "forty" to 40, "fifty" to 50, "sixty" to 60,
    "seventy" to 70, "eighty" to 80, "ninety" to 90, "hundred" to 100,
)

// Keys are in the *normalised* spelling (ة -> ه, أ/إ/آ -> ا) because lookup happens after normalise().
private val AR_NUMBER_WORDS: Map<String, Int> = mapOf(
    "واحد" to 1, "واحده" to 1, "اثنين" to 2, "اثنتين" to 2, "ثلاث" to 3, "ثلاثه" to 3,
    "اربع" to 4, "اربعه" to 4, "خمس" to 5, "خمسه" to 5, "ست" to 6, "سته" to 6,
    "سبع" to 7, "سبعه" to 7, "ثماني" to 8, "ثمانيه" to 8, "تسع" to 9, "تسعه" to 9,
    "عشر" to 10, "عشره" to 10, "عشرين" to 20, "عشرون" to 20, "ثلاثين" to 30, "ثلاثون" to 30,
    "اربعين" to 40, "اربعون" to 40, "خمسين" to 50, "خمسون" to 50, "ستين" to 60, "ستون" to 60,
    "سبعين" to 70, "سبعون" to 70, "ثمانين" to 80, "ثمانون" to 80, "تسعين" to 90, "تسعون" to 90,
    "مئه" to 100, "مائه" to 100,
)

private val EN_WORDS: List<String> = EN_NUMBER_WORDS.keys.sortedByDescending { it.length }
private val AR_WORDS: List<String> = AR_NUMBER_WORDS.keys.sortedByDescending { it.length }

private const val MINUTE_UNIT = "(?:minutes?|mins?|دقيقه|دقائق|دقايق|دقيقتين|دقيقتان)"
private const val HOUR_UNIT = "(?:hours?|hrs?|ساعه|ساعات|ساعتان|ساعتين)"

private fun normalize(text: String): String =
    toWesternDigits(text)
        .replace(Regex("[\\u064B-\\u065F\\u0670\\u0640]"), "")
        .replace(Regex("[أإآ]"), "ا")
        .replace("ى", "ي")
        .replace("ة", "ه")
        .replace(Regex("\\s+"), " ")
        .trim()
        .lowercase()

private fun parseWordNumber(token: String?): Int? {
    if (token.isNullOrEmpty()) return null
    if (Regex("^[0-9]+(\\.[0-9]+)?$").matches(token)) return token.toDouble().toInt()
    EN_NUMBER_WORDS[token]?.let { return it }
    AR_NUMBER_WORDS[token]?.let { return it }
    return null
}

private fun numberToken(): String {
    val alternatives = (EN_WORDS + AR_WORDS).joinToString("|")
    return "([0-9]+(?:\\.[0-9]+)?|$alternatives)"
}

private class DurPattern(val regex: Regex, val value: (MatchResult) -> Int?)

/** Returns the spoken duration found in [text], or null. */
fun findDuration(text: String): FoundDuration? {
    val src = normalize(text)
    if (src.isEmpty()) return null
    val n = numberToken()

    val patterns = listOf(
        // English idioms first (longest phrases first)
        DurPattern(Regex("\\b(?:an?\\s+)?hour\\s+and\\s+a\\s+half\\b")) { 90 },
        DurPattern(Regex("\\bhalf\\s+(?:an?\\s+)?hour\\b")) { 30 },
        DurPattern(Regex("\\bquarter\\s+(?:of\\s+an?\\s+)?hour\\b")) { 15 },
        DurPattern(Regex("\\b(?:an?|one)\\s+hour\\b")) { 60 },
        // Arabic idioms (normalised spelling: ساعه، نص، ربع)
        DurPattern(Regex("(?:ساعه\\s+ونص|ساعه\\s+و\\s+نص|ساعه\\s+ونصف|ساعه\\s+و\\s+نصف)")) { 90 },
        DurPattern(Regex("(?:نص\\s+ساعه|نصف\\s+ساعه)")) { 30 },
        DurPattern(Regex("ربع\\s+ساعه")) { 15 },
        // Arabic dual hour without a numeral: "ساعتين" / "ساعتان" = 2 hours
        DurPattern(Regex("(?:^|\\s)(?:ساعتين|ساعتان)(?:\\s|$)")) { 120 },
        // "<n> hours [and <m> minutes]"
        DurPattern(Regex("$n\\s*$HOUR_UNIT(?:\\s*(?:and|و|,)\\s*$n\\s*$MINUTE_UNIT)?")) { m ->
            val h = parseWordNumber(m.groupValues.getOrNull(1))
            val min = if (m.groupValues.getOrNull(2).isNullOrEmpty()) 0 else parseWordNumber(m.groupValues[2])
            if (h == null || min == null) null else h * 60 + min
        },
        // Compound tens (improves on the prototype, which only matched the ones digit):
        // "forty five minutes" = 45, "خمسة وعشرين دقيقة" = 25.
        DurPattern(Regex("\\b(twenty|thirty|forty|fifty|sixty|seventy|eighty|ninety)[\\s-]+(one|two|three|four|five|six|seven|eight|nine)\\s*$MINUTE_UNIT")) { m ->
            (EN_NUMBER_WORDS[m.groupValues[1]] ?: 0) + (EN_NUMBER_WORDS[m.groupValues[2]] ?: 0)
        },
        DurPattern(Regex("(واحد|اثنين|ثلاثه|اربعه|خمسه|سته|سبعه|ثمانيه|تسعه)\\s+و\\s*(عشرين|ثلاثين|اربعين|خمسين|ستين|سبعين|ثمانين|تسعين)\\s+$MINUTE_UNIT")) { m ->
            (AR_NUMBER_WORDS[m.groupValues[1]] ?: 0) + (AR_NUMBER_WORDS[m.groupValues[2]] ?: 0)
        },
        // "<n> minutes"
        DurPattern(Regex("$n\\s*$MINUTE_UNIT")) { m ->
            parseWordNumber(m.groupValues.getOrNull(1))
        },
        // Bare hour word in Arabic: "ساعه" = 60
        DurPattern(Regex("(?:^|\\s)ساعه(?:\\s|$)")) { 60 },
    )

    for (p in patterns) {
        val match = p.regex.find(src) ?: continue
        val minutes = p.value(match)
        if (minutes != null && minutes > 0) {
            return FoundDuration(clampMinutes(minutes), match.range.first, match.range.last + 1)
        }
    }

    // Bare number anywhere ("... for 45", "٤٥")
    val bare = Regex("[0-9]+(?:\\.[0-9]+)?").find(src)
    if (bare != null) {
        val minutes = bare.value.toDouble()
        if (minutes >= 5.0 && minutes <= 120.0) {
            return FoundDuration(clampMinutes(minutes.toInt()), bare.range.first, bare.range.last + 1)
        }
    }
    return null
}

/** Parse a duration from speech; returns minutes (5-120, step 5) or null. */
fun parseDurationFromSpeech(text: String): Int? = findDuration(text)?.minutes

/**
 * Split a transcript into task + optional minutes.
 * "tea on the stove for 10 minutes" -> ("tea on the stove", 10)
 * "شاي على النار لمدة ١٠ دقائق" -> ("شاي على النار", 10)
 */
fun extractTaskAndDuration(text: String): ParsedSpeech {
    val original = text.trim()
    val found = findDuration(original) ?: return ParsedSpeech(original, null)

    var before = original.substring(0, found.start)
    var after = original.substring(found.end)
    before = before.replace(Regex("(?:^|\\s)(?:for|after|لمدة|لمده|في|بعد|خلال|مدة|مده)\\s*$", RegexOption.IGNORE_CASE), "").trim()
    after = after.replace(Regex("^[\\s,،.]+"), "").trim()
    var task = "$before $after".replace(Regex("\\s+"), " ").trim()
    task = task.replace(Regex("[\\s,،-]+$"), "").trim()
    if (task.isEmpty()) task = original
    return ParsedSpeech(task, found.minutes)
}
