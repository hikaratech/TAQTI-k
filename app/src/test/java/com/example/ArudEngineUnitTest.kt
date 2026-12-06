package com.example

import com.example.arud.ArudAnalyzer
import com.example.arud.ArudTables
import com.example.arud.toArabicRamz
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArudEngineUnitTest {

    @Test
    fun arabicRamz_converts1And0ToAlifAndHa() {
        assertEquals("ا ه ا ه", "1010".toArabicRamz(spaced = true))
        assertEquals("اهـ".replace("ـ", "").let { "ا ه ا" }, "101".toArabicRamz(spaced = true))
        assertEquals("اهاه", "1010".toArabicRamz(spaced = false))
    }

    @Test
    fun presets_matchExpectedBahrs() {
        for (preset in ArudTables.PRESETS) {
            val result = ArudAnalyzer.analyzeLines(
                lines = listOf(preset.sadr, preset.ajuz),
                mode = "bayt",
                relaxed = true,
                silah = true,
                isKitabah = false
            )
            assertTrue("Preset ${preset.bahrTranslit} should produce candidates", result.candidates.isNotEmpty())
            val top = result.selectedCandidate
            assertNotNull("Preset ${preset.bahrTranslit} should have selected candidate", top)
            assertEquals(
                "Preset ${preset.bahrTranslit} top bahr mismatch",
                preset.bahrArabic,
                top?.bahr?.ar
            )
            // Verify Ramz uses Arabic letters ا / ه and NOT ASCII 1 / 0
            for (side in top!!.sides) {
                assertFalse("Ramz must not contain 1 or 0: ${side.ramzArabic}", side.ramzArabic.contains('1') || side.ramzArabic.contains('0'))
                assertTrue("Ramz must contain ا or ه: ${side.ramzArabic}", side.ramzArabic.contains('ا') || side.ramzArabic.contains('ه'))
            }
        }
    }

    @Test
    fun needsHarakatWarning_detectsUnvocalizedArabic() {
        assertTrue(ArudAnalyzer.needsHarakatWarning("قفا نبك من ذكرى حبيب ومنزل"))
        assertFalse(ArudAnalyzer.needsHarakatWarning("قِفَا نَبْكِ مِنْ ذِكْرَى حَبِيبٍ وَمَنْزِلِ"))
    }
}
