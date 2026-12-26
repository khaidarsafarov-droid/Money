package com.example.money.ui.util

import com.example.money.domain.model.DebtType
import com.example.money.domain.model.Debtor
import com.example.money.domain.premium.PoliteReminderTemplates
import com.example.money.domain.premium.ReminderLanguage
import com.example.money.domain.premium.ReminderTone
import com.example.money.domain.util.DebtAdvisorTemplates
import com.example.money.domain.util.DebtExtraPaymentEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

class LocalizationAuditTest {

    private data class StringEntry(val value: String, val translatable: Boolean)

    private fun resDir(): File {
        val candidates = listOf(
            File("src/main/res"),
            File("app/src/main/res"),
        )
        return candidates.first { it.isDirectory }
    }

    private fun parseStringsXml(file: File): Pair<Map<String, StringEntry>, List<String>> {
        val factory = DocumentBuilderFactory.newInstance()
        val doc = factory.newDocumentBuilder().parse(file)
        val nodes = doc.getElementsByTagName("string")
        val map = LinkedHashMap<String, StringEntry>()
        val duplicates = mutableListOf<String>()
        for (i in 0 until nodes.length) {
            val el = nodes.item(i) as Element
            val name = el.getAttribute("name")
            val translatable = el.getAttribute("translatable") != "false"
            val value = el.textContent.orEmpty()
            if (map.containsKey(name)) {
                duplicates += name
            } else {
                map[name] = StringEntry(value, translatable)
            }
        }
        return map to duplicates
    }

    private fun parsePluralNames(file: File): Set<String> {
        val factory = DocumentBuilderFactory.newInstance()
        val doc = factory.newDocumentBuilder().parse(file)
        val nodes = doc.getElementsByTagName("plurals")
        val names = LinkedHashSet<String>()
        for (i in 0 until nodes.length) {
            val el = nodes.item(i) as Element
            names += el.getAttribute("name")
        }
        return names
    }

    private fun formatSpecifiers(value: String): List<String> {
        val cleaned = value.replace("%%", "")
        val regex = Regex("%(\\d+\\$)?[-#+ 0,(]*\\d*(\\.\\d+)?[a-zA-Z]")
        return regex.findAll(cleaned).map { it.value }.sorted().toList()
    }

    @Test
    fun allLocalesHaveFullStringAndPluralParity() {
        val res = resDir()
        val baseFile = File(res, "values/strings.xml")
        assertTrue("Base values/strings.xml must exist", baseFile.isFile)
        val (baseStrings, baseDups) = parseStringsXml(baseFile)
        assertTrue("Duplicate keys in values/strings.xml: $baseDups", baseDups.isEmpty())
        val basePlurals = parsePluralNames(baseFile)

        val locales = listOf("values-en", "values-ru", "values-tg")
        for (localeFolder in locales) {
            val file = File(res, "$localeFolder/strings.xml")
            assertTrue("$localeFolder/strings.xml must exist", file.isFile)
            val (strings, dups) = parseStringsXml(file)
            assertTrue("Duplicate keys in $localeFolder: $dups", dups.isEmpty())

            val missing = mutableListOf<String>()
            val empty = mutableListOf<String>()
            val formatMismatches = mutableListOf<String>()

            for ((key, baseEntry) in baseStrings) {
                if (!baseEntry.translatable) continue
                val other = strings[key]
                if (other == null) {
                    missing += key
                    continue
                }
                if (other.value.isBlank()) {
                    empty += key
                }
                val baseSpecs = formatSpecifiers(baseEntry.value)
                val otherSpecs = formatSpecifiers(other.value)
                if (baseSpecs != otherSpecs) {
                    formatMismatches += "$key: base=$baseSpecs vs $localeFolder=$otherSpecs"
                }
            }

            val extra = strings.keys.filter { !baseStrings.containsKey(it) }
            assertTrue("Missing keys in $localeFolder: $missing", missing.isEmpty())
            assertTrue("Extra keys in $localeFolder: $extra", extra.isEmpty())
            assertTrue("Empty strings in $localeFolder: $empty", empty.isEmpty())
            assertTrue("Format specifier mismatches in $localeFolder: $formatMismatches", formatMismatches.isEmpty())

            val plurals = parsePluralNames(file)
            assertEquals("Plurals parity mismatch in $localeFolder", basePlurals, plurals)

            if (localeFolder == "values-tg") {
                val russianLetters = strings.entries
                    .filter { (_, entry) -> entry.value.any { it in setOf('ы', 'Ы', 'щ', 'Щ', 'ь', 'Ь') } }
                    .map { it.key }
                assertTrue("Unexpected Russian-only letters in values-tg: $russianLetters", russianLetters.isEmpty())
            }
        }
    }

    @Test
    fun politeReminderTemplatesSupportAllThreeLanguagesCleanly() {
        assertEquals(ReminderLanguage.TAJIK, ReminderLanguage.forLocale(Locale.forLanguageTag("tg-TJ")))
        assertEquals(ReminderLanguage.ENGLISH, ReminderLanguage.forLocale(Locale.US))
        assertEquals(ReminderLanguage.RUSSIAN, ReminderLanguage.forLocale(Locale.forLanguageTag("ru-RU")))

        for (lang in ReminderLanguage.entries) {
            for (tone in ReminderTone.entries) {
                val rendered = PoliteReminderTemplates.render(
                    tone = tone,
                    language = lang,
                    name = "Ali",
                    balance = "100 TJS",
                    dueDate = "01.01.2027",
                )
                assertTrue(rendered.contains("Ali"))
                assertTrue(rendered.contains("100 TJS"))
                assertTrue(rendered.contains("01.01.2027"))
                assertFalse("Tajik business template must not use Uzbek 'Ҳурматли'", rendered.contains("Ҳурматли"))
            }
        }
        val tgBusiness = PoliteReminderTemplates.render(
            ReminderTone.BUSINESS,
            ReminderLanguage.TAJIK,
            "Ali",
            "100 TJS",
            "01.01.2027",
        )
        assertTrue(tgBusiness.contains("Муҳтарам"))
    }

    @Test
    fun debtExtraPaymentAndAdvisorLocalizeForEnTgRu() {
        val now = 1_700_000_000_000L
        val debtor = Debtor(
            id = 1L,
            name = "Test",
            targetAmountCents = 100_000L,
            dateGiven = now,
            dateDue = now + 180L * 86_400_000L,
            debtType = DebtType.DEBTOR,
        )
        val enImpact = DebtExtraPaymentEngine.calculateImpact(debtor, 5_000L, now, Locale.US)
        val tgImpact = DebtExtraPaymentEngine.calculateImpact(debtor, 5_000L, now, Locale.forLanguageTag("tg-TJ"))
        val ruImpact = DebtExtraPaymentEngine.calculateImpact(debtor, 5_000L, now, Locale.forLanguageTag("ru-RU"))

        assertFalse("English extra hint must not contain Cyrillic: ${enImpact.hint}", enImpact.hint.any { it in '\u0400'..'\u04FF' })
        assertTrue("Tajik extra hint should be non-blank", tgImpact.hint.isNotBlank())
        assertTrue("Russian extra hint should be non-blank", ruImpact.hint.isNotBlank())

        val enAdvice = DebtAdvisorTemplates.buildReply("motivation", listOf(debtor), now = now, locale = Locale.US)
        val tgAdvice = DebtAdvisorTemplates.buildReply("motivation", listOf(debtor), now = now, locale = Locale.forLanguageTag("tg-TJ"))
        assertFalse("English advisor reply must not contain Cyrillic: $enAdvice", enAdvice.any { it in '\u0400'..'\u04FF' })
        assertTrue("Tajik advisor reply should contain Tajik text", tgAdvice.contains("қарз"))
    }
}
