package com.example.core.engine

import kotlin.math.pow
import kotlin.math.sqrt

// Official Indian National Flag Colours (ARGB)
object OfficialFlagColors {
    const val SAFFRON: Int = 0xFFFF9933.toInt()
    const val WHITE: Int = 0xFFFFFFFF.toInt()
    const val INDIA_GREEN: Int = 0xFF138808.toInt()
    const val ASHOKA_NAVY: Int = 0xFF000080.toInt()
}

enum class PalettePreset(val displayName: String) {
    CLASSIC_TRICOLOUR("Classic Tricolour"),
    SOFT_PASTEL("Soft Pastel"),
    VIBRANT_FESTIVAL("Vibrant Festival"),
    FLORAL_TRICOLOUR("Floral Tricolour"),
    MINIMALIST("Minimalist"),
    GOLD_ACCENTED("Gold-Accented"),
    MONOCHROME_OUTLINE("Monochrome Outline"),
    CUSTOM("Custom Palette")
}

data class TricolourPalette(
    val saffron: Int = OfficialFlagColors.SAFFRON,
    val white: Int = OfficialFlagColors.WHITE,
    val green: Int = OfficialFlagColors.INDIA_GREEN,
    val chakra: Int = OfficialFlagColors.ASHOKA_NAVY,
    val accent: Int = 0xFFD4A017.toInt(),
    val background: Int = 0xFFFFFBF4.toInt()
) {
    companion object {
        fun forPreset(preset: PalettePreset): TricolourPalette = when (preset) {
            PalettePreset.CLASSIC_TRICOLOUR -> TricolourPalette(
                saffron = OfficialFlagColors.SAFFRON,
                white = OfficialFlagColors.WHITE,
                green = OfficialFlagColors.INDIA_GREEN,
                chakra = OfficialFlagColors.ASHOKA_NAVY,
                accent = 0xFFD4A017.toInt(),
                background = 0xFFFFFDF8.toInt()
            )
            PalettePreset.SOFT_PASTEL -> TricolourPalette(
                saffron = 0xFFFFB870.toInt(),
                white = 0xFFFFFDF9.toInt(),
                green = 0xFF56B85C.toInt(),
                chakra = 0xFF2B3A8C.toInt(),
                accent = 0xFFE3C567.toInt(),
                background = 0xFFFAF6F0.toInt()
            )
            PalettePreset.VIBRANT_FESTIVAL -> TricolourPalette(
                saffron = 0xFFFF7A00.toInt(),
                white = 0xFFFFFFFF.toInt(),
                green = 0xFF0A9900.toInt(),
                chakra = 0xFF000099.toInt(),
                accent = 0xFFFFC824.toInt(),
                background = 0xFF151A2E.toInt()
            )
            PalettePreset.FLORAL_TRICOLOUR -> TricolourPalette(
                saffron = 0xFFF58B20.toInt(),
                white = 0xFFFFFBF2.toInt(),
                green = 0xFF1B7F18.toInt(),
                chakra = 0xFF0E1F7A.toInt(),
                accent = 0xFFE6A82E.toInt(),
                background = 0xFFF7F2E8.toInt()
            )
            PalettePreset.MINIMALIST -> TricolourPalette(
                saffron = 0xFFF2912B.toInt(),
                white = 0xFFFAFAFA.toInt(),
                green = 0xFF188010.toInt(),
                chakra = 0xFF0A146B.toInt(),
                accent = 0xFFB8B0A4.toInt(),
                background = 0xFFFFFFFF.toInt()
            )
            PalettePreset.GOLD_ACCENTED -> TricolourPalette(
                saffron = OfficialFlagColors.SAFFRON,
                white = 0xFFFFFDF5.toInt(),
                green = OfficialFlagColors.INDIA_GREEN,
                chakra = OfficialFlagColors.ASHOKA_NAVY,
                accent = 0xFFD4AF37.toInt(),
                background = 0xFF13192C.toInt()
            )
            PalettePreset.MONOCHROME_OUTLINE -> TricolourPalette(
                saffron = 0xFF222222.toInt(),
                white = 0xFFFFFFFF.toInt(),
                green = 0xFF444444.toInt(),
                chakra = 0xFF111111.toInt(),
                accent = 0xFF666666.toInt(),
                background = 0xFFFFFFFF.toInt()
            )
            PalettePreset.CUSTOM -> TricolourPalette()
        }
    }
}

data class FlagColorCompliance(
    val isCompliant: Boolean,
    val warnings: List<String>,
    val saffronDeviation: Float,
    val greenDeviation: Float,
    val chakraDeviation: Float
)

object FlagColorValidator {
    private const val MAX_RECOMMENDED_DISTANCE = 68f

    fun validate(palette: TricolourPalette, preset: PalettePreset): FlagColorCompliance {
        if (preset == PalettePreset.MONOCHROME_OUTLINE) {
            return FlagColorCompliance(
                isCompliant = true,
                warnings = emptyList(),
                saffronDeviation = 0f,
                greenDeviation = 0f,
                chakraDeviation = 0f
            )
        }
        val saffronDist = rgbDistance(palette.saffron, OfficialFlagColors.SAFFRON)
        val greenDist = rgbDistance(palette.green, OfficialFlagColors.INDIA_GREEN)
        val chakraDist = rgbDistance(palette.chakra, OfficialFlagColors.ASHOKA_NAVY)
        val warnings = buildList {
            if (saffronDist > MAX_RECOMMENDED_DISTANCE) {
                add("Primary Saffron deviates significantly from official #FF9933.")
            }
            if (greenDist > MAX_RECOMMENDED_DISTANCE) {
                add("Secondary India Green deviates significantly from official #138808.")
            }
            if (chakraDist > MAX_RECOMMENDED_DISTANCE) {
                add("Ashoka Chakra colour deviates significantly from official Navy Blue #000080.")
            }
        }
        return FlagColorCompliance(
            isCompliant = warnings.isEmpty(),
            warnings = warnings,
            saffronDeviation = saffronDist,
            greenDeviation = greenDist,
            chakraDeviation = chakraDist
        )
    }

    fun rgbDistance(colorA: Int, colorB: Int): Float {
        val dr = (((colorA shr 16) and 0xFF) - ((colorB shr 16) and 0xFF)).toDouble()
        val dg = (((colorA shr 8) and 0xFF) - ((colorB shr 8) and 0xFF)).toDouble()
        val db = ((colorA and 0xFF) - (colorB and 0xFF)).toDouble()
        return sqrt(dr.pow(2) + dg.pow(2) + db.pow(2)).toFloat()
    }
}

enum class RangoliStyle(val displayName: String, val subtitle: String) {
    TRADITIONAL_CIRCULAR("Traditional Circular", "Classic concentric floor rangoli"),
    GEOMETRIC("Geometric", "Star polygons, diamonds & precision bands"),
    FLORAL("Floral", "Layered blossoms, buds & leafy vines"),
    MANDALA("Mandala", "Sacred multi-ring radial symmetry"),
    PEACOCK_INSPIRED("Peacock Inspired", "Graceful plume arcs & tail-eye motifs"),
    LOTUS_INSPIRED("Lotus Inspired", "Tiered sacred lotus petals & buds"),
    ASHOKA_CHAKRA_INSPIRED("Chakra Inspired", "24-spoke emblem framed in Tricolour"),
    MODERN_MINIMALIST("Modern Minimalist", "Clean architectural rings & negative space"),
    COMPETITION_INTRICATE("Competition Intricate", "Dense exhibition-grade multi-layer detail"),
    FREEFORM_ARTISTIC("Freeform Artistic", "Flowing ribbons, paisley & organic balance")
}

enum class CompositionShape(val displayName: String) {
    CIRCULAR("Circular"),
    SQUARE("Square"),
    RECTANGULAR("Rectangular"),
    FREEFORM("Freeform")
}

enum class RangoliTechnique(val displayName: String) {
    PETAL_BASED("Petal-Based"),
    DOT_GRID("Dot-Grid (Sikku)"),
    CONTINUOUS_LINE("Continuous-Line"),
    LAYERED("Layered Relief"),
    MULTI_RING_MANDALA("Multi-Ring Mandala"),
    FLORAL_LEAF("Floral & Leaf")
}

enum class BorderStyle(val displayName: String) {
    NONE("None"),
    SCALLOPED_PETALS("Scalloped Petals"),
    GEOMETRIC_DIAMOND("Geometric Diamond"),
    TRADITIONAL_KOLLAM("Traditional Kolam"),
    TRICOLOUR_RIBBON("Tricolour Ribbon"),
    LOTUS_GARLAND("Lotus Garland"),
    DOT_LACE("Dot Lace"),
    PEACOCK_FEATHER("Peacock Crest")
}

enum class ChakraPlacement(val displayName: String) {
    CENTER("Center"),
    TOP_CENTER("Top Focal"),
    OFFSET_WATERMARK("Artistic Offset"),
    QUAD_CORNERS("Four Corners"),
    NONE("Hidden")
}

enum class ChakraFrameStyle(val displayName: String) {
    NONE("Clean Rim"),
    LOTUS_HALO("Lotus Halo"),
    GOLD_BEADS("Golden Beads"),
    SUNBURST("Sunburst Rays"),
    TRICOLOUR_RING("Tricolour Aura")
}

enum class ComplexityLevel(val displayName: String, val ringCountRange: IntRange) {
    BEGINNER("Beginner", 3..4),
    INTERMEDIATE("Intermediate", 4..6),
    ADVANCED("Advanced", 6..7),
    EXPERT("Expert", 7..9)
}

enum class CompetitionCategory(
    val displayName: String,
    val defaultStyle: RangoliStyle,
    val defaultShape: CompositionShape,
    val defaultSizeLabel: String,
    val baseMinutes: Int
) {
    SCHOOL_RANGOLI("School-Level Rangoli", RangoliStyle.LOTUS_INSPIRED, CompositionShape.CIRCULAR, "3 ft × 3 ft", 45),
    COLLEGE_RANGOLI("College-Level Rangoli", RangoliStyle.PEACOCK_INSPIRED, CompositionShape.CIRCULAR, "5 ft × 5 ft", 90),
    OFFICE_INSTITUTIONAL("Office & Institutional", RangoliStyle.MODERN_MINIMALIST, CompositionShape.SQUARE, "4 ft × 4 ft", 60),
    REPUBLIC_DAY_ART("Republic Day Artwork", RangoliStyle.ASHOKA_CHAKRA_INSPIRED, CompositionShape.CIRCULAR, "5 ft × 5 ft", 75),
    INDEPENDENCE_DAY_ART("Independence Day Artwork", RangoliStyle.FLORAL, CompositionShape.CIRCULAR, "5 ft × 5 ft", 75),
    NATIONAL_FESTIVAL("National Festivals", RangoliStyle.TRADITIONAL_CIRCULAR, CompositionShape.CIRCULAR, "6 ft × 6 ft", 95),
    POSTER_MAKING("Poster-Making Competition", RangoliStyle.FREEFORM_ARTISTIC, CompositionShape.RECTANGULAR, "A3 / 18 × 24 in", 60),
    DIGITAL_ART("Digital Art Competition", RangoliStyle.MANDALA, CompositionShape.SQUARE, "4096 × 4096 px", 50),
    TRADITIONAL_FLOOR("Traditional Floor Rangoli", RangoliStyle.TRADITIONAL_CIRCULAR, CompositionShape.CIRCULAR, "6 ft × 6 ft", 110),
    ADVANCED_MANDALA("Advanced Mandala Competition", RangoliStyle.COMPETITION_INTRICATE, CompositionShape.CIRCULAR, "8 ft × 8 ft", 150)
}

enum class MotifType {
    LOTUS_PETAL,
    POINTED_PETAL,
    PEACOCK_PLUME,
    DIAMOND_LATTICE,
    TEARDROP_PAISLEY,
    CONTINUOUS_WAVE,
    CHEVRON_STAR,
    DOT_CLUSTER,
    LEAF_VINE,
    SCALLOP_ARCH,
    INTERLOCKING_LOOPS,
    SUN_RAYS
}

enum class ColorSlot {
    SAFFRON,
    WHITE,
    GREEN,
    CHAKRA,
    ACCENT
}

data class AshokaChakraConfig(
    val enabled: Boolean = true,
    val placement: ChakraPlacement = ChakraPlacement.CENTER,
    val scale: Float = 0.22f,
    val spokes: Int = 24,
    val spokeThickness: Float = 1.0f,
    val outerRingThickness: Float = 1.0f,
    val hubSize: Float = 0.20f,
    val colorArgb: Int = OfficialFlagColors.ASHOKA_NAVY,
    val rotationDeg: Float = 0f,
    val decorativeFrame: ChakraFrameStyle = ChakraFrameStyle.GOLD_BEADS,
    val showSymmetryGuide: Boolean = false
)

data class RingLayerSpec(
    val motifType: MotifType,
    val innerRadius: Float,
    val outerRadius: Float,
    val foldMultiplier: Int = 1,
    val colorSlot: ColorSlot,
    val secondaryColorSlot: ColorSlot = ColorSlot.WHITE,
    val strokeOnly: Boolean = false,
    val phaseOffsetDeg: Float = 0f,
    val detailDensity: Float = 0.7f,
    val hasInnerVein: Boolean = true,
    val hasTipDots: Boolean = true,
    val opacity: Float = 1.0f
)

enum class LayerBlendMode(val displayName: String) {
    NORMAL("Normal"),
    MULTIPLY("Multiply"),
    SCREEN("Screen"),
    OVERLAY("Overlay"),
    DARKEN("Darken"),
    LIGHTEN("Lighten"),
    SOFT_LIGHT("Soft Light"),
    ADD("Add")
}

data class LayerSettings(
    val backgroundVisible: Boolean = true,
    val backgroundOpacity: Float = 1f,
    val mainPatternVisible: Boolean = true,
    val mainPatternOpacity: Float = 1f,
    val mainPatternBlend: LayerBlendMode = LayerBlendMode.NORMAL,
    val chakraVisible: Boolean = true,
    val chakraOpacity: Float = 1f,
    val chakraBlend: LayerBlendMode = LayerBlendMode.NORMAL,
    val decorativeVisible: Boolean = true,
    val decorativeOpacity: Float = 1f,
    val decorativeBlend: LayerBlendMode = LayerBlendMode.NORMAL,
    val bordersVisible: Boolean = true,
    val bordersOpacity: Float = 1f,
    val bordersBlend: LayerBlendMode = LayerBlendMode.NORMAL,
    val stickersVisible: Boolean = true,
    val stickersOpacity: Float = 1f,
    val stickersBlend: LayerBlendMode = LayerBlendMode.NORMAL,
    val textVisible: Boolean = true,
    val textOpacity: Float = 1f,
    val textBlend: LayerBlendMode = LayerBlendMode.NORMAL,
    val freehandVisible: Boolean = true,
    val freehandOpacity: Float = 1f,
    val freehandBlend: LayerBlendMode = LayerBlendMode.NORMAL
)

data class DesignConfig(
    val designId: String,
    val seed: Long,
    val title: String,
    val style: RangoliStyle = RangoliStyle.TRADITIONAL_CIRCULAR,
    val shape: CompositionShape = CompositionShape.CIRCULAR,
    val technique: RangoliTechnique = RangoliTechnique.PETAL_BASED,
    val symmetryFold: Int = 12,
    val complexity: ComplexityLevel = ComplexityLevel.INTERMEDIATE,
    val palettePreset: PalettePreset = PalettePreset.CLASSIC_TRICOLOUR,
    val palette: TricolourPalette = TricolourPalette.forPreset(PalettePreset.CLASSIC_TRICOLOUR),
    val colorIntensity: Float = 1.0f,
    val patternDensity: Float = 0.75f,
    val spacing: Float = 0.02f,
    val rotationDeg: Float = 0f,
    val borderStyle: BorderStyle = BorderStyle.SCALLOPED_PETALS,
    val chakraConfig: AshokaChakraConfig = AshokaChakraConfig(),
    val rings: List<RingLayerSpec> = emptyList(),
    val dotGridRows: Int = 9,
    val showDotGrid: Boolean = false,
    val asymmetricAccent: Boolean = false,
    val competitionCategory: CompetitionCategory? = null,
    val overlayText: String = "",
    val layers: LayerSettings = LayerSettings(),
    val canvasWidthPx: Int = 2048,
    val canvasHeightPx: Int = 2048
)

data class ConstructionStep(
    val stepNumber: Int,
    val title: String,
    val description: String,
    val stageCutoff: Int,
    val materialsHint: String,
    val tip: String
)

data class CompetitionBrief(
    val designTitle: String,
    val designId: String,
    val categoryName: String,
    val difficultyLabel: String,
    val suggestedPhysicalSize: String,
    val suggestedMaterials: List<String>,
    val estimatedMinutes: Int,
    val saffronPercent: Int,
    val whitePercent: Int,
    val greenPercent: Int,
    val navyPercent: Int,
    val steps: List<ConstructionStep>
)

// Studio Freehand & Artwork Layer Models (normalized 0f..1f coordinates for resolution independence)
enum class StudioTool(val displayName: String) {
    BRUSH("Brush"),
    PENCIL("Pencil"),
    ERASER("Eraser"),
    SHAPE("Shapes"),
    STICKER("Stickers"),
    FILL("Fill BG"),
    CHAKRA("Chakra"),
    TEXT("Text"),
    BORDER("Border"),
    PAN_ZOOM("Pan/Zoom")
}

enum class StudioShapeKind(val displayName: String) {
    CIRCLE("Circle"),
    RECTANGLE("Rectangle"),
    DIAMOND("Diamond"),
    STAR_8("8-Point Star"),
    LOTUS_PETAL("Lotus Petal"),
    LINE("Line")
}

enum class StickerCategory(val displayName: String) {
    MONUMENTS("National Monuments"),
    FLAGS("Flags & Ribbons"),
    BADGES("Patriotic Badges")
}

enum class PatrioticStickerKind(val displayName: String, val category: StickerCategory) {
    INDIA_GATE("India Gate", StickerCategory.MONUMENTS),
    RED_FORT("Red Fort", StickerCategory.MONUMENTS),
    TAJ_MAHAL("Taj Mahal", StickerCategory.MONUMENTS),
    ASHOKA_PILLAR("Ashoka Pillar", StickerCategory.MONUMENTS),
    WAVING_TRICOLOUR_FLAG("Tricolour Flag", StickerCategory.FLAGS),
    TRICOLOUR_RIBBON("Tricolour Ribbon", StickerCategory.FLAGS),
    FLAG_SHIELD("Tricolour Shield", StickerCategory.FLAGS),
    REPUBLIC_DAY_BADGE("Republic Day Badge", StickerCategory.BADGES),
    INDEPENDENCE_DAY_BADGE("15 Aug Badge", StickerCategory.BADGES),
    LOTUS_HERITAGE_CREST("Lotus Crest", StickerCategory.BADGES)
}

data class StudioStickerItem(
    val kind: PatrioticStickerKind,
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val scale: Float = 0.24f,
    val rotationDeg: Float = 0f,
    val opacity: Float = 1f,
    val tintOverrideArgb: Int? = null
)

enum class FlagCompositionTemplate(val displayName: String) {
    NONE("Blank / Current Design"),
    TRICOLOUR_WAVE("Tricolour Flowing Wave"),
    RADIAL_SUNBURST("Tricolour Sunburst"),
    DIAGONAL_RIBBON("Diagonal Tricolour Sash"),
    POSTER_FRAME("Ceremonial Poster Frame"),
    MANDALA_MEDALLION("Tricolour Medallion")
}

data class NormalizedPoint(val x: Float, val y: Float)

data class StudioStroke(
    val points: List<NormalizedPoint>,
    val colorArgb: Int,
    val strokeWidthFraction: Float,
    val isPencil: Boolean = false,
    val isEraser: Boolean = false,
    val mirrorSymmetryFold: Int = 1,
    val alpha: Float = 1f
)

data class StudioShapeItem(
    val kind: StudioShapeKind,
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val colorArgb: Int,
    val filled: Boolean = true,
    val strokeWidthFraction: Float = 0.006f
)

data class StudioTextItem(
    val text: String,
    val x: Float,
    val y: Float,
    val colorArgb: Int,
    val sizeFraction: Float = 0.055f,
    val bold: Boolean = true,
    val serif: Boolean = true
)

data class StudioDrawingState(
    val flagTemplate: FlagCompositionTemplate = FlagCompositionTemplate.NONE,
    val strokes: List<StudioStroke> = emptyList(),
    val shapes: List<StudioShapeItem> = emptyList(),
    val stickers: List<StudioStickerItem> = emptyList(),
    val texts: List<StudioTextItem> = emptyList(),
    val importedImagePath: String? = null,
    val importedImageAlpha: Float = 0.35f,
    val backgroundOverrideArgb: Int? = null
)
