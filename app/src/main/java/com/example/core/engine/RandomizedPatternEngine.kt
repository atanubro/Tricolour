package com.example.core.engine

import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.random.Random

/**
 * Offline-first randomized pattern engine responsible for deterministic seed mixing,
 * unique design identifiers, motif pool curation, and balanced concentric Tricolour ring synthesis.
 * Pure Kotlin with zero Android or network dependencies.
 */
@Singleton
class RandomizedPatternEngine @Inject constructor() {

    private val titlePrefixes = listOf(
        "Tiranga", "Swaraj", "Surya", "Kamal", "Mayur", "Kesar",
        "Vande", "Shakti", "Navaratna", "Prabhat", "Ananta", "Jyoti",
        "Utsav", "Sankalp", "Dharma", "Indradhanush"
    )

    private val titleSuffixes = listOf(
        "Mandala", "Rangoli", "Chakra", "Blossom", "Kolam", "Crest",
        "Medallion", "Garland", "Pavilion", "Mosaic", "Radiance", "Harmony"
    )

    fun nextDistinctSeed(previousSeed: Long? = null): Long {
        var candidate = System.nanoTime() xor (Random.nextLong() shl 1)
        if (previousSeed != null && candidate == previousSeed) {
            candidate += 7919L
        }
        return candidate
    }

    fun createDesignId(seed: Long): String {
        val mixed = abs(seed xor (seed ushr 17) xor 0x5A3C91E7L)
        val part1 = ((mixed ushr 16) and 0xFFFF).toString(16).uppercase().padStart(4, '0')
        val part2 = (mixed and 0xFFFF).toString(16).uppercase().padStart(4, '0')
        return "TRC-$part1-$part2"
    }

    fun generateTitle(rng: Random, competitionCategory: CompetitionCategory? = null): String {
        val prefix = titlePrefixes[rng.nextInt(titlePrefixes.size)]
        val suffix = titleSuffixes[rng.nextInt(titleSuffixes.size)]
        return if (competitionCategory != null) {
            "$prefix ${competitionCategory.displayName.substringBefore(" ")} $suffix"
        } else {
            "$prefix $suffix"
        }
    }

    fun motifPoolForStyle(style: RangoliStyle, technique: RangoliTechnique): List<MotifType> {
        val base = when (style) {
            RangoliStyle.TRADITIONAL_CIRCULAR -> listOf(
                MotifType.LOTUS_PETAL, MotifType.SCALLOP_ARCH, MotifType.DOT_CLUSTER,
                MotifType.INTERLOCKING_LOOPS, MotifType.TEARDROP_PAISLEY
            )
            RangoliStyle.GEOMETRIC -> listOf(
                MotifType.DIAMOND_LATTICE, MotifType.CHEVRON_STAR, MotifType.SUN_RAYS,
                MotifType.POINTED_PETAL, MotifType.CONTINUOUS_WAVE
            )
            RangoliStyle.FLORAL -> listOf(
                MotifType.LOTUS_PETAL, MotifType.LEAF_VINE, MotifType.TEARDROP_PAISLEY,
                MotifType.SCALLOP_ARCH, MotifType.DOT_CLUSTER
            )
            RangoliStyle.MANDALA -> listOf(
                MotifType.LOTUS_PETAL, MotifType.POINTED_PETAL, MotifType.DIAMOND_LATTICE,
                MotifType.SCALLOP_ARCH, MotifType.TEARDROP_PAISLEY, MotifType.DOT_CLUSTER
            )
            RangoliStyle.PEACOCK_INSPIRED -> listOf(
                MotifType.PEACOCK_PLUME, MotifType.TEARDROP_PAISLEY, MotifType.LEAF_VINE,
                MotifType.SCALLOP_ARCH, MotifType.DOT_CLUSTER
            )
            RangoliStyle.LOTUS_INSPIRED -> listOf(
                MotifType.LOTUS_PETAL, MotifType.POINTED_PETAL, MotifType.LEAF_VINE,
                MotifType.DOT_CLUSTER, MotifType.SCALLOP_ARCH
            )
            RangoliStyle.ASHOKA_CHAKRA_INSPIRED -> listOf(
                MotifType.SUN_RAYS, MotifType.LOTUS_PETAL, MotifType.CHEVRON_STAR,
                MotifType.DIAMOND_LATTICE, MotifType.SCALLOP_ARCH
            )
            RangoliStyle.MODERN_MINIMALIST -> listOf(
                MotifType.CONTINUOUS_WAVE, MotifType.CHEVRON_STAR, MotifType.POINTED_PETAL,
                MotifType.SUN_RAYS
            )
            RangoliStyle.COMPETITION_INTRICATE -> listOf(
                MotifType.LOTUS_PETAL, MotifType.PEACOCK_PLUME, MotifType.DIAMOND_LATTICE,
                MotifType.TEARDROP_PAISLEY, MotifType.INTERLOCKING_LOOPS, MotifType.LEAF_VINE,
                MotifType.CHEVRON_STAR
            )
            RangoliStyle.FREEFORM_ARTISTIC -> listOf(
                MotifType.TEARDROP_PAISLEY, MotifType.CONTINUOUS_WAVE, MotifType.LEAF_VINE,
                MotifType.PEACOCK_PLUME, MotifType.LOTUS_PETAL
            )
        }
        return when (technique) {
            RangoliTechnique.DOT_GRID -> base + MotifType.INTERLOCKING_LOOPS + MotifType.DOT_CLUSTER
            RangoliTechnique.CONTINUOUS_LINE -> base + MotifType.CONTINUOUS_WAVE + MotifType.INTERLOCKING_LOOPS
            else -> base
        }
    }

    /**
     * Synthesizes organically proportioned concentric pattern rings with non-repeating adjacent
     * motifs, staggered phase offsets, and authentic Saffron–White–Green Tricolour progression.
     */
    fun generateRingLayers(
        rng: Random,
        style: RangoliStyle,
        technique: RangoliTechnique,
        complexity: ComplexityLevel,
        innerSafeRadius: Float
    ): List<RingLayerSpec> {
        val ringCount = rng.nextInt(complexity.ringCountRange.first, complexity.ringCountRange.last + 1)
        val motifPool = motifPoolForStyle(style, technique)

        val invertOrder = rng.nextBoolean()
        val colorSequence = if (invertOrder) {
            listOf(ColorSlot.SAFFRON, ColorSlot.WHITE, ColorSlot.GREEN)
        } else {
            listOf(ColorSlot.GREEN, ColorSlot.WHITE, ColorSlot.SAFFRON)
        }

        val startR = (innerSafeRadius + 0.045f).coerceAtLeast(0.11f)
        val endR = 0.87f
        val availableSpan = (endR - startR).coerceAtLeast(0.35f)

        val weights = List(ringCount) { 0.7f + rng.nextFloat() * 0.85f }
        val totalWeight = weights.sum()

        val rings = mutableListOf<RingLayerSpec>()
        var cursor = startR
        var previousMotif: MotifType? = null

        for (i in 0 until ringCount) {
            val bandWidth = (weights[i] / totalWeight) * availableSpan
            val innerR = cursor
            val outerR = (cursor + bandWidth).coerceAtMost(endR)
            cursor = outerR

            val candidates = motifPool.filter { it != previousMotif }.ifEmpty { motifPool }
            val motif = candidates[rng.nextInt(candidates.size)]
            previousMotif = motif

            val zoneIndex = ((i.toFloat() / ringCount.toFloat()) * 3f).toInt().coerceIn(0, 2)
            val primaryColor = colorSequence[zoneIndex]
            val secondaryColor = when (primaryColor) {
                ColorSlot.SAFFRON -> if (rng.nextFloat() < 0.7f) ColorSlot.WHITE else ColorSlot.ACCENT
                ColorSlot.WHITE -> if (rng.nextFloat() < 0.6f) ColorSlot.CHAKRA else ColorSlot.ACCENT
                ColorSlot.GREEN -> if (rng.nextFloat() < 0.75f) ColorSlot.WHITE else ColorSlot.ACCENT
                else -> ColorSlot.WHITE
            }

            val foldMult = when {
                motif == MotifType.DOT_CLUSTER || motif == MotifType.SUN_RAYS -> if (rng.nextBoolean()) 2 else 1
                i >= ringCount - 2 && rng.nextFloat() < 0.45f -> 2
                else -> 1
            }

            val phaseOffset = if (i % 2 == 1) 0.5f else 0f
            val strokeOnly = when (technique) {
                RangoliTechnique.CONTINUOUS_LINE -> i % 2 == 1 || motif == MotifType.CONTINUOUS_WAVE
                RangoliTechnique.DOT_GRID -> motif == MotifType.INTERLOCKING_LOOPS
                else -> style == RangoliStyle.MODERN_MINIMALIST && i % 2 == 0
            }

            rings.add(
                RingLayerSpec(
                    motifType = motif,
                    innerRadius = innerR,
                    outerRadius = outerR,
                    foldMultiplier = foldMult,
                    colorSlot = primaryColor,
                    secondaryColorSlot = secondaryColor,
                    strokeOnly = strokeOnly,
                    phaseOffsetDeg = phaseOffset,
                    detailDensity = 0.5f + rng.nextFloat() * 0.5f,
                    hasInnerVein = rng.nextFloat() < 0.78f,
                    hasTipDots = rng.nextFloat() < 0.72f,
                    opacity = 0.92f + rng.nextFloat() * 0.08f
                )
            )
        }
        return rings
    }
}
