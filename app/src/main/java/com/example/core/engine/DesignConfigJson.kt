package com.example.core.engine

import org.json.JSONArray
import org.json.JSONObject

/**
 * Lossless zero-reflection JSON serializer for Room persistence of editable vector
 * DesignConfig and StudioDrawingState objects.
 */
object DesignConfigJson {

    fun encodeDesign(config: DesignConfig): String {
        val root = JSONObject()
        root.put("designId", config.designId)
        root.put("seed", config.seed)
        root.put("title", config.title)
        root.put("style", config.style.name)
        root.put("shape", config.shape.name)
        root.put("technique", config.technique.name)
        root.put("symmetryFold", config.symmetryFold)
        root.put("complexity", config.complexity.name)
        root.put("palettePreset", config.palettePreset.name)
        root.put("colorIntensity", config.colorIntensity.toDouble())
        root.put("patternDensity", config.patternDensity.toDouble())
        root.put("spacing", config.spacing.toDouble())
        root.put("rotationDeg", config.rotationDeg.toDouble())
        root.put("borderStyle", config.borderStyle.name)
        root.put("dotGridRows", config.dotGridRows)
        root.put("showDotGrid", config.showDotGrid)
        root.put("asymmetricAccent", config.asymmetricAccent)
        root.put("competitionCategory", config.competitionCategory?.name ?: "")
        root.put("overlayText", config.overlayText)
        root.put("canvasWidthPx", config.canvasWidthPx)
        root.put("canvasHeightPx", config.canvasHeightPx)

        val pal = JSONObject().apply {
            put("saffron", config.palette.saffron)
            put("white", config.palette.white)
            put("green", config.palette.green)
            put("chakra", config.palette.chakra)
            put("accent", config.palette.accent)
            put("background", config.palette.background)
        }
        root.put("palette", pal)

        val cc = config.chakraConfig
        val chakraObj = JSONObject().apply {
            put("enabled", cc.enabled)
            put("placement", cc.placement.name)
            put("scale", cc.scale.toDouble())
            put("spokes", cc.spokes)
            put("spokeThickness", cc.spokeThickness.toDouble())
            put("outerRingThickness", cc.outerRingThickness.toDouble())
            put("hubSize", cc.hubSize.toDouble())
            put("colorArgb", cc.colorArgb)
            put("rotationDeg", cc.rotationDeg.toDouble())
            put("decorativeFrame", cc.decorativeFrame.name)
            put("showSymmetryGuide", cc.showSymmetryGuide)
        }
        root.put("chakra", chakraObj)

        val l = config.layers
        val layersObj = JSONObject().apply {
            put("bgV", l.backgroundVisible); put("bgO", l.backgroundOpacity.toDouble())
            put("mpV", l.mainPatternVisible); put("mpO", l.mainPatternOpacity.toDouble()); put("mpB", l.mainPatternBlend.name)
            put("chV", l.chakraVisible); put("chO", l.chakraOpacity.toDouble()); put("chB", l.chakraBlend.name)
            put("dcV", l.decorativeVisible); put("dcO", l.decorativeOpacity.toDouble()); put("dcB", l.decorativeBlend.name)
            put("bdV", l.bordersVisible); put("bdO", l.bordersOpacity.toDouble()); put("bdB", l.bordersBlend.name)
            put("stV", l.stickersVisible); put("stO", l.stickersOpacity.toDouble()); put("stB", l.stickersBlend.name)
            put("txV", l.textVisible); put("txO", l.textOpacity.toDouble()); put("txB", l.textBlend.name)
            put("fhV", l.freehandVisible); put("fhO", l.freehandOpacity.toDouble()); put("fhB", l.freehandBlend.name)
        }
        root.put("layers", layersObj)

        val ringsArr = JSONArray()
        config.rings.forEach { ring ->
            ringsArr.put(JSONObject().apply {
                put("motifType", ring.motifType.name)
                put("innerRadius", ring.innerRadius.toDouble())
                put("outerRadius", ring.outerRadius.toDouble())
                put("foldMultiplier", ring.foldMultiplier)
                put("colorSlot", ring.colorSlot.name)
                put("secondaryColorSlot", ring.secondaryColorSlot.name)
                put("strokeOnly", ring.strokeOnly)
                put("phaseOffsetDeg", ring.phaseOffsetDeg.toDouble())
                put("detailDensity", ring.detailDensity.toDouble())
                put("hasInnerVein", ring.hasInnerVein)
                put("hasTipDots", ring.hasTipDots)
                put("opacity", ring.opacity.toDouble())
            })
        }
        root.put("rings", ringsArr)
        return root.toString()
    }

    fun decodeDesign(json: String): DesignConfig? = runCatching {
        val root = JSONObject(json)
        val pal = root.optJSONObject("palette")
        val palette = if (pal != null) {
            TricolourPalette(
                saffron = pal.optInt("saffron", OfficialFlagColors.SAFFRON),
                white = pal.optInt("white", OfficialFlagColors.WHITE),
                green = pal.optInt("green", OfficialFlagColors.INDIA_GREEN),
                chakra = pal.optInt("chakra", OfficialFlagColors.ASHOKA_NAVY),
                accent = pal.optInt("accent", 0xFFD4A017.toInt()),
                background = pal.optInt("background", 0xFFFFFDF8.toInt())
            )
        } else TricolourPalette()

        val cObj = root.optJSONObject("chakra")
        val chakra = if (cObj != null) {
            AshokaChakraConfig(
                enabled = cObj.optBoolean("enabled", true),
                placement = enumValueOrDefault(cObj.optString("placement"), ChakraPlacement.CENTER),
                scale = cObj.optDouble("scale", 0.22).toFloat(),
                spokes = cObj.optInt("spokes", 24),
                spokeThickness = cObj.optDouble("spokeThickness", 1.0).toFloat(),
                outerRingThickness = cObj.optDouble("outerRingThickness", 1.0).toFloat(),
                hubSize = cObj.optDouble("hubSize", 0.20).toFloat(),
                colorArgb = cObj.optInt("colorArgb", OfficialFlagColors.ASHOKA_NAVY),
                rotationDeg = cObj.optDouble("rotationDeg", 0.0).toFloat(),
                decorativeFrame = enumValueOrDefault(cObj.optString("decorativeFrame"), ChakraFrameStyle.GOLD_BEADS),
                showSymmetryGuide = cObj.optBoolean("showSymmetryGuide", false)
            )
        } else AshokaChakraConfig()

        val lObj = root.optJSONObject("layers")
        val layers = if (lObj != null) {
            LayerSettings(
                backgroundVisible = lObj.optBoolean("bgV", true),
                backgroundOpacity = lObj.optDouble("bgO", 1.0).toFloat(),
                mainPatternVisible = lObj.optBoolean("mpV", true),
                mainPatternOpacity = lObj.optDouble("mpO", 1.0).toFloat(),
                mainPatternBlend = enumValueOrDefault(lObj.optString("mpB"), LayerBlendMode.NORMAL),
                chakraVisible = lObj.optBoolean("chV", true),
                chakraOpacity = lObj.optDouble("chO", 1.0).toFloat(),
                chakraBlend = enumValueOrDefault(lObj.optString("chB"), LayerBlendMode.NORMAL),
                decorativeVisible = lObj.optBoolean("dcV", true),
                decorativeOpacity = lObj.optDouble("dcO", 1.0).toFloat(),
                decorativeBlend = enumValueOrDefault(lObj.optString("dcB"), LayerBlendMode.NORMAL),
                bordersVisible = lObj.optBoolean("bdV", true),
                bordersOpacity = lObj.optDouble("bdO", 1.0).toFloat(),
                bordersBlend = enumValueOrDefault(lObj.optString("bdB"), LayerBlendMode.NORMAL),
                stickersVisible = lObj.optBoolean("stV", true),
                stickersOpacity = lObj.optDouble("stO", 1.0).toFloat(),
                stickersBlend = enumValueOrDefault(lObj.optString("stB"), LayerBlendMode.NORMAL),
                textVisible = lObj.optBoolean("txV", true),
                textOpacity = lObj.optDouble("txO", 1.0).toFloat(),
                textBlend = enumValueOrDefault(lObj.optString("txB"), LayerBlendMode.NORMAL),
                freehandVisible = lObj.optBoolean("fhV", true),
                freehandOpacity = lObj.optDouble("fhO", 1.0).toFloat(),
                freehandBlend = enumValueOrDefault(lObj.optString("fhB"), LayerBlendMode.NORMAL)
            )
        } else LayerSettings()

        val rings = mutableListOf<RingLayerSpec>()
        val ringsArr = root.optJSONArray("rings")
        if (ringsArr != null) {
            for (i in 0 until ringsArr.length()) {
                val r = ringsArr.getJSONObject(i)
                rings.add(
                    RingLayerSpec(
                        motifType = enumValueOrDefault(r.optString("motifType"), MotifType.LOTUS_PETAL),
                        innerRadius = r.optDouble("innerRadius", 0.25).toFloat(),
                        outerRadius = r.optDouble("outerRadius", 0.45).toFloat(),
                        foldMultiplier = r.optInt("foldMultiplier", 1),
                        colorSlot = enumValueOrDefault(r.optString("colorSlot"), ColorSlot.SAFFRON),
                        secondaryColorSlot = enumValueOrDefault(r.optString("secondaryColorSlot"), ColorSlot.WHITE),
                        strokeOnly = r.optBoolean("strokeOnly", false),
                        phaseOffsetDeg = r.optDouble("phaseOffsetDeg", 0.0).toFloat(),
                        detailDensity = r.optDouble("detailDensity", 0.7).toFloat(),
                        hasInnerVein = r.optBoolean("hasInnerVein", true),
                        hasTipDots = r.optBoolean("hasTipDots", true),
                        opacity = r.optDouble("opacity", 1.0).toFloat()
                    )
                )
            }
        }

        val compStr = root.optString("competitionCategory", "")
        val compCat = compStr.takeIf { it.isNotBlank() }?.let {
            runCatching { CompetitionCategory.valueOf(it) }.getOrNull()
        }

        DesignConfig(
            designId = root.optString("designId", "TRC-0000-0000"),
            seed = root.optLong("seed", 1L),
            title = root.optString("title", "Tiranga Mandala"),
            style = enumValueOrDefault(root.optString("style"), RangoliStyle.TRADITIONAL_CIRCULAR),
            shape = enumValueOrDefault(root.optString("shape"), CompositionShape.CIRCULAR),
            technique = enumValueOrDefault(root.optString("technique"), RangoliTechnique.PETAL_BASED),
            symmetryFold = root.optInt("symmetryFold", 12),
            complexity = enumValueOrDefault(root.optString("complexity"), ComplexityLevel.INTERMEDIATE),
            palettePreset = enumValueOrDefault(root.optString("palettePreset"), PalettePreset.CLASSIC_TRICOLOUR),
            palette = palette,
            colorIntensity = root.optDouble("colorIntensity", 1.0).toFloat(),
            patternDensity = root.optDouble("patternDensity", 0.75).toFloat(),
            spacing = root.optDouble("spacing", 0.02).toFloat(),
            rotationDeg = root.optDouble("rotationDeg", 0.0).toFloat(),
            borderStyle = enumValueOrDefault(root.optString("borderStyle"), BorderStyle.SCALLOPED_PETALS),
            chakraConfig = chakra,
            rings = rings,
            dotGridRows = root.optInt("dotGridRows", 9),
            showDotGrid = root.optBoolean("showDotGrid", false),
            asymmetricAccent = root.optBoolean("asymmetricAccent", false),
            competitionCategory = compCat,
            overlayText = root.optString("overlayText", ""),
            layers = layers,
            canvasWidthPx = root.optInt("canvasWidthPx", 2048),
            canvasHeightPx = root.optInt("canvasHeightPx", 2048)
        )
    }.getOrNull()

    fun encodeStudioState(state: StudioDrawingState): String {
        val root = JSONObject()
        root.put("flagTemplate", state.flagTemplate.name)
        root.put("importedImagePath", state.importedImagePath ?: "")
        root.put("importedImageAlpha", state.importedImageAlpha.toDouble())
        if (state.backgroundOverrideArgb != null) {
            root.put("backgroundOverrideArgb", state.backgroundOverrideArgb)
        }

        val strokesArr = JSONArray()
        state.strokes.forEach { s ->
            val pts = JSONArray()
            s.points.forEach { p ->
                pts.put(JSONArray().put(p.x.toDouble()).put(p.y.toDouble()))
            }
            strokesArr.put(JSONObject().apply {
                put("points", pts)
                put("colorArgb", s.colorArgb)
                put("width", s.strokeWidthFraction.toDouble())
                put("isPencil", s.isPencil)
                put("isEraser", s.isEraser)
                put("fold", s.mirrorSymmetryFold)
                put("alpha", s.alpha.toDouble())
            })
        }
        root.put("strokes", strokesArr)

        val shapesArr = JSONArray()
        state.shapes.forEach { sh ->
            shapesArr.put(JSONObject().apply {
                put("kind", sh.kind.name)
                put("sx", sh.startX.toDouble()); put("sy", sh.startY.toDouble())
                put("ex", sh.endX.toDouble()); put("ey", sh.endY.toDouble())
                put("colorArgb", sh.colorArgb)
                put("filled", sh.filled)
                put("width", sh.strokeWidthFraction.toDouble())
            })
        }
        root.put("shapes", shapesArr)

        val stickersArr = JSONArray()
        state.stickers.forEach { st ->
            stickersArr.put(JSONObject().apply {
                put("kind", st.kind.name)
                put("x", st.x.toDouble())
                put("y", st.y.toDouble())
                put("scale", st.scale.toDouble())
                put("rot", st.rotationDeg.toDouble())
                put("opacity", st.opacity.toDouble())
                if (st.tintOverrideArgb != null) put("tint", st.tintOverrideArgb)
            })
        }
        root.put("stickers", stickersArr)

        val textsArr = JSONArray()
        state.texts.forEach { t ->
            textsArr.put(JSONObject().apply {
                put("text", t.text)
                put("x", t.x.toDouble()); put("y", t.y.toDouble())
                put("colorArgb", t.colorArgb)
                put("size", t.sizeFraction.toDouble())
                put("bold", t.bold)
                put("serif", t.serif)
            })
        }
        root.put("texts", textsArr)
        return root.toString()
    }

    fun decodeStudioState(json: String?): StudioDrawingState {
        if (json.isNullOrBlank()) return StudioDrawingState()
        return runCatching {
            val root = JSONObject(json)
            val strokes = mutableListOf<StudioStroke>()
            val sArr = root.optJSONArray("strokes")
            if (sArr != null) {
                for (i in 0 until sArr.length()) {
                    val o = sArr.getJSONObject(i)
                    val pArr = o.optJSONArray("points")
                    val pts = mutableListOf<NormalizedPoint>()
                    if (pArr != null) {
                        for (j in 0 until pArr.length()) {
                            val pair = pArr.getJSONArray(j)
                            pts.add(NormalizedPoint(pair.getDouble(0).toFloat(), pair.getDouble(1).toFloat()))
                        }
                    }
                    strokes.add(
                        StudioStroke(
                            points = pts,
                            colorArgb = o.optInt("colorArgb", OfficialFlagColors.SAFFRON),
                            strokeWidthFraction = o.optDouble("width", 0.01).toFloat(),
                            isPencil = o.optBoolean("isPencil", false),
                            isEraser = o.optBoolean("isEraser", false),
                            mirrorSymmetryFold = o.optInt("fold", 1),
                            alpha = o.optDouble("alpha", 1.0).toFloat()
                        )
                    )
                }
            }
            val shapes = mutableListOf<StudioShapeItem>()
            val shArr = root.optJSONArray("shapes")
            if (shArr != null) {
                for (i in 0 until shArr.length()) {
                    val o = shArr.getJSONObject(i)
                    shapes.add(
                        StudioShapeItem(
                            kind = enumValueOrDefault(o.optString("kind"), StudioShapeKind.CIRCLE),
                            startX = o.optDouble("sx", 0.25).toFloat(),
                            startY = o.optDouble("sy", 0.25).toFloat(),
                            endX = o.optDouble("ex", 0.75).toFloat(),
                            endY = o.optDouble("ey", 0.75).toFloat(),
                            colorArgb = o.optInt("colorArgb", OfficialFlagColors.SAFFRON),
                            filled = o.optBoolean("filled", true),
                            strokeWidthFraction = o.optDouble("width", 0.006).toFloat()
                        )
                    )
                }
            }
            val texts = mutableListOf<StudioTextItem>()
            val tArr = root.optJSONArray("texts")
            if (tArr != null) {
                for (i in 0 until tArr.length()) {
                    val o = tArr.getJSONObject(i)
                    texts.add(
                        StudioTextItem(
                            text = o.optString("text", ""),
                            x = o.optDouble("x", 0.5).toFloat(),
                            y = o.optDouble("y", 0.85).toFloat(),
                            colorArgb = o.optInt("colorArgb", OfficialFlagColors.ASHOKA_NAVY),
                            sizeFraction = o.optDouble("size", 0.055).toFloat(),
                            bold = o.optBoolean("bold", true),
                            serif = o.optBoolean("serif", true)
                        )
                    )
                }
            }
            val stickers = mutableListOf<StudioStickerItem>()
            val stArr = root.optJSONArray("stickers")
            if (stArr != null) {
                for (i in 0 until stArr.length()) {
                    val o = stArr.getJSONObject(i)
                    stickers.add(
                        StudioStickerItem(
                            kind = enumValueOrDefault(o.optString("kind"), PatrioticStickerKind.INDIA_GATE),
                            x = o.optDouble("x", 0.5).toFloat(),
                            y = o.optDouble("y", 0.5).toFloat(),
                            scale = o.optDouble("scale", 0.24).toFloat(),
                            rotationDeg = o.optDouble("rot", 0.0).toFloat(),
                            opacity = o.optDouble("opacity", 1.0).toFloat(),
                            tintOverrideArgb = if (o.has("tint")) o.optInt("tint") else null
                        )
                    )
                }
            }
            val imgPath = root.optString("importedImagePath", "").ifBlank { null }
            val bgOverride = if (root.has("backgroundOverrideArgb")) root.optInt("backgroundOverrideArgb") else null
            StudioDrawingState(
                flagTemplate = enumValueOrDefault(root.optString("flagTemplate"), FlagCompositionTemplate.NONE),
                strokes = strokes,
                shapes = shapes,
                stickers = stickers,
                texts = texts,
                importedImagePath = imgPath,
                importedImageAlpha = root.optDouble("importedImageAlpha", 0.35).toFloat(),
                backgroundOverrideArgb = bgOverride
            )
        }.getOrDefault(StudioDrawingState())
    }

    private inline fun <reified T : Enum<T>> enumValueOrDefault(name: String?, default: T): T {
        if (name.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(name) }.getOrDefault(default)
    }
}
