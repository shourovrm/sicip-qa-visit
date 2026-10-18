// design gate: docs/design-system-android.md "Gates". fails with path:line  snippet per violation.
package bd.sicip.qavisit.ui

import org.junit.Assert.assertTrue
import org.junit.Test

class DesignGateTest {
    private val allowedDp = setOf(0.0, 1.0, 2.0, 4.0, 6.0, 10.0, 12.0, 20.0)
    private val dpLiteral = Regex("""(\d+(?:\.\d+)?)\.dp\b""")
    private val bannedPatterns = listOf(
        Regex("""\b\d+(?:\.\d+)?f?\.sp\b""") to ".sp literal",
        Regex("""\bfontSize\s*=""") to "fontSize =",
        Regex("""Color\(0x""") to "Color(0x",
        Regex("""RoundedCornerShape\(""") to "RoundedCornerShape(",
        Regex("""\.size\(44\.dp\)""") to ".size(44.dp)",
        Regex("""\.height\((32|36|44)\.dp\)""") to ".height(32/36/44.dp)",
    )

    private fun isAllowedDp(value: Double): Boolean =
        value in allowedDp || (value % 8.0 == 0.0)

    @Test
    fun uiSourcesFollowTheDesignSystem() {
        val violations = mutableListOf<String>()
        for (line in UiSourceScanner.codeLines()) {
            if (line.text.trimStart().startsWith("import ")) continue
            // Home's upcoming card keeps its 32dp pill buttons on purpose (user decision 2026-10-18)
            val heightExempt = line.path.endsWith("ui/home/HomeScreen.kt") && ".height(32.dp)" in line.text
            if (heightExempt) continue
            dpLiteral.findAll(line.text).forEach { match ->
                if (!isAllowedDp(match.groupValues[1].toDouble())) {
                    violations += "${line.path}:${line.lineNumber}  ${line.text.trim()}"
                }
            }
            bannedPatterns.forEach { (pattern, _) ->
                if (pattern.containsMatchIn(line.text)) {
                    violations += "${line.path}:${line.lineNumber}  ${line.text.trim()}"
                }
            }
        }
        val distinct = violations.distinct()
        assertTrue("Design gate violations (${distinct.size}):\n" + distinct.joinToString("\n"), distinct.isEmpty())
    }
}
