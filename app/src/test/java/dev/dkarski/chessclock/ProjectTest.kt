package dev.dkarski.chessclock

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.xpath.XPathFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectTest {
    private fun resource(path: String, query: String): String {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File("src/main/res/$path.xml"))
        return XPathFactory.newInstance().newXPath().evaluate(query, document)
    }

    // behavior: app.bootstrap
    @Test fun `ChessClock has a separate test install`() {
        assertEquals("ChessClock", resource("values/strings", "/resources/string[@name='app_name']"))
        val config = File("build.gradle.kts").readText()
        assertTrue(config.contains("""applicationId = "dev.dkarski.chessclock""""))
        assertTrue(config.contains("""if (project.hasProperty("testInstall")) ".test" else ".debug""""))
        assertTrue(File("../scripts/store_shots_config.py").readText()
            .contains("APP = 'dev.dkarski.chessclock.test'"))
    }

    // behavior: app.catalog
    @Test fun `project checks are discoverable by ID`() {
        val rows = File("../ACCEPTANCE.md").readLines()
        for (id in listOf("app.bootstrap", "app.catalog", "app.icon")) {
            assertTrue(id, rows.any { it.startsWith("| $id |") && it.contains("| jvm | ProjectTest.") })
        }
    }

    // behavior: app.icon
    @Test fun `launcher and monochrome share the clock face`() {
        val icon = "mipmap-anydpi/ic_launcher"
        fun layer(name: String) = resource(icon, "/adaptive-icon/$name/@*[local-name()='drawable']")
        assertEquals("@drawable/ic_launcher_foreground", layer("foreground"))
        assertEquals("@drawable/ic_launcher_monochrome", layer("monochrome"))
        fun paths(name: String): List<String> {
            val vector = "drawable/ic_launcher_$name"
            val count = resource(vector, "count(//path)").toInt()
            return (1..count).map { resource(vector, "(//path)[$it]/@*[local-name()='pathData']") }
        }
        val mark = paths("monochrome")
        assertTrue(mark.isNotEmpty() && mark.all { it.isNotBlank() })
        assertEquals(mark, paths("foreground").drop(2)) // White backing and frame
    }
}
