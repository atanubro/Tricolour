package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.core.data.Design
import com.example.core.engine.ComplexityLevel
import com.example.core.engine.DesignConfigJson
import com.example.core.engine.DesignVectorRenderer
import com.example.core.engine.LayerBlendMode
import com.example.core.engine.LayerSettings
import com.example.core.engine.PatrioticStickerKind
import com.example.core.engine.PatrioticStickerRenderer
import com.example.core.engine.ProceduralDesignGenerator
import com.example.core.engine.RangoliStyle
import com.example.core.engine.StudioDrawingState
import com.example.core.engine.StudioStickerItem
import com.example.core.engine.TricolourPalette
import com.example.core.export.ArtworkExportManager
import com.example.core.export.BatchExportFormat
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.FileInputStream
import java.util.zip.ZipInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AdvancedStudioAndBatchExportTest {

    @Test
    fun layerBlendModesAndStickersRoundTripThroughJson() {
        val base = ProceduralDesignGenerator.generateDesign(
            seed = 20260815L,
            style = RangoliStyle.LOTUS_INSPIRED,
            complexity = ComplexityLevel.INTERMEDIATE
        ).copy(
            layers = LayerSettings(
                mainPatternOpacity = 0.85f,
                mainPatternBlend = LayerBlendMode.MULTIPLY,
                chakraOpacity = 0.92f,
                chakraBlend = LayerBlendMode.OVERLAY,
                bordersBlend = LayerBlendMode.SCREEN,
                decorativeBlend = LayerBlendMode.SOFT_LIGHT,
                stickersVisible = true,
                stickersOpacity = 0.88f,
                stickersBlend = LayerBlendMode.DARKEN,
                textBlend = LayerBlendMode.ADD,
                freehandBlend = LayerBlendMode.LIGHTEN
            )
        )
        val studio = StudioDrawingState(
            stickers = listOf(
                StudioStickerItem(
                    kind = PatrioticStickerKind.INDIA_GATE,
                    x = 0.35f,
                    y = 0.42f,
                    scale = 0.24f,
                    rotationDeg = 15f
                ),
                StudioStickerItem(
                    kind = PatrioticStickerKind.REPUBLIC_DAY_BADGE,
                    x = 0.72f,
                    y = 0.25f,
                    scale = 0.18f,
                    rotationDeg = -10f
                )
            )
        )

        val decodedDesign = DesignConfigJson.decodeDesign(DesignConfigJson.encodeDesign(base))
        assertNotNull(decodedDesign)
        assertEquals(LayerBlendMode.MULTIPLY, decodedDesign!!.layers.mainPatternBlend)
        assertEquals(LayerBlendMode.OVERLAY, decodedDesign.layers.chakraBlend)
        assertEquals(LayerBlendMode.SCREEN, decodedDesign.layers.bordersBlend)
        assertEquals(LayerBlendMode.SOFT_LIGHT, decodedDesign.layers.decorativeBlend)
        assertEquals(LayerBlendMode.DARKEN, decodedDesign.layers.stickersBlend)
        assertEquals(LayerBlendMode.ADD, decodedDesign.layers.textBlend)
        assertEquals(LayerBlendMode.LIGHTEN, decodedDesign.layers.freehandBlend)
        assertEquals(0.88f, decodedDesign.layers.stickersOpacity, 0.01f)

        val decodedStudio = DesignConfigJson.decodeStudioState(DesignConfigJson.encodeStudioState(studio))
        assertEquals(2, decodedStudio.stickers.size)
        assertEquals(PatrioticStickerKind.INDIA_GATE, decodedStudio.stickers[0].kind)
        assertEquals(PatrioticStickerKind.REPUBLIC_DAY_BADGE, decodedStudio.stickers[1].kind)
        assertEquals(15f, decodedStudio.stickers[0].rotationDeg, 0.01f)
    }

    @Test
    fun patrioticStickerRendererRendersAllVectorStickersAndBlendLayersCleanly() {
        val palette = TricolourPalette()
        PatrioticStickerKind.entries.forEach { kind ->
            val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.drawColor(Color.TRANSPARENT)
            canvas.save()
            canvas.translate(64f, 64f)
            PatrioticStickerRenderer.drawStickerCentered(
                canvas = canvas,
                kind = kind,
                size = 100f,
                palette = palette
            )
            canvas.restore()
            assertEquals(128, bmp.width)
            bmp.recycle()
        }

        val config = ProceduralDesignGenerator.generateDesign(seed = 9001L).copy(
            layers = LayerSettings(
                mainPatternOpacity = 0.8f,
                mainPatternBlend = LayerBlendMode.MULTIPLY,
                chakraBlend = LayerBlendMode.OVERLAY,
                stickersOpacity = 0.9f,
                stickersBlend = LayerBlendMode.SCREEN
            )
        )
        val studio = StudioDrawingState(
            stickers = listOf(
                StudioStickerItem(kind = PatrioticStickerKind.RED_FORT, x = 0.5f, y = 0.5f, scale = 0.28f),
                StudioStickerItem(kind = PatrioticStickerKind.WAVING_TRICOLOUR_FLAG, x = 0.25f, y = 0.25f, scale = 0.2f)
            )
        )
        val rendered = DesignVectorRenderer.renderToBitmap(256, 256, config, studio)
        assertEquals(256, rendered.width)
        assertEquals(256, rendered.height)
        rendered.recycle()
    }

    @Test
    fun batchExportCreatesValidZipArchiveAndCombinedMultiPagePdf() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val exportManager = ArtworkExportManager(context)

        val d1Config = ProceduralDesignGenerator.generateDesign(seed = 101L, style = RangoliStyle.MANDALA)
        val d2Config = ProceduralDesignGenerator.generateDesign(seed = 202L, style = RangoliStyle.PEACOCK_INSPIRED)
        val designs = listOf(
            Design(
                id = 1L,
                designCode = d1Config.designId,
                title = "Republic Lotus",
                styleName = d1Config.style.displayName,
                categoryName = "Republic Day Artwork",
                designConfigJson = DesignConfigJson.encodeDesign(d1Config),
                studioStateJson = ""
            ),
            Design(
                id = 2L,
                designCode = d2Config.designId,
                title = "Peacock Chakra",
                styleName = d2Config.style.displayName,
                categoryName = "Traditional Floor Rangoli",
                designConfigJson = DesignConfigJson.encodeDesign(d2Config),
                studioStateJson = ""
            )
        )

        // 1. Verify ZIP Archive export
        val zipArtifact = exportManager.exportBatchToCache(
            designs = designs,
            format = BatchExportFormat.ZIP_ARCHIVE,
            resolutionPx = 512,
            creatorName = "Aarav"
        )
        assertTrue(zipArtifact.file.exists())
        assertTrue(zipArtifact.file.length() > 100L)
        assertEquals("application/zip", zipArtifact.mimeType)

        val entries = mutableMapOf<String, ByteArray>()
        ZipInputStream(FileInputStream(zipArtifact.file)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = zis.readBytes()
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        assertEquals(3, entries.size)
        assertTrue(entries.containsKey("manifest.json"))
        assertEquals(2, entries.keys.count { it.endsWith(".png") })
        val manifest = JSONObject(String(entries.getValue("manifest.json"), Charsets.UTF_8))
        assertEquals(2, manifest.getInt("count"))
        assertEquals("Aarav", manifest.getString("creator"))

        // 2. Verify Combined Multi-Page PDF export
        val pdfArtifact = exportManager.exportBatchToCache(
            designs = designs,
            format = BatchExportFormat.COMBINED_PDF,
            creatorName = "Aarav"
        )
        assertTrue(pdfArtifact.file.exists())
        assertTrue(pdfArtifact.file.length() > 100L)
        assertEquals("application/pdf", pdfArtifact.mimeType)
        val pdfHeader = pdfArtifact.file.readBytes().copyOfRange(0, 5).toString(Charsets.US_ASCII)
        assertEquals("%PDF-", pdfHeader)
    }
}
