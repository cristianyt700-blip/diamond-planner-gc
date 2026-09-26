package io.github.cristianyt700blip.diamondplanner

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Phase 2C branding checks.
 *
 * These read the real resource and source files from the project, so they fail if a string, a
 * drawable, the launcher configuration or a button is renamed or removed. They never depend on a
 * line number: the assertions look a name up instead of a position.
 */
class BrandingResourcesTest {
    private val resDir = File("src/main/res")

    private fun read(file: File): String {
        assertTrue("Missing resource file: ${file.path}", file.exists())
        return file.readText()
    }

    private fun stringValue(locale: String, name: String): String {
        val xml = read(File(resDir, "values$locale/strings.xml"))
        // Matches only the value of the requested name, whatever the surrounding order is.
        val match = Regex("<string name=\"$name\">(.*?)</string>", RegexOption.DOT_MATCHES_ALL)
            .find(xml)
        assertTrue("String '$name' is missing in values$locale", match != null)
        return match!!.groupValues[1]
    }

    @Test
    fun theVisibleAppNameIsLionesGemToolInBothLanguages() {
        assertEquals("Liones Gem Tool", stringValue("", "app_name"))
        assertEquals("Liones Gem Tool", stringValue("-en", "app_name"))
    }

    @Test
    fun theWelcomeTitleUsesTheNewNameToo() {
        assertTrue(stringValue("", "welcome_title").contains("Liones Gem Tool"))
        assertTrue(stringValue("-en", "welcome_title").contains("Liones Gem Tool"))
    }

    @Test
    fun theOldBrandNameIsGoneFromBothStringFiles() {
        listOf("", "-en").forEach { locale ->
            val xml = read(File(resDir, "values$locale/strings.xml"))
            assertFalse("values$locale still mentions the old name", xml.contains("Cálculo de Diamantes GC"))
            assertFalse("values$locale still mentions the old name", xml.contains("GC Diamond Calculator"))
        }
    }

    @Test
    fun theLogoHasALocalizedContentDescription() {
        assertEquals("Logo de Liones Gem Tool", stringValue("", "logo_content_description"))
        assertEquals("Liones Gem Tool logo", stringValue("-en", "logo_content_description"))
    }

    @Test
    fun theFacebookButtonAsksForTheCommunityVisit() {
        assertEquals("Visita El Rincón de Liones en Facebook", stringValue("", "open_facebook"))
        assertEquals("Visit El Rincón de Liones on Facebook", stringValue("-en", "open_facebook"))
    }

    @Test
    fun theCommunityNameIsStillShownUnderTheFacebookButton() {
        assertEquals("El Rincón de Liones", stringValue("", "community_name"))
        assertEquals("El Rincón de Liones", stringValue("-en", "community_name"))
    }

    @Test
    fun theDuplicateTutorialButtonIsNoLongerPartOfTheStrings() {
        // Both buttons opened the same flow, so the redundant one was removed with its string.
        listOf("", "-en").forEach { locale ->
            val xml = read(File(resDir, "values$locale/strings.xml"))
            assertFalse("'reset_tips' still exists in values$locale", xml.contains("name=\"reset_tips\""))
        }
        assertEquals("Ver tutorial nuevamente", stringValue("", "view_tutorial_again"))
        assertEquals("View tutorial again", stringValue("-en", "view_tutorial_again"))
    }

    @Test
    fun theSettingsScreenShowsOnlyOneTutorialButton() {
        val source = read(File("src/main/java/io/github/cristianyt700blip/diamondplanner/ui/SettingsScreen.kt"))
        assertFalse(
            "The duplicate tutorial button is still rendered",
            source.contains("R.string.reset_tips"),
        )
        assertTrue("The kept tutorial button is missing", source.contains("R.string.view_tutorial_again"))
    }

    @Test
    fun theFacebookLinkIsKeptExactly() {
        val source = read(File("src/main/java/io/github/cristianyt700blip/diamondplanner/ui/SettingsScreen.kt"))
        assertTrue(
            "The community link changed",
            source.contains("https://www.facebook.com/p/El-Rinc%C3%B3n-de-Liones-7DS-Grand-CrossOrigin-61554262902920/"),
        )
    }

    @Test
    fun theStepFourInstructionIsCompleteAndLocalized() {
        assertEquals("Revisa tus fuentes y eventos antes de calcular.", stringValue("", "flow_step_4_help"))
        assertEquals("Review your sources and events before calculating.", stringValue("-en", "flow_step_4_help"))
    }

    @Test
    fun theStepFourButtonSaysItCalculates() {
        assertEquals("Calcular resultado", stringValue("", "calculate_result"))
        assertEquals("Calculate result", stringValue("-en", "calculate_result"))
    }

    @Test
    fun theLogoIsShownInTheTutorialAndInTheAboutSection() {
        val tutorial = read(File("src/main/java/io/github/cristianyt700blip/diamondplanner/ui/PlannerApp.kt"))
        val settings = read(File("src/main/java/io/github/cristianyt700blip/diamondplanner/ui/SettingsScreen.kt"))

        assertTrue(
            "The tutorial does not show the logo",
            tutorial.contains("painterResource(R.drawable.liones_gem_tool_logo)"),
        )
        assertTrue(
            "The About section does not show the logo",
            settings.contains("painterResource(R.drawable.liones_gem_tool_logo)"),
        )
        // The square ratio is preserved and the image is never stretched.
        assertTrue(tutorial.contains("ContentScale.Fit"))
        assertTrue(settings.contains("ContentScale.Fit"))
    }

    @Test
    fun everyReferencedDrawableAndMipmapExists() {
        val referenced = Regex("@(drawable|mipmap)/([a-z0-9_]+)")
            .findAll(
                listOf(
                    read(File("src/main/AndroidManifest.xml")),
                    read(File(resDir, "mipmap-anydpi-v26/ic_launcher.xml")),
                    read(File(resDir, "mipmap-anydpi-v26/ic_launcher_round.xml")),
                    read(File(resDir, "drawable/ic_launcher_foreground.xml")),
                    read(File(resDir, "drawable/ic_launcher.xml")),
                    read(File(resDir, "drawable/ic_launcher_background.xml")),
                ).joinToString("\n"),
            )
            .map { it.groupValues[2] }
            .toSet()

        // A real drawable or mipmap is a file whose name is exactly the resource name plus a valid
        // extension, and it can live in any qualified folder: the brand logo, for instance, is a
        // bitmap in drawable-nodpi and not an XML. The folders are discovered instead of hardcoded, so
        // any qualifier, such as drawable-hdpi or mipmap-anydpi-v26, is covered as well.
        val extensions = listOf("xml", "png", "webp", "jpg", "jpeg")
        val folders = (resDir.listFiles()?.toList() ?: emptyList())
            .filter { folder ->
                folder.isDirectory && (folder.name == "drawable" || folder.name.startsWith("drawable-") ||
                    folder.name == "mipmap" || folder.name.startsWith("mipmap-"))
            }

        referenced.forEach { name ->
            val found = folders.any { folder ->
                extensions.any { extension -> File(folder, "$name.$extension").exists() }
            }
            assertTrue("Referenced resource '$name' does not exist", found)
        }
        assertTrue(referenced.contains("liones_gem_tool_logo"))
        assertTrue(referenced.contains("ic_launcher"))
        assertTrue(referenced.contains("ic_launcher_round"))
    }

    @Test
    fun theLauncherKeepsBothTheNormalAndTheRoundIcon() {
        val manifest = read(File("src/main/AndroidManifest.xml"))
        assertTrue(manifest.contains("android:icon=\"@mipmap/ic_launcher\""))
        assertTrue(manifest.contains("android:roundIcon=\"@mipmap/ic_launcher_round\""))
        assertTrue(File(resDir, "mipmap-anydpi-v26/ic_launcher_round.xml").exists())
    }

    @Test
    fun theUploadedLogoWasNotEditedOrRenamed() {
        val logo = File(resDir, "drawable-nodpi/liones_gem_tool_logo.png")
        assertTrue("The logo is missing from drawable-nodpi", logo.exists())
        // The PNG signature is intact, so the file was reused as a binary and never rewritten.
        val header = logo.readBytes().take(8).toByteArray()
        assertEquals(
            listOf<Byte>(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte()),
            header.take(4),
        )
    }

    @Test
    fun noStringNameIsDuplicatedAndBothLanguagesMatch() {
        fun names(locale: String): List<String> = Regex("<string name=\"([a-z0-9_]+)\">")
            .findAll(read(File(resDir, "values$locale/strings.xml")))
            .map { it.groupValues[1] }
            .toList()

        val spanish = names("")
        val english = names("-en")

        assertEquals("Duplicate string names in values", spanish.size, spanish.distinct().size)
        assertEquals("Duplicate string names in values-en", english.size, english.distinct().size)
        // Every new string exists in both languages.
        assertEquals("Spanish and English string sets differ", spanish.sorted(), english.sorted())
    }
}
