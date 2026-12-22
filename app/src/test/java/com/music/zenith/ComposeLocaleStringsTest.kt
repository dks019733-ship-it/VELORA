package com.music.zenith

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Compose Multiplatform resources must have a complete Thai catalogue.
 * Missing keys silently fall back to English, producing mixed-language screens.
 */
class ComposeLocaleStringsTest {

    @Test
    fun thaiComposeCatalogue_matchesBaseKeysAndPlaceholders() {
        val root = File(".").canonicalFile
        val resources = File(root, "sharedUi/src/commonMain/composeResources")
        val baseFile = File(resources, "values/strings.xml")
        val thaiFile = File(resources, "values-th/strings.xml")

        assertTrue("Base Compose string catalogue must exist", baseFile.isFile)
        assertTrue("Thai Compose string catalogue must exist", thaiFile.isFile)

        val base = parse(baseFile)
        val thai = parse(thaiFile)
        val baseEntries = entries(base)
        val thaiEntries = entries(thai)

        assertEquals(
            "Thai Compose catalogue must contain exactly the base resource keys",
            baseEntries.keys,
            thaiEntries.keys,
        )

        for ((key, baseValue) in baseEntries) {
            val thaiValue = thaiEntries.getValue(key)
            assertTrue("Thai Compose resource '$key' must not be blank", thaiValue.isNotBlank())
            assertEquals(
                "Thai Compose resource '$key' must preserve formatting placeholders",
                placeholders(baseValue),
                placeholders(thaiValue),
            )
        }
    }

    private fun parse(file: File) =
        DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)

    private fun entries(document: org.w3c.dom.Document): Map<String, String> {
        val result = linkedMapOf<String, String>()
        val nodes = document.getElementsByTagName("string")
        for (i in 0 until nodes.length) {
            val element = nodes.item(i) as Element
            result[element.getAttribute("name")] = element.textContent
        }
        return result
    }

    private fun placeholders(value: String): List<String> =
        Regex("%(?:\\d+\\$)?(?:\\.\\d+)?[sdif]").findAll(value).map { it.value }.sorted().toList()
}
