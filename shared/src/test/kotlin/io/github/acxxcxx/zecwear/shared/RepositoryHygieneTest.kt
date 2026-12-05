package io.github.acxxcxx.zecwear.shared

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Fails when a source file in the repository contains personal data: local
 * user-home paths or e-mail addresses other than GitHub noreply ones.
 */
class RepositoryHygieneTest {
    private val skippedDirs = setOf(".git", ".gradle", "build", ".idea", ".kotlin")
    private val textExtensions =
        setOf("kt", "kts", "java", "xml", "toml", "properties", "md", "yml", "yaml", "txt", "pro", "json", "bat", "")

    private val patterns =
        listOf(
            Regex("""[A-Za-z]:\\+Users\\+[^\\\s]+""") to "Windows user path",
            Regex("""/(home|Users)/[a-z0-9_.-]+/""") to "Unix user path",
            Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""") to "e-mail address",
        )

    private val allowedEmailSuffixes = listOf("@users.noreply.github.com")

    @Test
    fun noPersonalDataInTree() {
        val root =
            System.getProperty("zecwear.rootDir")?.let(::File)
                ?: fail("zecwear.rootDir system property is not set")
        val problems = mutableListOf<String>()
        root
            .walkTopDown()
            .onEnter { it.name !in skippedDirs }
            .filter { it.isFile && it.extension in textExtensions && it.name != "LICENSE" }
            .forEach { file ->
                file.readLines().forEachIndexed { index, line ->
                    for ((regex, label) in patterns) {
                        regex.findAll(line).forEach { match ->
                            val allowed = allowedEmailSuffixes.any { match.value.endsWith(it) }
                            if (!allowed) {
                                problems += "${file.relativeTo(root)}:${index + 1}: $label"
                            }
                        }
                    }
                }
            }
        assertTrue(problems.isEmpty(), "Personal data found:\n" + problems.joinToString("\n"))
    }
}
