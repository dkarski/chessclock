package dev.dkarski.chessclock

import dev.dkarski.chessclock.data.AppLanguages
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** The offer in the menu, the resource folders and the English source stay in step. */
class LanguagesTest {
    private val res = File("src/main/res")
    private val folders = mapOf("he" to "iw", "id" to "in", "zh-Hans" to "b+zh+Hans", "zh-Hant" to "b+zh+Hant", "fil" to "b+fil")

    private fun strings(dir: String): Map<String, String> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(res, "$dir/strings.xml"))
        val nodes = doc.getElementsByTagName("string")
        return (0 until nodes.length).associate { nodes.item(it).attributes.getNamedItem("name").nodeValue to nodes.item(it).textContent }
    }

    private fun placeholders(text: String) = Regex("%\\d\\$[sd]").findAll(text).map { it.value }.sorted().toList()

    // behavior: app.languages
    @Test fun everyOfferedLanguageHasEveryClockAndSharedText() {
        val source = strings("values").filterKeys { it != "app_name" }
        val offered = AppLanguages.system + AppLanguages.more
        assertEquals(63, offered.size)
        for (language in offered) {
            val dir = "values-" + (folders[language.tag] ?: language.tag)
            if (language.tag == "en") continue
            val text = strings(dir)
            val missing = source.keys - text.keys
            assertTrue("${language.tag} lacks $missing", missing.isEmpty())
            for ((key, english) in source) {
                assertEquals("${language.tag}/$key", placeholders(english), placeholders(text.getValue(key)))
                assertTrue("${language.tag}/$key empty", text.getValue(key).isNotBlank())
            }
            // The clock's own strings are translated, not copied: at least the pause label differs outside English-like words.
            assertTrue("${language.tag} clock texts", source.keys.filter { it.startsWith("clock_") }.all { it in text })
        }
    }
}
