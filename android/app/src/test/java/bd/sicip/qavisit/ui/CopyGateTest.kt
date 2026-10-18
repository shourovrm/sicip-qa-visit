// copy gate: docs/copy.md banned words and docs/design-system-android.md "Gates". scans string literals only.
package bd.sicip.qavisit.ui

import org.junit.Assert.assertTrue
import org.junit.Test

class CopyGateTest {
    private val stringLiteral = Regex(""""((?:[^"\\]|\\.)*)"""")
    private val templateExpression = Regex("""\$\{[^}]*}|\$\w+""")
    private val bannedWords = listOf(
        Regex("""\bplease\b""", RegexOption.IGNORE_CASE),
        Regex("""\binvalid\b""", RegexOption.IGNORE_CASE),
        Regex("""\bSMTP\b""", RegexOption.IGNORE_CASE),
        Regex("""\btrip\b""", RegexOption.IGNORE_CASE),
        Regex("""\blog in\b""", RegexOption.IGNORE_CASE),
        Regex("""\blogin\b""", RegexOption.IGNORE_CASE),
        Regex("""\blog out\b""", RegexOption.IGNORE_CASE),
        Regex("""\blegs\b""", RegexOption.IGNORE_CASE),
        Regex("""latest_version"""),
        Regex("""apk_url"""),
        Regex("""view-only""", RegexOption.IGNORE_CASE),
        Regex("""ad-hoc""", RegexOption.IGNORE_CASE),
        Regex("""on/after""", RegexOption.IGNORE_CASE),
        Regex("""tour\(s\)""", RegexOption.IGNORE_CASE),
        Regex("""read-only""", RegexOption.IGNORE_CASE),
        Regex("""sub-option""", RegexOption.IGNORE_CASE),
    )
    private val bannedSubstrings = listOf("↗", "Forgot password?", "We'll", " -- ", " — ", "--")
    private val allowedUppercase = setOf("SICIP", "TA/DA", "TADA", "TMS", "PDF", "APK", "URL", "QA", "API", "AM", "PM")
    private val uppercaseWord = Regex("""^[A-Z][A-Z/]+$""")

    private fun hasShoutingText(literal: String): Boolean {
        val words = literal.trim().split(Regex("""\s+""")).filter { it.isNotEmpty() }
        val shouting = words.filter { uppercaseWord.matches(it) && it !in allowedUppercase }
        if (words.size == 1) return shouting.isNotEmpty() && words[0].length >= 5
        return words.size >= 2 && shouting.size == words.size
    }

    // navigation routes such as "trip/{tripId}" are identifiers, not visible text
    private val routeLiteral = Regex("""^[a-z_]+[/?][^ ]*$""")

    private fun violatesCopyRules(raw: String): Boolean {
        if (routeLiteral.matches(raw)) return false
        // `${trip.startedAt}` is code, not words the officer reads
        val literal = raw.replace(templateExpression, " ").trim()
        return bannedWords.any { it.containsMatchIn(literal) } ||
            bannedSubstrings.any { it in literal } ||
            hasShoutingText(literal)
    }

    @Test
    fun uiStringLiteralsFollowTheCopyRules() {
        val violations = mutableListOf<String>()
        for (line in UiSourceScanner.codeLines()) {
            val trimmed = line.text.trimStart()
            if (trimmed.startsWith("import ") || trimmed.startsWith("@")) continue
            val hit = stringLiteral.findAll(line.text).any { violatesCopyRules(it.groupValues[1]) }
            if (hit) violations += "${line.path}:${line.lineNumber}  ${line.text.trim()}"
        }
        assertTrue("Copy gate violations (${violations.size}):\n" + violations.joinToString("\n"), violations.isEmpty())
    }
}
