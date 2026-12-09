package com.example

import com.example.core.engine.AshokaChakraConfig
import com.example.core.engine.AshokaChakraGeometry
import com.example.core.engine.AshokaChakraPlacementEngine
import com.example.core.engine.ChakraPlacement
import com.example.core.engine.ComplexityLevel
import com.example.core.engine.CompositionShape
import com.example.core.engine.GeometricStructureEngine
import com.example.core.engine.PalettePreset
import com.example.core.engine.ProceduralDesignEngine
import com.example.core.engine.RandomizedPatternEngine
import com.example.core.engine.RangoliStyle
import com.example.core.engine.RangoliTechnique
import com.example.core.engine.TricolourPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ProceduralGenerationEnginesTest {

    private val patternEngine = RandomizedPatternEngine()
    private val structureEngine = GeometricStructureEngine()
    private val chakraEngine = AshokaChakraPlacementEngine()
    private val proceduralEngine = ProceduralDesignEngine(patternEngine, structureEngine, chakraEngine)

    @Test
    fun randomizedPatternEngine_producesNonRepeatingAdjacentMotifsAndDistinctSeeds() {
        val seed1 = patternEngine.nextDistinctSeed(null)
        val seed2 = patternEngine.nextDistinctSeed(seed1)
        assertNotEquals(seed1, seed2)

        val rings = patternEngine.generateRingLayers(
            rng = Random(987654321L),
            style = RangoliStyle.COMPETITION_INTRICATE,
            technique = RangoliTechnique.MULTI_RING_MANDALA,
            complexity = ComplexityLevel.EXPERT,
            innerSafeRadius = 0.22f
        )
        assertTrue(rings.size in ComplexityLevel.EXPERT.ringCountRange)
        for (i in 1 until rings.size) {
            assertNotEquals(
                "Adjacent rings should not repeat the same motif",
                rings[i - 1].motifType,
                rings[i].motifType
            )
            assertTrue(rings[i].innerRadius >= rings[i - 1].outerRadius - 0.001f)
        }
    }

    @Test
    fun geometricStructureEngine_computesRadialAxesConcentricGuidesAndDotGridsOffline() {
        val spec = structureEngine.resolveStructure(
            style = RangoliStyle.MANDALA,
            complexity = ComplexityLevel.ADVANCED,
            rng = Random(42L)
        )
        assertEquals(CompositionShape.CIRCULAR, spec.shape)
        assertTrue(spec.symmetryFold in structureEngine.supportedSymmetries)
        assertEquals(spec.symmetryFold, spec.radialAxisAnglesDeg.size)
        assertTrue(spec.concentricGuideRadii.size >= 2)

        val circularDots = structureEngine.computeDotGridPoints(rows = 9, shape = CompositionShape.CIRCULAR)
        val squareDots = structureEngine.computeDotGridPoints(rows = 9, shape = CompositionShape.SQUARE)
        assertEquals(81, squareDots.size)
        assertTrue(circularDots.isNotEmpty() && circularDots.size < squareDots.size)
        assertTrue(circularDots.all { it.x in 0f..1f && it.y in 0f..1f })
    }

    @Test
    fun ashokaChakraPlacementEngine_computesSafeNonClippingAnchorsForAllPlacements() {
        val palette = TricolourPalette.forPreset(PalettePreset.CLASSIC_TRICOLOUR)
        val resolved = chakraEngine.resolveChakraConfig(
            style = RangoliStyle.ASHOKA_CHAKRA_INSPIRED,
            shape = CompositionShape.CIRCULAR,
            palette = palette,
            rng = Random(1950L)
        )
        assertTrue(resolved.enabled)
        assertEquals(AshokaChakraGeometry.AUTHENTIC_SPOKE_COUNT, resolved.spokes)
        assertEquals(ChakraPlacement.CENTER, resolved.placement)

        val width = 1000f
        val height = 1000f

        val centerAnchors = chakraEngine.computePlacementAnchors(resolved, width, height)
        assertEquals(1, centerAnchors.size)
        assertEquals(500f, centerAnchors.first().centerX, 0.5f)
        assertEquals(500f, centerAnchors.first().centerY, 0.5f)

        val quadConfig = AshokaChakraConfig(enabled = true, placement = ChakraPlacement.QUAD_CORNERS, scale = 0.25f)
        val quadChakras = chakraEngine.buildPlacedChakras(quadConfig, width, height)
        assertEquals(4, quadChakras.size)
        quadChakras.forEach { geom ->
            assertEquals(24, geom.spokes.size)
            assertTrue(geom.centerX - geom.outerRadius >= 0f)
            assertTrue(geom.centerX + geom.outerRadius <= width)
            assertTrue(geom.centerY - geom.outerRadius >= 0f)
            assertTrue(geom.centerY + geom.outerRadius <= height)
        }

        val noneAnchors = chakraEngine.computePlacementAnchors(
            AshokaChakraConfig(enabled = false, placement = ChakraPlacement.NONE),
            width,
            height
        )
        assertTrue(noneAnchors.isEmpty())
    }

    @Test
    fun proceduralDesignEngine_featuredShowcaseIsDeterministicOffline() {
        val firstRun = proceduralEngine.featuredShowcaseDesigns()
        val secondRun = proceduralEngine.featuredShowcaseDesigns()

        assertEquals(3, firstRun.size)
        assertEquals(firstRun.map { it.designId }, secondRun.map { it.designId })
        assertEquals(3, firstRun.map { it.designId }.toSet().size)
    }
}
