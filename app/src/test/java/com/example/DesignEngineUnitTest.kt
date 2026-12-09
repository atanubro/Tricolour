package com.example

import com.example.core.engine.AshokaChakraConfig
import com.example.core.engine.AshokaChakraGeometry
import com.example.core.engine.CompetitionCategory
import com.example.core.engine.ComplexityLevel
import com.example.core.engine.DesignConfigJson
import com.example.core.engine.FlagColorValidator
import com.example.core.engine.OfficialFlagColors
import com.example.core.engine.PalettePreset
import com.example.core.engine.ProceduralDesignGenerator
import com.example.core.engine.RangoliStyle
import com.example.core.engine.TricolourPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DesignEngineUnitTest {

    @Test
    fun ashokaChakra_defaultHas24EquallySpacedSpokesAndRimBeads() {
        val config = AshokaChakraConfig()
        assertTrue(AshokaChakraGeometry.isAuthentic(config))
        assertEquals(15.0, AshokaChakraGeometry.angularSeparationDeg(config.spokes), 0.0001)

        val geom = AshokaChakraGeometry.buildGeometry(500f, 500f, 200f, config)
        assertEquals(24, geom.spokes.size)
        assertEquals(24, geom.rimBeads.size)
        assertTrue(geom.innerRimRadius < geom.outerRadius)
        assertTrue(geom.hubRadius < geom.innerRimRadius)
        geom.spokes.forEach { spoke ->
            assertEquals(6, spoke.vertices.size)
        }
    }

    @Test
    fun ashokaChakra_non24SpokeConfigFlaggedAsNonAuthentic() {
        val custom = AshokaChakraConfig(spokes = 16)
        assertFalse(AshokaChakraGeometry.isAuthentic(custom))
        assertEquals(22.5, AshokaChakraGeometry.angularSeparationDeg(16), 0.0001)
    }

    @Test
    fun proceduralGenerator_producesDistinctCompositionsAcrossSeeds() {
        val designs = (1L..12L).map { seed ->
            ProceduralDesignGenerator.generateDesign(seed = seed * 9973L)
        }
        val uniqueIds = designs.map { it.designId }.toSet()
        val uniqueSignatures = designs.map { d ->
            Triple(d.style, d.symmetryFold, d.rings.map { it.motifType })
        }.toSet()

        assertEquals(12, uniqueIds.size)
        assertTrue("Expected structural variety across seeds, got ${uniqueSignatures.size}", uniqueSignatures.size >= 8)
    }

    @Test
    fun proceduralGenerator_isDeterministicForSameSeed() {
        val a = ProceduralDesignGenerator.generateDesign(seed = 19470815L, style = RangoliStyle.LOTUS_INSPIRED)
        val b = ProceduralDesignGenerator.generateDesign(seed = 19470815L, style = RangoliStyle.LOTUS_INSPIRED)

        assertEquals(a.designId, b.designId)
        assertEquals(a.title, b.title)
        assertEquals(a.rings, b.rings)
        assertEquals(a.borderStyle, b.borderStyle)
    }

    @Test
    fun flagColorValidator_acceptsOfficialTricolourAndFlagsDeviations() {
        val official = TricolourPalette.forPreset(PalettePreset.CLASSIC_TRICOLOUR)
        assertEquals(OfficialFlagColors.SAFFRON, official.saffron)
        assertEquals(OfficialFlagColors.WHITE, official.white)
        assertEquals(OfficialFlagColors.INDIA_GREEN, official.green)
        assertEquals(OfficialFlagColors.ASHOKA_NAVY, official.chakra)

        val officialCheck = FlagColorValidator.validate(official, PalettePreset.CLASSIC_TRICOLOUR)
        assertTrue(officialCheck.isCompliant)
        assertTrue(officialCheck.warnings.isEmpty())

        val offBrand = official.copy(saffron = 0xFF8800FF.toInt(), green = 0xFF0099FF.toInt())
        val deviantCheck = FlagColorValidator.validate(offBrand, PalettePreset.CUSTOM)
        assertFalse(deviantCheck.isCompliant)
        assertTrue(deviantCheck.warnings.size >= 2)
    }

    @Test
    fun competitionBrief_generatesValidPercentageSumAnd8Steps() {
        val design = ProceduralDesignGenerator.generateForCompetition(
            category = CompetitionCategory.REPUBLIC_DAY_ART,
            complexity = ComplexityLevel.ADVANCED,
            seed = 19500126L
        )
        val brief = ProceduralDesignGenerator.buildCompetitionBrief(design, physicalFeet = 6)

        assertEquals(100, brief.saffronPercent + brief.whitePercent + brief.greenPercent + brief.navyPercent)
        assertEquals(8, brief.steps.size)
        assertTrue(brief.suggestedPhysicalSize.contains("6 ft"))
        assertTrue(brief.suggestedMaterials.isNotEmpty())
    }

    @Test
    fun dailyInspiration_isDeterministicForGivenDate() {
        val date = java.time.LocalDate.of(2026, 8, 15)
        val first = ProceduralDesignGenerator.dailyInspirationDesign(date)
        val second = ProceduralDesignGenerator.dailyInspirationDesign(date)

        assertEquals(first.designId, second.designId)
        assertEquals(first.seed, second.seed)
        assertEquals(first.style, second.style)
        assertTrue(ProceduralDesignGenerator.supportedSymmetries.contains(first.symmetryFold))
        assertTrue(first.rings.size >= 3)
    }
}
