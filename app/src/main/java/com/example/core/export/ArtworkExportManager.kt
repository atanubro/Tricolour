package com.example.core.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.core.data.Design
import com.example.core.engine.CompetitionBrief
import com.example.core.engine.DesignConfig
import com.example.core.engine.DesignConfigJson
import com.example.core.engine.DesignVectorRenderer
import com.example.core.engine.ProceduralDesignGenerator
import com.example.core.engine.RenderOptions
import com.example.core.engine.StudioDrawingState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class ExportFormat(
    val displayName: String,
    val extension: String,
    val mimeType: String,
    val subtitle: String
) {
    PNG_TRANSPARENT("PNG (Transparent)", "png", "image/png", "Crisp vector render with transparent backdrop"),
    PNG_WHITE("PNG (White BG)", "png", "image/png", "Clean white studio background, no watermark"),
    JPEG("JPEG (High Quality)", "jpg", "image/jpeg", "Compact 95% quality image for easy sharing"),
    PDF_A4("Printable PDF (A4)", "pdf", "application/pdf", "High-res A4 layout (210 × 297 mm)"),
    PDF_A3("Printable PDF (A3)", "pdf", "application/pdf", "Large-format A3 poster (297 × 420 mm)"),
    PRINTABLE_OUTLINE_PDF("Rangoli Outline Template", "pdf", "application/pdf", "Outline-only tracing sheet with floor grid"),
    COMPETITION_SHEET_PDF("Competition Submission Sheet", "pdf", "application/pdf", "Official jury sheet with ID, title, size & materials")
}

enum class BatchExportFormat(
    val displayName: String,
    val extension: String,
    val mimeType: String,
    val subtitle: String
) {
    ZIP_ARCHIVE(
        displayName = "ZIP Archive (PNG Bundle + Manifest)",
        extension = "zip",
        mimeType = "application/zip",
        subtitle = "High-resolution PNG for every selected artwork plus JSON manifest"
    ),
    COMBINED_PDF(
        displayName = "Combined Multi-Page PDF",
        extension = "pdf",
        mimeType = "application/pdf",
        subtitle = "Printable A4 portfolio containing one high-res page per selected design"
    )
}

data class ExportRequest(
    val format: ExportFormat,
    val widthPx: Int = 2048,
    val heightPx: Int = 2048,
    val creatorName: String = "Artist",
    val physicalFeet: Int = 4,
    val aiRasterBitmap: Bitmap? = null
)

data class ExportedArtifact(
    val file: File,
    val contentUri: Uri,
    val mimeType: String,
    val fileName: String
)

/**
 * Handles high-resolution PNG, JPEG, A4/A3 PDF, Printable Outline, and Competition Sheet
 * exports without watermarks, using SAF OutputStreams or FileProvider for native sharing.
 */
class ArtworkExportManager(private val context: Context) {

    private val exportCacheDir: File
        get() = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }

    fun suggestedFileName(config: DesignConfig, format: ExportFormat): String {
        val safeTitle = config.title.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifEmpty { "tricolour_design" }
        val suffix = when (format) {
            ExportFormat.PRINTABLE_OUTLINE_PDF -> "_outline"
            ExportFormat.COMPETITION_SHEET_PDF -> "_competition_sheet"
            ExportFormat.PDF_A3 -> "_a3"
            ExportFormat.PDF_A4 -> "_a4"
            ExportFormat.PNG_TRANSPARENT -> "_transparent"
            else -> ""
        }
        return "${safeTitle}_${config.designId.lowercase()}$suffix.${format.extension}"
    }

    suspend fun exportToCache(
        config: DesignConfig,
        studioState: StudioDrawingState,
        request: ExportRequest
    ): ExportedArtifact = withContext(Dispatchers.IO) {
        val fileName = suggestedFileName(config, request.format)
        val outFile = File(exportCacheDir, fileName)
        FileOutputStream(outFile).use { stream ->
            writeExport(stream, config, studioState, request)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
        ExportedArtifact(
            file = outFile,
            contentUri = uri,
            mimeType = request.format.mimeType,
            fileName = fileName
        )
    }

    suspend fun exportToUri(
        destinationUri: Uri,
        config: DesignConfig,
        studioState: StudioDrawingState,
        request: ExportRequest
    ): Boolean = withContext(Dispatchers.IO) {
        val stream = context.contentResolver.openOutputStream(destinationUri) ?: return@withContext false
        stream.use { out ->
            writeExport(out, config, studioState, request)
        }
        true
    }

    fun buildShareIntent(artifact: ExportedArtifact, title: String): Intent {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = artifact.mimeType
            putExtra(Intent.EXTRA_STREAM, artifact.contentUri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, "$title — created with Tricolour Art & Rangoli Studio")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(shareIntent, "Share $title")
    }

    private fun writeExport(
        out: OutputStream,
        config: DesignConfig,
        studioState: StudioDrawingState,
        request: ExportRequest
    ) {
        val w = request.widthPx.coerceIn(512, 4096)
        val h = request.heightPx.coerceIn(512, 4096)

        when (request.format) {
            ExportFormat.PNG_TRANSPARENT -> {
                val bmp = request.aiRasterBitmap ?: DesignVectorRenderer.renderToBitmap(
                    widthPx = w,
                    heightPx = h,
                    config = config,
                    studioState = studioState,
                    options = RenderOptions(transparentBackground = true)
                )
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                if (request.aiRasterBitmap == null) bmp.recycle()
            }
            ExportFormat.PNG_WHITE -> {
                val bmp = request.aiRasterBitmap ?: DesignVectorRenderer.renderToBitmap(
                    widthPx = w,
                    heightPx = h,
                    config = config,
                    studioState = studioState,
                    options = RenderOptions(forceWhiteBackground = true)
                )
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                if (request.aiRasterBitmap == null) bmp.recycle()
            }
            ExportFormat.JPEG -> {
                val bmp = request.aiRasterBitmap ?: DesignVectorRenderer.renderToBitmap(
                    widthPx = w,
                    heightPx = h,
                    config = config,
                    studioState = studioState,
                    options = RenderOptions(forceWhiteBackground = false)
                )
                bmp.compress(Bitmap.CompressFormat.JPEG, 95, out)
                if (request.aiRasterBitmap == null) bmp.recycle()
            }
            ExportFormat.PDF_A4 -> {
                writeStandardPdf(out, 595, 842, config, studioState, request.aiRasterBitmap, outlineOnly = false)
            }
            ExportFormat.PDF_A3 -> {
                writeStandardPdf(out, 842, 1191, config, studioState, request.aiRasterBitmap, outlineOnly = false)
            }
            ExportFormat.PRINTABLE_OUTLINE_PDF -> {
                writeStandardPdf(out, 595, 842, config, studioState, aiBitmap = null, outlineOnly = true)
            }
            ExportFormat.COMPETITION_SHEET_PDF -> {
                val brief = ProceduralDesignGenerator.buildCompetitionBrief(config, request.physicalFeet)
                writeCompetitionSheetPdf(out, config, studioState, brief, request.creatorName, request.aiRasterBitmap)
            }
        }
    }

    private fun writeStandardPdf(
        out: OutputStream,
        pageW: Int,
        pageH: Int,
        config: DesignConfig,
        studioState: StudioDrawingState,
        aiBitmap: Bitmap?,
        outlineOnly: Boolean
    ) {
        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas
        canvas.drawColor(Color.WHITE)

        val margin = pageW * 0.06f
        val artSize = (pageW - margin * 2f).coerceAtMost(pageH - margin * 3f)
        val artLeft = (pageW - artSize) / 2f
        val artTop = (pageH - artSize) / 2f

        if (aiBitmap != null && !outlineOnly) {
            canvas.drawBitmap(aiBitmap, null, RectF(artLeft, artTop, artLeft + artSize, artTop + artSize), null)
        } else {
            canvas.save()
            canvas.translate(artLeft, artTop)
            DesignVectorRenderer.render(
                canvas = canvas,
                width = artSize,
                height = artSize,
                config = config,
                studioState = studioState,
                options = RenderOptions(
                    forceWhiteBackground = true,
                    outlineOnly = outlineOnly,
                    showConstructionGrid = outlineOnly,
                    showSymmetryAxes = outlineOnly
                )
            )
            canvas.restore()
        }

        if (outlineOnly) {
            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1D1A16")
                textSize = 14f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#544B41")
                textSize = 9.5f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            }
            canvas.drawText("Printable Rangoli Outline Template — ${config.title}", margin, margin * 0.85f, headerPaint)
            canvas.drawText(
                "ID: ${config.designId}  |  Symmetry: ${config.symmetryFold}-fold  |  Grid: ${config.dotGridRows}×${config.dotGridRows}",
                margin,
                margin * 1.25f,
                subPaint
            )
        }

        pdf.finishPage(page)
        pdf.writeTo(out)
        pdf.close()
    }

    private fun writeCompetitionSheetPdf(
        out: OutputStream,
        config: DesignConfig,
        studioState: StudioDrawingState,
        brief: CompetitionBrief,
        creatorName: String,
        aiBitmap: Bitmap?
    ) {
        val pageW = 595
        val pageH = 842
        val pdf = PdfDocument()
        val page = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
        val canvas = page.canvas
        canvas.drawColor(Color.WHITE)

        val margin = 36f
        // Top Tricolour thin accent bar
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val segW = (pageW - margin * 2f) / 3f
        barPaint.color = Color.parseColor("#FF9933")
        canvas.drawRect(margin, 24f, margin + segW, 30f, barPaint)
        barPaint.color = Color.parseColor("#E5E0D8")
        canvas.drawRect(margin + segW, 24f, margin + segW * 2f, 30f, barPaint)
        barPaint.color = Color.parseColor("#138808")
        canvas.drawRect(margin + segW * 2f, 24f, margin + segW * 3f, 30f, barPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#131B36")
            textSize = 20f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#544B41")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D1A16")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#000080")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }

        canvas.drawText("COMPETITION SUBMISSION SHEET", margin, 52f, labelPaint)
        canvas.drawText(brief.designTitle, margin, 74f, titlePaint)
        canvas.drawText("Design ID: ${brief.designId}", pageW - margin - 145f, 52f, monoPaint)

        // Artwork frame
        val artSize = 370f
        val artLeft = (pageW - artSize) / 2f
        val artTop = 94f
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
            color = Color.parseColor("#DDD4C7")
        }
        canvas.drawRect(artLeft - 4f, artTop - 4f, artLeft + artSize + 4f, artTop + artSize + 4f, borderPaint)

        if (aiBitmap != null) {
            canvas.drawBitmap(aiBitmap, null, RectF(artLeft, artTop, artLeft + artSize, artTop + artSize), null)
        } else {
            canvas.save()
            canvas.translate(artLeft, artTop)
            DesignVectorRenderer.render(
                canvas = canvas,
                width = artSize,
                height = artSize,
                config = config,
                studioState = studioState,
                options = RenderOptions()
            )
            canvas.restore()
        }

        // Metadata table below artwork
        var y = artTop + artSize + 30f
        val col2 = pageW / 2f + 10f
        canvas.drawText("Creator Name:", margin, y, labelPaint)
        canvas.drawText(creatorName.ifBlank { "Artist" }, margin + 88f, y, bodyPaint)
        canvas.drawText("Category:", col2, y, labelPaint)
        canvas.drawText(brief.categoryName, col2 + 62f, y, bodyPaint)

        y += 20f
        canvas.drawText("Suggested Size:", margin, y, labelPaint)
        canvas.drawText(brief.suggestedPhysicalSize, margin + 88f, y, bodyPaint)
        canvas.drawText("Difficulty / Time:", col2, y, labelPaint)
        canvas.drawText("${brief.difficultyLabel} (~${brief.estimatedMinutes} min)", col2 + 95f, y, bodyPaint)

        y += 20f
        canvas.drawText("Colour Balance:", margin, y, labelPaint)
        canvas.drawText(
            "Saffron ${brief.saffronPercent}%  •  White ${brief.whitePercent}%  •  Green ${brief.greenPercent}%  •  Navy ${brief.navyPercent}%",
            margin + 88f,
            y,
            bodyPaint
        )

        y += 26f
        canvas.drawText("Materials Required:", margin, y, labelPaint)
        brief.suggestedMaterials.take(5).forEach { mat ->
            y += 16f
            canvas.drawText("•  $mat", margin + 8f, y, bodyPaint)
        }

        y += 24f
        canvas.drawText("Construction Highlights:", margin, y, labelPaint)
        brief.steps.take(4).forEach { st ->
            y += 15f
            val summary = "${st.stepNumber}. ${st.title} — ${st.materialsHint}"
            canvas.drawText(summary, margin + 8f, y, bodyPaint)
        }

        pdf.finishPage(page)
        pdf.writeTo(out)
        pdf.close()
    }

    // --- Batch Export (ZIP Archive & Combined Multi-Page PDF) ---

    fun suggestedBatchFileName(count: Int, format: BatchExportFormat): String {
        val safeCount = count.coerceAtLeast(1)
        return "tricolour_studio_batch_${safeCount}_designs.${format.extension}"
    }

    suspend fun exportBatchToCache(
        designs: List<Design>,
        format: BatchExportFormat,
        resolutionPx: Int = 1536,
        creatorName: String = "Artist"
    ): ExportedArtifact = withContext(Dispatchers.IO) {
        require(designs.isNotEmpty()) { "Select at least one design to export." }
        val fileName = suggestedBatchFileName(designs.size, format)
        val outFile = File(exportCacheDir, fileName)
        FileOutputStream(outFile).use { stream ->
            writeBatchExport(stream, designs, format, resolutionPx, creatorName)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
        ExportedArtifact(
            file = outFile,
            contentUri = uri,
            mimeType = format.mimeType,
            fileName = fileName
        )
    }

    suspend fun exportBatchToUri(
        destinationUri: Uri,
        designs: List<Design>,
        format: BatchExportFormat,
        resolutionPx: Int = 1536,
        creatorName: String = "Artist"
    ): Boolean = withContext(Dispatchers.IO) {
        if (designs.isEmpty()) return@withContext false
        val stream = context.contentResolver.openOutputStream(destinationUri) ?: return@withContext false
        stream.use { out ->
            writeBatchExport(out, designs, format, resolutionPx, creatorName)
        }
        true
    }

    private fun writeBatchExport(
        out: OutputStream,
        designs: List<Design>,
        format: BatchExportFormat,
        resolutionPx: Int,
        creatorName: String
    ) {
        when (format) {
            BatchExportFormat.ZIP_ARCHIVE -> writeBatchZip(out, designs, resolutionPx, creatorName)
            BatchExportFormat.COMBINED_PDF -> writeBatchCombinedPdf(out, designs, creatorName)
        }
    }

    private fun writeBatchZip(
        out: OutputStream,
        designs: List<Design>,
        resolutionPx: Int,
        creatorName: String
    ) {
        val size = resolutionPx.coerceIn(512, 2048)
        val manifestItems = JSONArray()
        ZipOutputStream(BufferedOutputStream(out)).use { zos ->
            designs.forEachIndexed { index, entity ->
                val safeTitle = entity.title.lowercase()
                    .replace(Regex("[^a-z0-9]+"), "_")
                    .trim('_')
                    .ifEmpty { "design_${index + 1}" }
                val prefix = (index + 1).toString().padStart(2, '0')
                val entryName = "${prefix}_${safeTitle}_${entity.designCode.lowercase()}.png"

                val pngBytes = renderDesignPngBytes(entity, size)
                zos.putNextEntry(ZipEntry(entryName))
                zos.write(pngBytes)
                zos.closeEntry()

                manifestItems.put(
                    JSONObject().apply {
                        put("index", index + 1)
                        put("fileName", entryName)
                        put("title", entity.title)
                        put("designId", entity.designCode)
                        put("style", entity.styleName)
                        put("category", entity.categoryName)
                        put("isAiGenerated", entity.isAiGenerated)
                    }
                )
            }

            val manifestJson = JSONObject().apply {
                put("app", "Tricolour Art & Rangoli Studio")
                put("creator", creatorName.ifBlank { "Artist" })
                put("exportedAtMillis", System.currentTimeMillis())
                put("count", designs.size)
                put("designs", manifestItems)
            }.toString(2)

            zos.putNextEntry(ZipEntry("manifest.json"))
            zos.write(manifestJson.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
            zos.finish()
        }
    }

    private fun renderDesignPngBytes(entity: Design, resolutionPx: Int): ByteArray {
        val aiPath = entity.previewImagePath
        if (entity.isAiGenerated && !aiPath.isNullOrBlank()) {
            val file = File(aiPath)
            if (file.exists()) {
                return file.readBytes()
            }
        }
        val config = DesignConfigJson.decodeDesign(entity.designConfigJson)
            ?: ProceduralDesignGenerator.generateDesign(seed = entity.createdAt.takeIf { it > 0L } ?: 20260815L)
                .copy(title = entity.title, designId = entity.designCode)
        val studioState = DesignConfigJson.decodeStudioState(entity.studioStateJson)
        val bmp = DesignVectorRenderer.renderToBitmap(
            widthPx = resolutionPx,
            heightPx = resolutionPx,
            config = config,
            studioState = studioState,
            options = RenderOptions(forceWhiteBackground = false)
        )
        return ByteArrayOutputStream().use { baos ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, baos)
            bmp.recycle()
            baos.toByteArray()
        }
    }

    private fun writeBatchCombinedPdf(
        out: OutputStream,
        designs: List<Design>,
        creatorName: String
    ) {
        val nativeResult = runCatching {
            writeBatchCombinedPdfNative(out, designs, creatorName)
        }
        if (nativeResult.isFailure) {
            writeBatchCombinedPdfFallback(out, designs)
        }
    }

    private fun writeBatchCombinedPdfNative(
        out: OutputStream,
        designs: List<Design>,
        creatorName: String
    ) {
        val pageW = 595
        val pageH = 842
        val margin = 36f
        val pdf = PdfDocument()

        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#131B36")
            textSize = 18f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#544B41")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#000080")
            textSize = 10f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
            color = Color.parseColor("#DDD4C7")
        }

        try {
            designs.forEachIndexed { index, entity ->
                val page = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, index + 1).create())
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                // Tricolour top accent bar
                val segW = (pageW - margin * 2f) / 3f
                barPaint.color = Color.parseColor("#FF9933")
                canvas.drawRect(margin, 24f, margin + segW, 30f, barPaint)
                barPaint.color = Color.parseColor("#E5E0D8")
                canvas.drawRect(margin + segW, 24f, margin + segW * 2f, 30f, barPaint)
                barPaint.color = Color.parseColor("#138808")
                canvas.drawRect(margin + segW * 2f, 24f, margin + segW * 3f, 30f, barPaint)

                canvas.drawText(entity.title, margin, 56f, titlePaint)
                canvas.drawText(
                    "${entity.styleName}  •  ${entity.categoryName}  •  Creator: ${creatorName.ifBlank { "Artist" }}",
                    margin,
                    74f,
                    subtitlePaint
                )
                canvas.drawText(
                    "ID: ${entity.designCode}  |  Page ${index + 1} of ${designs.size}",
                    margin,
                    92f,
                    monoPaint
                )

                val artSize = 480f
                val artLeft = (pageW - artSize) / 2f
                val artTop = 122f
                canvas.drawRect(artLeft - 4f, artTop - 4f, artLeft + artSize + 4f, artTop + artSize + 4f, framePaint)

                val aiPath = entity.previewImagePath
                val aiBitmap = if (entity.isAiGenerated && !aiPath.isNullOrBlank() && File(aiPath).exists()) {
                    BitmapFactory.decodeFile(aiPath)
                } else {
                    null
                }

                if (aiBitmap != null) {
                    canvas.drawBitmap(aiBitmap, null, RectF(artLeft, artTop, artLeft + artSize, artTop + artSize), null)
                    aiBitmap.recycle()
                } else {
                    val config = DesignConfigJson.decodeDesign(entity.designConfigJson)
                        ?: ProceduralDesignGenerator.generateDesign(seed = entity.createdAt.takeIf { it > 0L } ?: 20260815L)
                            .copy(title = entity.title, designId = entity.designCode)
                    val studioState = DesignConfigJson.decodeStudioState(entity.studioStateJson)
                    canvas.save()
                    canvas.translate(artLeft, artTop)
                    DesignVectorRenderer.render(
                        canvas = canvas,
                        width = artSize,
                        height = artSize,
                        config = config,
                        studioState = studioState,
                        options = RenderOptions()
                    )
                    canvas.restore()
                }

                canvas.drawText(
                    "Tricolour Art & Rangoli Studio — Portfolio Batch Export",
                    margin,
                    pageH - 28f,
                    subtitlePaint
                )
                pdf.finishPage(page)
            }

            pdf.writeTo(out)
        } finally {
            runCatching { pdf.close() }
        }
    }

    /**
     * Standards-compliant pure-Kotlin multi-page PDF 1.4 writer embedding rendered JPEG pages
     * as a resilient fallback when Android native PdfDocument is unavailable (e.g., JVM tests).
     */
    private fun writeBatchCombinedPdfFallback(
        out: OutputStream,
        designs: List<Design>
    ) {
        val pageW = 595
        val pageH = 842
        val imgDim = 600
        val objects = mutableListOf<ByteArray>()
        val pageObjIds = mutableListOf<Int>()

        // Reserve object 1 (Catalog) and object 2 (Pages)
        objects.add(ByteArray(0))
        objects.add(ByteArray(0))

        designs.forEachIndexed { idx, entity ->
            val config = DesignConfigJson.decodeDesign(entity.designConfigJson)
                ?: ProceduralDesignGenerator.generateDesign(seed = entity.createdAt.takeIf { it > 0L } ?: 20260815L)
                    .copy(title = entity.title, designId = entity.designCode)
            val studioState = DesignConfigJson.decodeStudioState(entity.studioStateJson)
            val bmp = DesignVectorRenderer.renderToBitmap(imgDim, imgDim, config, studioState)
            val jpegBytes = ByteArrayOutputStream().use { baos ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 92, baos)
                bmp.recycle()
                baos.toByteArray()
            }

            val imgObjId = objects.size + 1
            val imgHeader = "<< /Type /XObject /Subtype /Image /Width $imgDim /Height $imgDim " +
                "/ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${jpegBytes.size} >>\nstream\n"
            val imgFooter = "\nendstream"
            objects.add(imgHeader.toByteArray(Charsets.US_ASCII) + jpegBytes + imgFooter.toByteArray(Charsets.US_ASCII))

            val contentStream = "q 480 0 0 480 57 180 cm /Im$idx Do Q\n"
            val contentObjId = objects.size + 1
            objects.add(
                "<< /Length ${contentStream.length} >>\nstream\n$contentStream\nendstream"
                    .toByteArray(Charsets.US_ASCII)
            )

            val pageObjId = objects.size + 1
            pageObjIds.add(pageObjId)
            objects.add(
                ("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $pageW $pageH] " +
                    "/Resources << /XObject << /Im$idx $imgObjId 0 R >> >> " +
                    "/Contents $contentObjId 0 R >>").toByteArray(Charsets.US_ASCII)
            )
        }

        objects[0] = "<< /Type /Catalog /Pages 2 0 R >>".toByteArray(Charsets.US_ASCII)
        val kids = pageObjIds.joinToString(" ") { "$it 0 R" }
        objects[1] = "<< /Type /Pages /Kids [$kids] /Count ${pageObjIds.size} >>".toByteArray(Charsets.US_ASCII)

        val buffer = ByteArrayOutputStream()
        buffer.write("%PDF-1.4\n".toByteArray(Charsets.US_ASCII))
        val offsets = mutableListOf(0)
        objects.forEachIndexed { idx, body ->
            offsets.add(buffer.size())
            buffer.write("${idx + 1} 0 obj\n".toByteArray(Charsets.US_ASCII))
            buffer.write(body)
            buffer.write("\nendobj\n".toByteArray(Charsets.US_ASCII))
        }
        val xrefPos = buffer.size()
        buffer.write("xref\n0 ${objects.size + 1}\n".toByteArray(Charsets.US_ASCII))
        buffer.write("0000000000 65535 f \n".toByteArray(Charsets.US_ASCII))
        for (i in 1..objects.size) {
            buffer.write(String.format("%010d 00000 n \n", offsets[i]).toByteArray(Charsets.US_ASCII))
        }
        buffer.write("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\nstartxref\n$xrefPos\n%%EOF\n".toByteArray(Charsets.US_ASCII))
        out.write(buffer.toByteArray())
    }
}
