package com.example.core.engine

import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

/**
 * Injectable offline-first procedural generation orchestrator that coordinates:
 * - [RandomizedPatternEngine] for deterministic seeds, motifs, and Tricolour concentric ring layers
 * - [GeometricStructureEngine] for shapes, 4–32 fold symmetry, borders, radial axes, and dot grids
 * - [AshokaChakraPlacementEngine] for authentic 24-spoke Chakra configuration and safe placement
 */
@Singleton
class ProceduralDesignEngine @Inject constructor(
    val patternEngine: RandomizedPatternEngine,
    val structureEngine: GeometricStructureEngine,
    val chakraPlacementEngine: AshokaChakraPlacementEngine
) {
    val supportedSymmetries: List<Int>
        get() = structureEngine.supportedSymmetries

    fun createDesignId(seed: Long): String = patternEngine.createDesignId(seed)

    fun dailyInspirationDesign(date: LocalDate = LocalDate.now()): DesignConfig {
        val daySeed = date.toEpochDay() * 6364136223846793005L + 1442695040888963407L
        val rng = Random(daySeed)
        val style = RangoliStyle.entries[rng.nextInt(RangoliStyle.entries.size)]
        return generateDesign(
            seed = daySeed,
            style = style,
            complexity = ComplexityLevel.ADVANCED,
            palettePreset = PalettePreset.CLASSIC_TRICOLOUR
        )
    }

    /**
     * Generates deterministic offline featured Tricolour artwork showcase pieces
     * so the Home screen always presents rich, competition-ready art with zero network calls.
     */
    fun featuredShowcaseDesigns(): List<DesignConfig> = listOf(
        generateDesign(
            seed = 19470815L,
            style = RangoliStyle.LOTUS_INSPIRED,
            shape = CompositionShape.CIRCULAR,
            symmetryFold = 16,
            complexity = ComplexityLevel.ADVANCED,
            palettePreset = PalettePreset.CLASSIC_TRICOLOUR,
            competitionCategory = CompetitionCategory.INDEPENDENCE_DAY_ART
        ).copy(title = "Swaraj Lotus Mandala"),
        generateDesign(
            seed = 19500126L,
            style = RangoliStyle.ASHOKA_CHAKRA_INSPIRED,
            shape = CompositionShape.CIRCULAR,
            symmetryFold = 24,
            complexity = ComplexityLevel.EXPERT,
            palettePreset = PalettePreset.CLASSIC_TRICOLOUR,
            competitionCategory = CompetitionCategory.REPUBLIC_DAY_ART
        ).copy(title = "Republic 24-Spoke Crest"),
        generateDesign(
            seed = 20260126L,
            style = RangoliStyle.PEACOCK_INSPIRED,
            shape = CompositionShape.CIRCULAR,
            symmetryFold = 12,
            complexity = ComplexityLevel.ADVANCED,
            palettePreset = PalettePreset.GOLD_ACCENTED,
            competitionCategory = CompetitionCategory.COLLEGE_RANGOLI
        ).copy(title = "Mayur Tiranga Rangoli")
    )

    fun generateRandomDesign(
        previousSeed: Long? = null,
        style: RangoliStyle? = null,
        shape: CompositionShape? = null,
        technique: RangoliTechnique? = null,
        symmetryFold: Int? = null,
        complexity: ComplexityLevel? = null,
        palettePreset: PalettePreset = PalettePreset.CLASSIC_TRICOLOUR,
        competitionCategory: CompetitionCategory? = null
    ): DesignConfig {
        val newSeed = patternEngine.nextDistinctSeed(previousSeed)
        return generateDesign(
            seed = newSeed,
            style = style,
            shape = shape,
            technique = technique,
            symmetryFold = symmetryFold,
            complexity = complexity,
            palettePreset = palettePreset,
            competitionCategory = competitionCategory
        )
    }

    fun generateForCompetition(
        category: CompetitionCategory,
        complexity: ComplexityLevel,
        seed: Long = patternEngine.nextDistinctSeed(),
        palettePreset: PalettePreset = PalettePreset.CLASSIC_TRICOLOUR
    ): DesignConfig {
        val rng = Random(seed)
        val fold = when (complexity) {
            ComplexityLevel.BEGINNER -> listOf(6, 8).random(rng)
            ComplexityLevel.INTERMEDIATE -> listOf(8, 12).random(rng)
            ComplexityLevel.ADVANCED -> listOf(12, 16).random(rng)
            ComplexityLevel.EXPERT -> listOf(16, 24).random(rng)
        }
        return generateDesign(
            seed = seed,
            style = category.defaultStyle,
            shape = category.defaultShape,
            symmetryFold = fold,
            complexity = complexity,
            palettePreset = palettePreset,
            competitionCategory = category
        )
    }

    fun generateDesign(
        seed: Long,
        style: RangoliStyle? = null,
        shape: CompositionShape? = null,
        technique: RangoliTechnique? = null,
        symmetryFold: Int? = null,
        complexity: ComplexityLevel? = null,
        palettePreset: PalettePreset = PalettePreset.CLASSIC_TRICOLOUR,
        competitionCategory: CompetitionCategory? = null
    ): DesignConfig {
        val rng = Random(seed)

        val resolvedStyle = style ?: RangoliStyle.entries[rng.nextInt(RangoliStyle.entries.size)]
        val resolvedComplexity = complexity ?: ComplexityLevel.entries[rng.nextInt(ComplexityLevel.entries.size)]

        val structure = structureEngine.resolveStructure(
            style = resolvedStyle,
            complexity = resolvedComplexity,
            rng = rng,
            shapeOverride = shape,
            techniqueOverride = technique,
            symmetryOverride = symmetryFold
        )

        val palette = TricolourPalette.forPreset(palettePreset)
        val chakraConfig = chakraPlacementEngine.resolveChakraConfig(
            style = resolvedStyle,
            shape = structure.shape,
            palette = palette,
            rng = rng
        )

        val rings = patternEngine.generateRingLayers(
            rng = rng,
            style = resolvedStyle,
            technique = structure.technique,
            complexity = resolvedComplexity,
            innerSafeRadius = chakraPlacementEngine.innerPatternClearanceRadius(chakraConfig)
        )

        val title = patternEngine.generateTitle(rng, competitionCategory)

        return DesignConfig(
            designId = patternEngine.createDesignId(seed),
            seed = seed,
            title = title,
            style = resolvedStyle,
            shape = structure.shape,
            technique = structure.technique,
            symmetryFold = structure.symmetryFold,
            complexity = resolvedComplexity,
            palettePreset = palettePreset,
            palette = palette,
            colorIntensity = 1.0f,
            patternDensity = 0.55f + rng.nextFloat() * 0.40f,
            spacing = 0.01f + rng.nextFloat() * 0.025f,
            rotationDeg = structure.baseRotationDeg,
            borderStyle = structure.borderStyle,
            chakraConfig = chakraConfig,
            rings = rings,
            dotGridRows = structure.dotGridRows,
            showDotGrid = structure.technique == RangoliTechnique.DOT_GRID,
            asymmetricAccent = resolvedStyle == RangoliStyle.FREEFORM_ARTISTIC,
            competitionCategory = competitionCategory,
            canvasWidthPx = structure.canvasWidthPx,
            canvasHeightPx = structure.canvasHeightPx
        )
    }

    fun buildCompetitionBrief(
        config: DesignConfig,
        physicalFeet: Int = 4
    ): CompetitionBrief {
        val cat = config.competitionCategory
        val sizeStr = "${physicalFeet} ft × ${physicalFeet} ft"
        val complexityMultiplier = when (config.complexity) {
            ComplexityLevel.BEGINNER -> 0.75f
            ComplexityLevel.INTERMEDIATE -> 1.0f
            ComplexityLevel.ADVANCED -> 1.35f
            ComplexityLevel.EXPERT -> 1.75f
        }
        val scaleMultiplier = physicalFeet / 4f
        val estMinutes = (((cat?.baseMinutes ?: 60) * complexityMultiplier * scaleMultiplier).toInt())
            .coerceIn(25, 240)

        var saffronWeight = 0.0
        var whiteWeight = 0.0
        var greenWeight = 0.0
        var navyWeight = if (config.chakraConfig.enabled) 0.14 else 0.04

        config.rings.forEach { ring ->
            val area = (ring.outerRadius * ring.outerRadius - ring.innerRadius * ring.innerRadius).toDouble()
            when (ring.colorSlot) {
                ColorSlot.SAFFRON -> saffronWeight += area
                ColorSlot.WHITE -> whiteWeight += area
                ColorSlot.GREEN -> greenWeight += area
                ColorSlot.CHAKRA -> navyWeight += area
                ColorSlot.ACCENT -> saffronWeight += area * 0.5
            }
        }
        val total = (saffronWeight + whiteWeight + greenWeight + navyWeight).coerceAtLeast(0.001)
        val sPct = ((saffronWeight / total) * 100).toInt().coerceIn(10, 60)
        val gPct = ((greenWeight / total) * 100).toInt().coerceIn(10, 60)
        val nPct = ((navyWeight / total) * 100).toInt().coerceIn(5, 30)
        val wPct = (100 - sPct - gPct - nPct).coerceAtLeast(5)

        val materials = buildList {
            add("Fine rangoli powder: Saffron, Pure White, India Green, Navy Blue")
            add("White chalk & measuring thread (chalk-compass) for ${physicalFeet} ft radius")
            if (config.technique == RangoliTechnique.DOT_GRID) {
                add("Stenciled dot-grid ruler (${config.dotGridRows}×${config.dotGridRows} grid)")
            }
            if (config.style == RangoliStyle.FLORAL || config.style == RangoliStyle.LOTUS_INSPIRED) {
                add("Optional: Fresh marigold (saffron), jasmine (white) & mango leaves (green)")
            }
            add("Fine pouring cone / sieve & cotton earbuds for crisp finishing")
        }

        return CompetitionBrief(
            designTitle = config.title,
            designId = config.designId,
            categoryName = cat?.displayName ?: config.style.displayName,
            difficultyLabel = config.complexity.displayName,
            suggestedPhysicalSize = sizeStr,
            suggestedMaterials = materials,
            estimatedMinutes = estMinutes,
            saffronPercent = sPct,
            whitePercent = wPct,
            greenPercent = gPct,
            navyPercent = nPct,
            steps = buildConstructionSteps(config, physicalFeet)
        )
    }

    fun buildConstructionSteps(config: DesignConfig, physicalFeet: Int = 4): List<ConstructionStep> {
        val totalDiameterCm = (physicalFeet * 30.48f).toInt()
        val chakraDiameterCm = (totalDiameterCm * config.chakraConfig.scale).toInt().coerceAtLeast(18)
        val fold = config.symmetryFold
        val ringCount = config.rings.size.coerceAtLeast(1)

        return listOf(
            ConstructionStep(
                stepNumber = 1,
                title = "Prepare Canvas & Center Axis",
                description = "Clean and sweep a ${physicalFeet}×${physicalFeet} ft ($totalDiameterCm cm) floor space. Mark the exact center point with chalk and divide into $fold radial symmetry lines using a taut thread.",
                stageCutoff = 1,
                materialsHint = "White chalk, measuring tape, string",
                tip = "Tie chalk to a string anchored at center to draw crisp concentric guide circles."
            ),
            ConstructionStep(
                stepNumber = 2,
                title = "Draw Central Ashoka Chakra",
                description = "Sketch the ${chakraDiameterCm} cm circular Chakra hub and rim. Divide the 360° wheel into ${config.chakraConfig.spokes} equal spokes (${(360f / config.chakraConfig.spokes).toInt()}° apart) with scalloped rim beads.",
                stageCutoff = 2,
                materialsHint = "Navy blue (#000080) & pure white powder",
                tip = "Mark 4 quadrants first, split into 8, then trisect each 45° arc for exact 24-spoke symmetry."
            ),
            ConstructionStep(
                stepNumber = 3,
                title = "Construct Inner Pattern Rings",
                description = "Outline the first ${(ringCount / 3).coerceAtLeast(1)} inner concentric ring(s) around the Chakra frame using ${config.technique.displayName.lowercase()} strokes.",
                stageCutoff = 3,
                materialsHint = "White rice flour or chalk cone",
                tip = "Work outward from the center so your hands never smudge freshly drawn inner geometry."
            ),
            ConstructionStep(
                stepNumber = 4,
                title = "Build Middle Petals & Motifs",
                description = "Trace the middle Tricolour structural rings across all $fold sectors, keeping petal tips aligned cleanly along the radial axes.",
                stageCutoff = 4,
                materialsHint = "Fine pouring cone, cotton stencil stick",
                tip = "Alternate half-step phase offsets so outer petals nest gracefully between inner tips."
            ),
            ConstructionStep(
                stepNumber = 5,
                title = "Shape Outer Crown Rings",
                description = "Complete the outer expanding rings up to ${(totalDiameterCm * 0.44f).toInt()} cm radius to establish the full grand silhouette.",
                stageCutoff = 5,
                materialsHint = "Chalk guide & fine outline sieve",
                tip = "Step back and inspect circularity from standing height before filling colours."
            ),
            ConstructionStep(
                stepNumber = 6,
                title = "Add Decorative Border Frame",
                description = "Finish the perimeter with the ${config.borderStyle.displayName} border around the ${config.shape.displayName.lowercase()} composition.",
                stageCutoff = 6,
                materialsHint = "White & brass-gold accent powder",
                tip = "Keep uniform spacing between border scallops for competition-grade polish."
            ),
            ConstructionStep(
                stepNumber = 7,
                title = "Fill Official Tricolour Bands",
                description = "Fill Saffron (#FF9933), Pure White (#FFFFFF), and India Green (#138808) bands using a fine tea strainer for velvety, even coverage.",
                stageCutoff = 7,
                materialsHint = "Saffron, White, Green & Navy rangoli powders",
                tip = "Fill light colours (White) before dark colours (Green/Navy) to prevent accidental tinting."
            ),
            ConstructionStep(
                stepNumber = 8,
                title = "Fine Detailing & Final Highlights",
                description = "Add inner petal veins, crisp white outline highlights, tip beads, and final brass-gold accents. Brush away stray chalk guidelines.",
                stageCutoff = 8,
                materialsHint = "Fine paper cone, dry flat brush",
                tip = "A delicate white outline along saffron and green boundaries creates striking high-contrast depth."
            )
        )
    }
}

/**
 * Offline-first static facade delegating to [ProceduralDesignEngine] for convenient
 * pure-Kotlin access across renderers, exporters, and unit tests.
 */
object ProceduralDesignGenerator {

    private val defaultEngine = ProceduralDesignEngine(
        patternEngine = RandomizedPatternEngine(),
        structureEngine = GeometricStructureEngine(),
        chakraPlacementEngine = AshokaChakraPlacementEngine()
    )

    val supportedSymmetries: List<Int>
        get() = defaultEngine.supportedSymmetries

    fun createDesignId(seed: Long): String = defaultEngine.createDesignId(seed)

    fun dailyInspirationDesign(date: LocalDate = LocalDate.now()): DesignConfig =
        defaultEngine.dailyInspirationDesign(date)

    fun featuredShowcaseDesigns(): List<DesignConfig> =
        defaultEngine.featuredShowcaseDesigns()

    fun generateRandomDesign(
        previousSeed: Long? = null,
        style: RangoliStyle? = null,
        shape: CompositionShape? = null,
        technique: RangoliTechnique? = null,
        symmetryFold: Int? = null,
        complexity: ComplexityLevel? = null,
        palettePreset: PalettePreset = PalettePreset.CLASSIC_TRICOLOUR,
        competitionCategory: CompetitionCategory? = null
    ): DesignConfig = defaultEngine.generateRandomDesign(
        previousSeed = previousSeed,
        style = style,
        shape = shape,
        technique = technique,
        symmetryFold = symmetryFold,
        complexity = complexity,
        palettePreset = palettePreset,
        competitionCategory = competitionCategory
    )

    fun generateForCompetition(
        category: CompetitionCategory,
        complexity: ComplexityLevel,
        seed: Long = defaultEngine.patternEngine.nextDistinctSeed(),
        palettePreset: PalettePreset = PalettePreset.CLASSIC_TRICOLOUR
    ): DesignConfig = defaultEngine.generateForCompetition(
        category = category,
        complexity = complexity,
        seed = seed,
        palettePreset = palettePreset
    )

    fun generateDesign(
        seed: Long,
        style: RangoliStyle? = null,
        shape: CompositionShape? = null,
        technique: RangoliTechnique? = null,
        symmetryFold: Int? = null,
        complexity: ComplexityLevel? = null,
        palettePreset: PalettePreset = PalettePreset.CLASSIC_TRICOLOUR,
        competitionCategory: CompetitionCategory? = null
    ): DesignConfig = defaultEngine.generateDesign(
        seed = seed,
        style = style,
        shape = shape,
        technique = technique,
        symmetryFold = symmetryFold,
        complexity = complexity,
        palettePreset = palettePreset,
        competitionCategory = competitionCategory
    )

    fun buildCompetitionBrief(
        config: DesignConfig,
        physicalFeet: Int = 4
    ): CompetitionBrief = defaultEngine.buildCompetitionBrief(config, physicalFeet)

    fun buildConstructionSteps(
        config: DesignConfig,
        physicalFeet: Int = 4
    ): List<ConstructionStep> = defaultEngine.buildConstructionSteps(config, physicalFeet)
}
