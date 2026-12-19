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
        assertTrue(config.contains("""applicationId = "dev.dkarski.chessclock"""".trim()))
        assertTrue(config.contains("""if (project.hasProperty("testInstall")) ".test" else ".debug""""))
        assertTrue(File("../scripts/store_shots_config.py").readText()
            .contains("APP = 'dev.dkarski.chessclock.test'"))
    }

    // behavior: app.catalog
    @Test fun `project checks are discoverable by ID`() {
        val rows = File("../ACCEPTANCE.md").readLines()
        for (id in listOf("app.bootstrap", "app.catalog")) {
            assertTrue(id, rows.any { it.startsWith("| $id |") && it.contains("| jvm | ProjectTest.") })
        }
    }
}
