package com.music.zenith

import com.music.zenith.ui.components.SUPPORTED_LANGUAGES
import com.music.zenith.ui.components.languageDisplayNameRes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class LocalizationTest {

    @Test
    fun supportedLanguages_haveValidDisplayNames() {
        assertTrue("English must remain available", SUPPORTED_LANGUAGES.any { it.tag == "en" })
        assertEquals(R.string.english, languageDisplayNameRes("en"))
        assertEquals(
            "Language tags must not be duplicated",
            SUPPORTED_LANGUAGES.size,
            SUPPORTED_LANGUAGES.map { it.tag }.distinct().size,
        )
    }

    @Test
    fun localesConfig_matchesSupportedLanguages() {
        val projectRoot = File(".").canonicalFile
        val resDir = if (File(projectRoot, "app/src/main/res").exists()) {
            File(projectRoot, "app/src/main/res")
        } else {
            File(projectRoot, "src/main/res")
        }
        val localesConfigFile = File(resDir, "xml/locales_config.xml")
        assertTrue("locales_config.xml must exist", localesConfigFile.exists())

        val factory = DocumentBuilderFactory.newInstance()
        val doc = factory.newDocumentBuilder().parse(localesConfigFile)
        val localeNodes = doc.getElementsByTagName("locale")

        val configuredLocales = mutableSetOf<String>()
        for (i in 0 until localeNodes.length) {
            val node = localeNodes.item(i)
            val name = node.attributes.getNamedItem("android:name")?.nodeValue
            if (name != null) configuredLocales.add(name)
        }

        val supportedTags = SUPPORTED_LANGUAGES.map { it.tag }.toSet()
        assertEquals(
            "System locale config must exactly match languages offered in the app",
            supportedTags,
            configuredLocales,
        )
    }
}
