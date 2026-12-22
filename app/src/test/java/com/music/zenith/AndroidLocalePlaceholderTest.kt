package com.music.zenith

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** Ensures Thai Android resources cannot silently fall back to English for formatted text. */
class AndroidLocalePlaceholderTest {

    @Test
    fun thaiCatalogue_matchesAndroidKeysAndPlaceholders() {
        val root = File(".").canonicalFile
        val res = File(root, "app/src/main/res")
        val baseFile = File(res, "values/strings.xml")
        val thaiFile = File(res, "values-th/strings.xml")
        assertTrue("Base Android resources must exist", baseFile.isFile)
        assertTrue("Thai Android resources must exist", thaiFile.isFile)

        val base = readEntries(baseFile)
        val thai = readEntries(thaiFile)
        assertEquals("Thai Android catalogue must match base keys", base.keys, thai.keys)

        for ((key, baseValues) in base) {
            val thaiValues = thai.getValue(key)
            assertEquals("Plural quantities for '$key' must match", baseValues.keys, thaiValues.keys)
            for ((quantity, baseValue) in baseValues) {
                assertTrue("Thai resource '$key' must not be blank", thaiValues.getValue(quantity).isNotBlank())
                assertEquals(
                    "Thai resource '$key' ($quantity) must preserve format placeholders",
                    placeholders(baseValue),
                    placeholders(thaiValues.getValue(quantity)),
                )
            }
        }
    }

    private fun readEntries(file: File): Map<String, Map<String, String>> {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val result = linkedMapOf<String, Map<String, String>>()

        val strings = document.getElementsByTagName("string")
        for (i in 0 until strings.length) {
            val element = strings.item(i) as Element
            if (element.getAttribute("translatable") == "false") continue
            result[element.getAttribute("name")] = mapOf("value" to element.textContent)
        }

        val plurals = document.getElementsByTagName("plurals")
        for (i in 0 until plurals.length) {
            val element = plurals.item(i) as Element
            val values = linkedMapOf<String, String>()
            val items = element.getElementsByTagName("item")
            for (j in 0 until items.length) {
                val item = items.item(j) as Element
                values[item.getAttribute("quantity")] = item.textContent
            }
            result[element.getAttribute("name")] = values
        }
        return result
    }

    private fun placeholders(value: String): List<String> =
        Regex("%(?:\\d+\\$)?(?:\\.\\d+)?[sdif]").findAll(value).map { it.value }.sorted().toList()
}
