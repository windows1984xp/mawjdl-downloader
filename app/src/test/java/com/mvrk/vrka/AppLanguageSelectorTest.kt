package com.mvrk.vrka

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class AppLanguageSelectorTest {

    private val expectedEnglishNamesInOrder = listOf("Arabic", "English")

    private val expectedLanguageCodes = listOf("ar", "en")

    @Test
    fun testOnlyArabicAndEnglishAreAvailable() {
        val sorted = LocaleHelper.sortedLanguages
        assertEquals(expectedEnglishNamesInOrder, sorted.map { it.englishName })
        assertEquals(expectedLanguageCodes, sorted.map { it.code })
    }

    @Test
    fun testSystemDefaultIsAvailableAndAtTopOfSupportedLanguages() {
        val supported = LocaleHelper.supportedLanguages
        assertEquals("supportedLanguages must contain System default + 2 languages", 3, supported.size)

        val firstItem = supported.first()
        assertEquals("First item must be System default with empty code", "", firstItem.code)
        assertEquals("System default", firstItem.englishName)

        val remaining = supported.drop(1)
        assertEquals(expectedEnglishNamesInOrder, remaining.map { it.englishName })
    }

    @Test
    fun testDisplayLabelFormatting() {
        // English should display "English", not "English (English)"
        val en = LocaleHelper.sortedLanguages.first { it.code == "en" }
        assertEquals("English", en.displayLabel)

        // Non-English languages should display Native (English)
        val ar = LocaleHelper.sortedLanguages.first { it.code == "ar" }
        assertEquals("العربية (Arabic)", ar.displayLabel)
    }

    @Test
    fun testTagNormalization() {
        assertEquals("ar", LocaleHelper.normalizeTag("ar"))
        assertEquals("en", LocaleHelper.normalizeTag("en"))
        assertEquals("", LocaleHelper.normalizeTag(""))
    }

    @Test
    fun testLocalePersistenceAndSystemDefaultClearing() {
        val fakePrefs = FakeSharedPreferences()
        val fakeContext = FakeContext(fakePrefs)

        // Initial state: System default (empty tag)
        assertEquals("", LocaleHelper.getActiveLanguageTag(fakeContext))
        assertEquals(LocaleHelper.systemDefaultLanguage, LocaleHelper.getActiveLanguage(fakeContext))

        // Set English
        LocaleHelper.setAppLanguage(fakeContext, "en")
        assertEquals("en", LocaleHelper.getActiveLanguageTag(fakeContext))
        assertEquals("English", LocaleHelper.getActiveLanguage(fakeContext).englishName)

        // Set Arabic
        LocaleHelper.setAppLanguage(fakeContext, "ar")
        assertEquals("ar", LocaleHelper.getActiveLanguageTag(fakeContext))
        assertEquals("Arabic", LocaleHelper.getActiveLanguage(fakeContext).englishName)

        // Set System default (clear override)
        LocaleHelper.setAppLanguage(fakeContext, "")
        assertEquals("", LocaleHelper.getActiveLanguageTag(fakeContext))
        assertEquals(LocaleHelper.systemDefaultLanguage, LocaleHelper.getActiveLanguage(fakeContext))
    }

    @Test
    fun testResourceDirectoriesAndLocalesConfigParity() {
        val resDir = File("src/main/res").takeIf { it.exists() }
            ?: File("app/src/main/res").takeIf { it.exists() }
            ?: File(System.getProperty("user.dir"), "app/src/main/res")

        assertTrue("res directory must exist at $resDir", resDir.exists())

        val expectedQualifiers = listOf(
            "values", // default (en)
            "values-ar",
        )

        for (q in expectedQualifiers) {
            val qDir = File(resDir, q)
            assertTrue("Resource directory $q must exist", qDir.exists())
            val stringsFile = File(qDir, "strings.xml")
            assertTrue("strings.xml must exist in $q", stringsFile.exists())
        }

        // Verify locales_config.xml
        val localesConfigFile = File(resDir, "xml/locales_config.xml")
        assertTrue("locales_config.xml must exist", localesConfigFile.exists())

        val docBuilder = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        val doc = docBuilder.parse(localesConfigFile)
        val localeNodes = doc.getElementsByTagName("locale")
        val declaredLocales = mutableListOf<String>()
        for (i in 0 until localeNodes.length) {
            val element = localeNodes.item(i) as Element
            declaredLocales.add(element.getAttribute("android:name"))
        }

        val requiredLocaleNames = listOf("en", "ar")
        for (req in requiredLocaleNames) {
            assertTrue("locales_config.xml must declare $req", declaredLocales.contains(req))
        }
    }

    @Test
    fun testSettingsScreenContainsLanguageSelectorInAppearanceSection() {
        fun resolveRepoFile(relativePath: String): File =
            File(relativePath.removePrefix("app/")).takeIf { it.exists() }
                ?: File(relativePath).takeIf { it.exists() }
                ?: File(System.getProperty("user.dir"), relativePath)

        val settingsScreenFile = resolveRepoFile("app/src/main/java/com/mvrk/vrka/SettingsScreen.kt")
        val appearanceFile = resolveRepoFile("app/src/main/java/com/mvrk/vrka/settings/SettingsAppearanceSection.kt")
        val registryFile = resolveRepoFile("app/src/main/java/com/mvrk/vrka/settings/SettingsRegistry.kt")

        assertTrue("SettingsScreen.kt must exist at $settingsScreenFile", settingsScreenFile.exists())
        assertTrue("SettingsAppearanceSection.kt must exist at $appearanceFile", appearanceFile.exists())
        assertTrue("SettingsRegistry.kt must exist at $registryFile", registryFile.exists())

        val screenContent = settingsScreenFile.readText()
        val appearanceContent = appearanceFile.readText()
        val registryContent = registryFile.readText()

        // 1. Appearance and language category precedes Components and updates in SettingsRegistry and SettingsScreen,
        //    and Font precedes App language in SettingsAppearanceSection.
        val appearanceCatIdx = registryContent.indexOf("APPEARANCE_LANGUAGE(")
        val componentsCatIdx = registryContent.indexOf("COMPONENTS_UPDATES(", appearanceCatIdx)
        assertTrue("APPEARANCE_LANGUAGE must appear before COMPONENTS_UPDATES in SettingsRegistry", appearanceCatIdx in 0..<componentsCatIdx)

        val appearanceIdx = screenContent.indexOf("SettingsCategoryId.APPEARANCE_LANGUAGE")
        val componentsIdx = screenContent.indexOf("SettingsCategoryId.COMPONENTS_UPDATES", appearanceIdx)
        assertTrue("APPEARANCE_LANGUAGE must appear before COMPONENTS_UPDATES in SettingsScreen", appearanceIdx in 0..<componentsIdx)

        val fontIdx = appearanceContent.indexOf("pref_font")
        val langIdx = appearanceContent.indexOf("pref_app_language", fontIdx)
        assertTrue("pref_font must appear before pref_app_language", fontIdx in 0..<langIdx)

        // 2. Choice row opens the language selector dialog
        assertTrue("SettingsAppearanceSection must use SettingsChoiceRow for App language", appearanceContent.contains("SettingsChoiceRow"))
        assertTrue("SettingsAppearanceSection must contain showLanguageDialog", appearanceContent.contains("showLanguageDialog"))

        // 3. System default in separate row and sorted languages list are used
        assertTrue("SettingsAppearanceSection must reference pref_system_default", appearanceContent.contains("pref_system_default"))
        assertTrue("SettingsAppearanceSection must reference LocaleHelper.sortedLanguages", appearanceContent.contains("LocaleHelper.sortedLanguages"))
        assertTrue("SettingsAppearanceSection must call LocaleHelper.setAppLanguage", appearanceContent.contains("LocaleHelper.setAppLanguage"))
    }

    @Test
    fun testLongLanguageLabelsLayoutConstraintsAndAlignment() {
        // Verify layout implementation in SettingsAppearanceSection.kt prevents long labels from pushing radio buttons
        val appearanceFile = File("src/main/java/com/mvrk/vrka/settings/SettingsAppearanceSection.kt").takeIf { it.exists() }
            ?: File("app/src/main/java/com/mvrk/vrka/settings/SettingsAppearanceSection.kt").takeIf { it.exists() }
            ?: File(System.getProperty("user.dir"), "app/src/main/java/com/mvrk/vrka/settings/SettingsAppearanceSection.kt")

        val content = appearanceFile.readText()
        val dialogStart = content.indexOf("if (showLanguageDialog) {")
        val dialogEnd = content.indexOf("confirmButton = {},", dialogStart)
        val dialogCode = content.substring(dialogStart, dialogEnd)

        // 1. Must use weight(1f) and widthIn(min = 0.dp) on text so it wraps naturally
        assertTrue("Language dialog text must use weight(1f) to prevent pushing radio buttons", dialogCode.contains(".weight(1f)"))
        assertTrue("Language dialog text must use widthIn(min = 0.dp) to allow natural wrapping", dialogCode.contains(".widthIn(min = 0.dp)"))

        // 2. Must use fixed-size trailing container for RadioButton
        assertTrue("Language dialog must provide fixed-size 24.dp container for RadioButton", dialogCode.contains("Box(\n                                        modifier = Modifier.size(24.dp)") || dialogCode.contains("Modifier.size(24.dp)"))

        // 3. Must use vrkaSelectable (which clips press highlight and calls selectable with Role.RadioButton)
        assertTrue("Language dialog row must use vrkaSelectable modifier", dialogCode.contains(".vrkaSelectable("))
        assertTrue("Language dialog row must declare Role.RadioButton", dialogCode.contains("role = Role.RadioButton"))

        // 4. Must use fillMaxWidth() on option rows
        assertTrue("Language dialog row must occupy fillMaxWidth()", dialogCode.contains(".fillMaxWidth()"))
    }

    // --- Fake Test Fixtures ---

    private class FakeContext(private val prefs: SharedPreferences) : ContextWrapper(null) {
        override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences = prefs
        override fun getApplicationContext(): Context = this
    }

    private class FakeSharedPreferences : SharedPreferences {
        private val data = mutableMapOf<String, Any>()

        override fun getAll(): MutableMap<String, *> = data.toMutableMap()
        override fun getString(key: String?, defValue: String?): String? = data[key] as? String ?: defValue
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            @Suppress("UNCHECKED_CAST") (data[key] as? MutableSet<String> ?: defValues)
        override fun getInt(key: String?, defValue: Int): Int = data[key] as? Int ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = data[key] as? Long ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = data[key] as? Float ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = data[key] as? Boolean ?: defValue
        override fun contains(key: String?): Boolean = data.containsKey(key)
        override fun edit(): SharedPreferences.Editor = FakeEditor(data)
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

        private class FakeEditor(private val storage: MutableMap<String, Any>) : SharedPreferences.Editor {
            private val pending = mutableMapOf<String, Any?>()

            override fun putString(key: String?, value: String?): SharedPreferences.Editor {
                if (key != null) {
                    if (value == null) pending[key] = null else pending[key] = value
                }
                return this
            }
            override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor {
                if (key != null) {
                    if (values == null) pending[key] = null else pending[key] = values
                }
                return this
            }
            override fun putInt(key: String?, value: Int): SharedPreferences.Editor {
                if (key != null) pending[key] = value
                return this
            }
            override fun putLong(key: String?, value: Long): SharedPreferences.Editor {
                if (key != null) pending[key] = value
                return this
            }
            override fun putFloat(key: String?, value: Float): SharedPreferences.Editor {
                if (key != null) pending[key] = value
                return this
            }
            override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor {
                if (key != null) pending[key] = value
                return this
            }
            override fun remove(key: String?): SharedPreferences.Editor {
                if (key != null) pending[key] = null
                return this
            }
            override fun clear(): SharedPreferences.Editor {
                storage.clear()
                pending.clear()
                return this
            }
            override fun commit(): Boolean {
                apply()
                return true
            }
            override fun apply() {
                for ((k, v) in pending) {
                    if (v == null) {
                        storage.remove(k)
                    } else {
                        storage[k] = v
                    }
                }
                pending.clear()
            }
        }
    }
}
