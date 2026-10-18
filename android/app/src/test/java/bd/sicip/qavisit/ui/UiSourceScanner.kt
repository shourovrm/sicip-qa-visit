// shared by the design and copy gates: finds ui/**/*.kt sources (minus ui/theme), comments blanked.
package bd.sicip.qavisit.ui

import java.io.File

data class SourceLine(val path: String, val lineNumber: Int, val text: String)

object UiSourceScanner {
    private fun findMainJavaDir(): File {
        var directory: File? = File(System.getProperty("user.dir")).absoluteFile
        while (directory != null) {
            val direct = File(directory, "src/main/java")
            if (direct.isDirectory) return direct
            val nested = File(directory, "app/src/main/java")
            if (nested.isDirectory) return nested
            directory = directory.parentFile
        }
        error("app/src/main/java not found from ${System.getProperty("user.dir")}")
    }

    fun uiSourceFiles(): List<File> =
        findMainJavaDir().walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .filter { "/ui/" in it.invariantSeparatorsPath }
            .filter { "/ui/theme/" !in it.invariantSeparatorsPath }
            .sortedBy { it.path }
            .toList()

    // blank out // and /* */ comments but keep line numbers; quotes are respected so "//" in a URL survives
    fun stripComments(source: String): String {
        val output = StringBuilder()
        var index = 0
        var inString = false
        var blockDepth = 0
        while (index < source.length) {
            val char = source[index]
            val next = source.getOrNull(index + 1)
            when {
                blockDepth > 0 -> {
                    if (char == '*' && next == '/') { blockDepth--; index++ }
                    else if (char == '/' && next == '*') { blockDepth++; index++ }
                    else if (char == '\n') output.append('\n')
                }
                inString -> {
                    output.append(char)
                    if (char == '\\' && next != null) { output.append(next); index++ }
                    else if (char == '"') inString = false
                }
                char == '"' -> { inString = true; output.append(char) }
                char == '/' && next == '/' -> {
                    while (index < source.length && source[index] != '\n') index++
                    continue
                }
                char == '/' && next == '*' -> { blockDepth = 1; index++ }
                else -> output.append(char)
            }
            index++
        }
        return output.toString()
    }

    fun codeLines(): List<SourceLine> =
        uiSourceFiles().flatMap { file ->
            stripComments(file.readText()).lines().mapIndexed { index, text ->
                SourceLine(file.path.substringAfter("app/src/main/java/"), index + 1, text)
            }
        }
}
