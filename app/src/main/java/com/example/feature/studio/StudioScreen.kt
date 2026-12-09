package com.example.feature.studio

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.BorderOuter
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.core.engine.AshokaChakraConfig
import com.example.core.engine.BorderStyle
import com.example.core.engine.ChakraFrameStyle
import com.example.core.engine.DesignConfig
import com.example.core.engine.DesignVectorRenderer
import com.example.core.engine.FlagCompositionTemplate
import com.example.core.engine.LayerSettings
import com.example.core.engine.NormalizedPoint
import com.example.core.engine.OfficialFlagColors
import com.example.core.engine.PatrioticStickerKind
import com.example.core.engine.PatrioticStickerRenderer
import com.example.core.engine.RenderOptions
import com.example.core.engine.StickerCategory
import com.example.core.engine.StudioDrawingState
import com.example.core.engine.StudioShapeItem
import com.example.core.engine.StudioShapeKind
import com.example.core.engine.StudioStickerItem
import com.example.core.engine.StudioStroke
import com.example.core.engine.StudioTextItem
import com.example.core.engine.StudioTool
import com.example.feature.generator.LayerControlRow
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min
import kotlin.math.roundToInt

private val studioInkColors = listOf(
    OfficialFlagColors.SAFFRON,
    OfficialFlagColors.WHITE,
    OfficialFlagColors.INDIA_GREEN,
    OfficialFlagColors.ASHOKA_NAVY,
    0xFFD4AF37.toInt(),
    0xFFC85A0A.toInt(),
    0xFF1D1A16.toInt(),
    0xFFFFFBF4.toInt()
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StudioScreen(
    config: DesignConfig,
    studioState: StudioDrawingState,
    canUndo: Boolean,
    canRedo: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onAddStroke: (StudioStroke) -> Unit,
    onAddShape: (StudioShapeItem) -> Unit,
    onAddText: (StudioTextItem) -> Unit,
    onAddSticker: (StudioStickerItem) -> Unit,
    onRemoveLastSticker: () -> Unit,
    onClearAnnotations: () -> Unit,
    onStartBlankCanvas: (FlagCompositionTemplate) -> Unit,
    onSetFlagTemplate: (FlagCompositionTemplate) -> Unit,
    onSetBackgroundColor: (Int) -> Unit,
    onSetImportedImage: (String?, Float) -> Unit,
    onSetCanvasSize: (Int, Int) -> Unit,
    onUpdateDesign: ((DesignConfig) -> DesignConfig) -> Unit,
    onUpdateChakra: ((AshokaChakraConfig) -> AshokaChakraConfig) -> Unit,
    onUpdateLayers: ((LayerSettings) -> LayerSettings) -> Unit,
    onSave: () -> Unit,
    onExport: () -> Unit
) {
    val context = LocalContext.current
    var activeTool by remember { mutableStateOf(StudioTool.BRUSH) }
    var activeColor by remember { mutableIntStateOf(OfficialFlagColors.SAFFRON) }
    var brushWidthFraction by remember { mutableFloatStateOf(0.012f) }
    var symmetryMirror by remember { mutableIntStateOf(8) }
    var activeShapeKind by remember { mutableStateOf(StudioShapeKind.LOTUS_PETAL) }
    var shapeFilled by remember { mutableStateOf(true) }

    var showLayersSheet by remember { mutableStateOf(false) }
    var showTemplatesSheet by remember { mutableStateOf(false) }
    var showStickerLibrarySheet by remember { mutableStateOf(false) }
    var selectedStickerCategory by remember { mutableStateOf<StickerCategory?>(null) }
    var selectedStickerKind by remember { mutableStateOf(PatrioticStickerKind.INDIA_GATE) }
    var stickerScaleFraction by remember { mutableFloatStateOf(0.22f) }
    var stickerRotationDeg by remember { mutableFloatStateOf(0f) }

    var showTextDialog by remember { mutableStateOf(false) }
    var textInput by remember { mutableStateOf("Vande Mataram") }
    var textYPos by remember { mutableFloatStateOf(0.88f) }

    var canvasZoom by remember { mutableFloatStateOf(1f) }
    var canvasPan by remember { mutableStateOf(Offset.Zero) }
    var canvasSizePx by remember { mutableStateOf(IntSize(1, 1)) }

    // Live in-progress stroke / shape preview
    val draftPoints = remember { mutableStateListOf<NormalizedPoint>() }
    var draftShape by remember { mutableStateOf<StudioShapeItem?>(null) }

    val importedBitmap: Bitmap? = remember(studioState.importedImagePath) {
        studioState.importedImagePath?.let { path ->
            if (File(path).exists()) BitmapFactory.decodeFile(path) else null
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val src = ImageDecoder.createSource(context.contentResolver, uri)
                val bmp = ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                    val maxDim = 1080
                    if (info.size.width > maxDim || info.size.height > maxDim) {
                        val s = maxDim.toFloat() / maxOf(info.size.width, info.size.height)
                        decoder.setTargetSize((info.size.width * s).toInt(), (info.size.height * s).toInt())
                    }
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
                val dir = File(context.filesDir, "artworks").apply { if (!exists()) mkdirs() }
                val outFile = File(dir, "import_${System.currentTimeMillis()}.png")
                FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 92, it) }
                onSetImportedImage(outFile.absolutePath, 0.38f)
            }
        }
    }

    val aspect = (config.canvasWidthPx.toFloat() / config.canvasHeightPx.toFloat().coerceAtLeast(1f))
        .coerceIn(0.68f, 1.55f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("studio_screen")
    ) {
        // Top Studio Action Toolbar
        Surface(
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.testTag("studio_undo_button")) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo")
                    }
                    IconButton(onClick = onRedo, enabled = canRedo, modifier = Modifier.testTag("studio_redo_button")) {
                        Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo")
                    }
                    IconButton(onClick = { showLayersSheet = true }, modifier = Modifier.testTag("studio_layers_button")) {
                        Icon(Icons.Default.Layers, contentDescription = "Layers")
                    }
                    IconButton(onClick = { showTemplatesSheet = true }, modifier = Modifier.testTag("studio_templates_button")) {
                        Icon(Icons.Default.AspectRatio, contentDescription = "Templates & Canvas Size")
                    }
                    IconButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Import Reference Image")
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClearAnnotations) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Clear Freehand Strokes")
                    }
                    IconButton(onClick = onSave, modifier = Modifier.testTag("studio_save_button")) {
                        Icon(Icons.Default.Save, contentDescription = "Save Offline")
                    }
                    IconButton(onClick = onExport, modifier = Modifier.testTag("studio_export_button")) {
                        Icon(Icons.Default.Share, contentDescription = "Export Artwork")
                    }
                }
            }
        }

        // Interactive Drawing Canvas Area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            val previewState = remember(studioState, draftPoints.toList(), draftShape, activeColor, brushWidthFraction, symmetryMirror, activeTool) {
                val extraStrokes = if (draftPoints.isNotEmpty()) {
                    listOf(
                        StudioStroke(
                            points = draftPoints.toList(),
                            colorArgb = if (activeTool == StudioTool.ERASER) {
                                studioState.backgroundOverrideArgb ?: config.palette.background
                            } else activeColor,
                            strokeWidthFraction = if (activeTool == StudioTool.PENCIL) brushWidthFraction * 0.55f else brushWidthFraction,
                            isPencil = activeTool == StudioTool.PENCIL,
                            isEraser = activeTool == StudioTool.ERASER,
                            mirrorSymmetryFold = symmetryMirror
                        )
                    )
                } else emptyList()
                val extraShapes = listOfNotNull(draftShape)
                studioState.copy(
                    strokes = studioState.strokes + extraStrokes,
                    shapes = studioState.shapes + extraShapes
                )
            }

            val inputModifier = when (activeTool) {
                StudioTool.PAN_ZOOM -> Modifier.pointerInput(activeTool) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        canvasZoom = (canvasZoom * zoom).coerceIn(0.8f, 4.5f)
                        canvasPan = if (canvasZoom > 1.02f) canvasPan + pan else Offset.Zero
                    }
                }
                StudioTool.STICKER -> Modifier.pointerInput(activeTool, selectedStickerKind, stickerScaleFraction, stickerRotationDeg) {
                    detectTapGestures { offset ->
                        val w = canvasSizePx.width.coerceAtLeast(1).toFloat()
                        val h = canvasSizePx.height.coerceAtLeast(1).toFloat()
                        val nx = (offset.x / w).coerceIn(0.08f, 0.92f)
                        val ny = (offset.y / h).coerceIn(0.08f, 0.92f)
                        onAddSticker(
                            StudioStickerItem(
                                kind = selectedStickerKind,
                                x = nx,
                                y = ny,
                                scale = stickerScaleFraction,
                                rotationDeg = stickerRotationDeg
                            )
                        )
                    }
                }
                StudioTool.FILL -> Modifier.pointerInput(activeTool, activeColor) {
                    detectTapGestures {
                        onSetBackgroundColor(activeColor)
                    }
                }
                else -> Modifier.pointerInput(activeTool, activeColor, brushWidthFraction, symmetryMirror, activeShapeKind, shapeFilled) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            val w = canvasSizePx.width.coerceAtLeast(1).toFloat()
                            val h = canvasSizePx.height.coerceAtLeast(1).toFloat()
                            val nx = (offset.x / w).coerceIn(0f, 1f)
                            val ny = (offset.y / h).coerceIn(0f, 1f)
                            when (activeTool) {
                                StudioTool.BRUSH, StudioTool.PENCIL, StudioTool.ERASER -> {
                                    draftPoints.clear()
                                    draftPoints.add(NormalizedPoint(nx, ny))
                                }
                                StudioTool.SHAPE -> {
                                    draftShape = StudioShapeItem(
                                        kind = activeShapeKind,
                                        startX = nx,
                                        startY = ny,
                                        endX = nx,
                                        endY = ny,
                                        colorArgb = activeColor,
                                        filled = shapeFilled,
                                        strokeWidthFraction = brushWidthFraction
                                    )
                                }
                                StudioTool.FILL -> onSetBackgroundColor(activeColor)
                                else -> Unit
                            }
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val w = canvasSizePx.width.coerceAtLeast(1).toFloat()
                            val h = canvasSizePx.height.coerceAtLeast(1).toFloat()
                            val nx = (change.position.x / w).coerceIn(0f, 1f)
                            val ny = (change.position.y / h).coerceIn(0f, 1f)
                            when (activeTool) {
                                StudioTool.BRUSH, StudioTool.PENCIL, StudioTool.ERASER -> {
                                    draftPoints.add(NormalizedPoint(nx, ny))
                                }
                                StudioTool.SHAPE -> {
                                    draftShape = draftShape?.copy(endX = nx, endY = ny)
                                }
                                else -> Unit
                            }
                        },
                        onDragEnd = {
                            when (activeTool) {
                                StudioTool.BRUSH, StudioTool.PENCIL, StudioTool.ERASER -> {
                                    if (draftPoints.isNotEmpty()) {
                                        onAddStroke(
                                            StudioStroke(
                                                points = draftPoints.toList(),
                                                colorArgb = if (activeTool == StudioTool.ERASER) {
                                                    studioState.backgroundOverrideArgb ?: config.palette.background
                                                } else activeColor,
                                                strokeWidthFraction = if (activeTool == StudioTool.PENCIL) brushWidthFraction * 0.55f else brushWidthFraction,
                                                isPencil = activeTool == StudioTool.PENCIL,
                                                isEraser = activeTool == StudioTool.ERASER,
                                                mirrorSymmetryFold = symmetryMirror
                                            )
                                        )
                                        draftPoints.clear()
                                    }
                                }
                                StudioTool.SHAPE -> {
                                    draftShape?.let { onAddShape(it) }
                                    draftShape = null
                                }
                                else -> Unit
                            }
                        },
                        onDragCancel = {
                            draftPoints.clear()
                            draftShape = null
                        }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .aspectRatio(aspect)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                    .onSizeChanged { canvasSizePx = it }
                    .then(inputModifier)
                    .testTag("studio_drawing_canvas")
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = canvasZoom,
                            scaleY = canvasZoom,
                            translationX = canvasPan.x,
                            translationY = canvasPan.y
                        )
                ) {
                    drawIntoCanvas { c ->
                        DesignVectorRenderer.render(
                            canvas = c.nativeCanvas,
                            width = size.width,
                            height = size.height,
                            config = config,
                            studioState = previewState,
                            options = RenderOptions(importedBitmap = importedBitmap)
                        )
                    }
                }
            }
        }

        // Bottom Studio Controls Deck
        Surface(
            tonalElevation = 4.dp,
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Tool Selector Bar
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.testTag("studio_tool_bar")
                ) {
                    items(StudioTool.entries) { tool ->
                        val selected = activeTool == tool
                        FilterChip(
                            selected = selected,
                            onClick = {
                                activeTool = tool
                                if (tool == StudioTool.TEXT) showTextDialog = true
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = toolIcon(tool),
                                    contentDescription = tool.displayName,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(tool.displayName) },
                            modifier = Modifier.testTag("studio_tool_${tool.name.lowercase()}")
                        )
                    }
                }

                // Contextual Tool Options
                when (activeTool) {
                    StudioTool.BRUSH, StudioTool.PENCIL, StudioTool.ERASER -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Size", style = MaterialTheme.typography.labelMedium)
                            Slider(
                                value = brushWidthFraction,
                                onValueChange = { brushWidthFraction = it },
                                valueRange = 0.004f..0.035f,
                                modifier = Modifier.weight(1f)
                            )
                            Text("Symmetry:", style = MaterialTheme.typography.labelMedium)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                items(listOf(1, 4, 8, 12, 16)) { fold ->
                                    FilterChip(
                                        selected = symmetryMirror == fold,
                                        onClick = { symmetryMirror = fold },
                                        label = { Text(if (fold == 1) "Off" else "${fold}×") }
                                    )
                                }
                            }
                        }
                    }
                    StudioTool.SHAPE -> {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            items(StudioShapeKind.entries) { kind ->
                                FilterChip(
                                    selected = activeShapeKind == kind,
                                    onClick = { activeShapeKind = kind },
                                    label = { Text(kind.displayName) }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = shapeFilled,
                                    onClick = { shapeFilled = !shapeFilled },
                                    label = { Text(if (shapeFilled) "Filled" else "Outline") }
                                )
                            }
                        }
                    }
                    StudioTool.FILL -> {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Tap a swatch below or tap canvas to fill background.", style = MaterialTheme.typography.bodySmall)
                            OutlinedButton(onClick = { onSetBackgroundColor(activeColor) }) {
                                Text("Fill Now")
                            }
                        }
                    }
                    StudioTool.CHAKRA -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = config.chakraConfig.enabled,
                                onClick = { onUpdateChakra { it.copy(enabled = !it.enabled) } },
                                label = { Text(if (config.chakraConfig.enabled) "Chakra On" else "Chakra Off") }
                            )
                            Slider(
                                value = config.chakraConfig.scale,
                                onValueChange = { s -> onUpdateChakra { it.copy(scale = s, enabled = true) } },
                                valueRange = 0.12f..0.55f,
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = config.chakraConfig.decorativeFrame != ChakraFrameStyle.NONE,
                                onClick = {
                                    val frames = ChakraFrameStyle.entries
                                    val next = frames[(frames.indexOf(config.chakraConfig.decorativeFrame) + 1) % frames.size]
                                    onUpdateChakra { it.copy(decorativeFrame = next) }
                                },
                                label = { Text(config.chakraConfig.decorativeFrame.displayName) }
                            )
                        }
                    }
                    StudioTool.BORDER -> {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(BorderStyle.entries) { b ->
                                FilterChip(
                                    selected = config.borderStyle == b,
                                    onClick = { onUpdateDesign { it.copy(borderStyle = b) } },
                                    label = { Text(b.displayName) }
                                )
                            }
                        }
                    }
                    StudioTool.TEXT -> {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(onClick = { showTextDialog = true }) {
                                Text("Add Typography Label")
                            }
                            Text("${studioState.texts.size} text layer(s)", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    StudioTool.STICKER -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { showStickerLibrarySheet = true },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("studio_open_sticker_library_button")
                                ) {
                                    Icon(Icons.Default.Stars, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Sticker Library")
                                }
                                FilledTonalButton(
                                    onClick = {
                                        onAddSticker(
                                            StudioStickerItem(
                                                kind = selectedStickerKind,
                                                x = 0.5f,
                                                y = 0.5f,
                                                scale = stickerScaleFraction,
                                                rotationDeg = stickerRotationDeg
                                            )
                                        )
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("studio_place_center_sticker_button")
                                ) {
                                    Text("Place ${selectedStickerKind.displayName}", maxLines = 1)
                                }
                                if (studioState.stickers.isNotEmpty()) {
                                    TextButton(onClick = onRemoveLastSticker) {
                                        Text("Pop")
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Size ${(stickerScaleFraction * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall)
                                Slider(
                                    value = stickerScaleFraction,
                                    onValueChange = { stickerScaleFraction = it },
                                    valueRange = 0.10f..0.46f,
                                    modifier = Modifier.weight(1f)
                                )
                                Text("${stickerRotationDeg.roundToInt()}°", style = MaterialTheme.typography.labelSmall)
                                Slider(
                                    value = stickerRotationDeg,
                                    onValueChange = { stickerRotationDeg = it },
                                    valueRange = -180f..180f,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    StudioTool.PAN_ZOOM -> {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Pinch to zoom & drag to pan canvas.", style = MaterialTheme.typography.bodySmall)
                            OutlinedButton(onClick = { canvasZoom = 1f; canvasPan = Offset.Zero }) {
                                Text("Reset View")
                            }
                        }
                    }
                }

                // Colour Swatches Strip
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(studioInkColors) { argb ->
                        val isSelected = activeColor == argb
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                )
                                .clickable { activeColor = argb }
                        )
                    }
                }
            }
        }
    }

    // Layer Manager Sheet with Blend Modes & Opacity
    if (showLayersSheet) {
        ModalBottomSheet(
            onDismissRequest = { showLayersSheet = false },
            modifier = Modifier.testTag("studio_layers_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Studio Layer Stack", style = MaterialTheme.typography.headlineSmall)
                    TextButton(
                        onClick = { showLayersSheet = false },
                        modifier = Modifier.testTag("studio_layers_done_button")
                    ) {
                        Text("Done")
                    }
                }
                Text(
                    text = "Configure visibility, opacity, and blend modes for poster-grade Tricolour compositions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider()
                LayerControlRow(
                    name = "Background & Flag Template",
                    visible = config.layers.backgroundVisible,
                    opacity = config.layers.backgroundOpacity,
                    onVisibleChange = { v -> onUpdateLayers { it.copy(backgroundVisible = v) } },
                    onOpacityChange = { o -> onUpdateLayers { it.copy(backgroundOpacity = o) } }
                )
                LayerControlRow(
                    name = "Procedural Rangoli Pattern",
                    visible = config.layers.mainPatternVisible,
                    opacity = config.layers.mainPatternOpacity,
                    blendMode = config.layers.mainPatternBlend,
                    testTagPrefix = "layer_main",
                    onVisibleChange = { v -> onUpdateLayers { it.copy(mainPatternVisible = v) } },
                    onOpacityChange = { o -> onUpdateLayers { it.copy(mainPatternOpacity = o) } },
                    onBlendModeChange = { b -> onUpdateLayers { it.copy(mainPatternBlend = b) } }
                )
                LayerControlRow(
                    name = "Ashoka Chakra",
                    visible = config.layers.chakraVisible,
                    opacity = config.layers.chakraOpacity,
                    blendMode = config.layers.chakraBlend,
                    testTagPrefix = "layer_chakra",
                    onVisibleChange = { v -> onUpdateLayers { it.copy(chakraVisible = v) } },
                    onOpacityChange = { o -> onUpdateLayers { it.copy(chakraOpacity = o) } },
                    onBlendModeChange = { b -> onUpdateLayers { it.copy(chakraBlend = b) } }
                )
                LayerControlRow(
                    name = "Decorative Borders",
                    visible = config.layers.bordersVisible,
                    opacity = config.layers.bordersOpacity,
                    blendMode = config.layers.bordersBlend,
                    testTagPrefix = "layer_borders",
                    onVisibleChange = { v -> onUpdateLayers { it.copy(bordersVisible = v) } },
                    onOpacityChange = { o -> onUpdateLayers { it.copy(bordersOpacity = o) } },
                    onBlendModeChange = { b -> onUpdateLayers { it.copy(bordersBlend = b) } }
                )
                LayerControlRow(
                    name = "Patriotic Stickers (${studioState.stickers.size})",
                    visible = config.layers.stickersVisible,
                    opacity = config.layers.stickersOpacity,
                    blendMode = config.layers.stickersBlend,
                    testTagPrefix = "layer_stickers",
                    onVisibleChange = { v -> onUpdateLayers { it.copy(stickersVisible = v) } },
                    onOpacityChange = { o -> onUpdateLayers { it.copy(stickersOpacity = o) } },
                    onBlendModeChange = { b -> onUpdateLayers { it.copy(stickersBlend = b) } }
                )
                LayerControlRow(
                    name = "Freehand Strokes & Shapes",
                    visible = config.layers.freehandVisible,
                    opacity = config.layers.freehandOpacity,
                    blendMode = config.layers.freehandBlend,
                    testTagPrefix = "layer_freehand",
                    onVisibleChange = { v -> onUpdateLayers { it.copy(freehandVisible = v) } },
                    onOpacityChange = { o -> onUpdateLayers { it.copy(freehandOpacity = o) } },
                    onBlendModeChange = { b -> onUpdateLayers { it.copy(freehandBlend = b) } }
                )
                LayerControlRow(
                    name = "Text & Typography",
                    visible = config.layers.textVisible,
                    opacity = config.layers.textOpacity,
                    blendMode = config.layers.textBlend,
                    testTagPrefix = "layer_text",
                    onVisibleChange = { v -> onUpdateLayers { it.copy(textVisible = v) } },
                    onOpacityChange = { o -> onUpdateLayers { it.copy(textOpacity = o) } },
                    onBlendModeChange = { b -> onUpdateLayers { it.copy(textBlend = b) } }
                )
                if (studioState.importedImagePath != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Imported Reference Photo", style = MaterialTheme.typography.titleSmall)
                        TextButton(onClick = { onSetImportedImage(null, 0.35f) }) { Text("Remove") }
                    }
                    Slider(
                        value = studioState.importedImageAlpha,
                        onValueChange = { a -> onSetImportedImage(studioState.importedImagePath, a) },
                        valueRange = 0.08f..1f
                    )
                }
            }
        }
    }

    // Patriotic Vector Sticker Library Sheet
    if (showStickerLibrarySheet) {
        ModalBottomSheet(
            onDismissRequest = { showStickerLibrarySheet = false },
            modifier = Modifier.testTag("studio_sticker_library_sheet")
        ) {
            val filteredStickers = remember(selectedStickerCategory) {
                if (selectedStickerCategory == null) {
                    PatrioticStickerKind.entries
                } else {
                    PatrioticStickerKind.entries.filter { it.category == selectedStickerCategory }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Patriotic Vector Sticker Library", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "Select a vector monument, flag, or badge to stamp onto your poster canvas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedStickerCategory == null,
                            onClick = { selectedStickerCategory = null },
                            label = { Text("All (${PatrioticStickerKind.entries.size})") }
                        )
                    }
                    items(StickerCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedStickerCategory == cat,
                            onClick = { selectedStickerCategory = cat },
                            label = { Text(cat.displayName) },
                            modifier = Modifier.testTag("sticker_cat_${cat.name.lowercase()}")
                        )
                    }
                }

                // 2-column sticker grid
                filteredStickers.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { kind ->
                            val isSelected = selectedStickerKind == kind
                            Surface(
                                onClick = {
                                    selectedStickerKind = kind
                                    onAddSticker(
                                        StudioStickerItem(
                                            kind = kind,
                                            x = 0.5f,
                                            y = 0.5f,
                                            scale = stickerScaleFraction,
                                            rotationDeg = stickerRotationDeg
                                        )
                                    )
                                    showStickerLibrarySheet = false
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sticker_item_${kind.name.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Canvas(
                                        modifier = Modifier.size(72.dp)
                                    ) {
                                        drawIntoCanvas { c ->
                                            c.nativeCanvas.save()
                                            c.nativeCanvas.translate(size.width / 2f, size.height / 2f)
                                            PatrioticStickerRenderer.drawStickerCentered(
                                                canvas = c.nativeCanvas,
                                                kind = kind,
                                                size = min(size.width, size.height) * 0.88f,
                                                palette = config.palette
                                            )
                                            c.nativeCanvas.restore()
                                        }
                                    }
                                    Text(
                                        text = kind.displayName,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = kind.category.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    // Templates & Canvas Resizing Sheet
    if (showTemplatesSheet) {
        ModalBottomSheet(onDismissRequest = { showTemplatesSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Canvas Size & Flag Templates", style = MaterialTheme.typography.headlineSmall)

                Text("Canvas Aspect & Resolution", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        Triple("Square 1:1", 2048, 2048),
                        Triple("Poster 4:5", 1638, 2048),
                        Triple("Banner 16:9", 2048, 1152),
                        Triple("A4 Portrait", 1754, 2480)
                    ).forEach { (label, w, h) ->
                        FilterChip(
                            selected = config.canvasWidthPx == w && config.canvasHeightPx == h,
                            onClick = { onSetCanvasSize(w, h) },
                            label = { Text(label) }
                        )
                    }
                }

                Text("Flag-Inspired Composition Templates", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FlagCompositionTemplate.entries.forEach { tpl ->
                        FilterChip(
                            selected = studioState.flagTemplate == tpl,
                            onClick = { onSetFlagTemplate(tpl) },
                            label = { Text(tpl.displayName) }
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        onStartBlankCanvas(studioState.flagTemplate)
                        showTemplatesSheet = false
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Filled.NoteAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Start Fresh Blank Studio Artwork")
                }
            }
        }
    }

    // Add Text Overlay Dialog
    if (showTextDialog) {
        AlertDialog(
            onDismissRequest = { showTextDialog = false },
            title = { Text("Add Typography Layer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = textInput,
                        onValueChange = { textInput = it.take(42) },
                        label = { Text("Festival / Poster Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Vertical Position", style = MaterialTheme.typography.labelMedium)
                    Slider(value = textYPos, onValueChange = { textYPos = it }, valueRange = 0.12f..0.94f)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (textInput.isNotBlank()) {
                        onAddText(
                            StudioTextItem(
                                text = textInput.trim(),
                                x = 0.5f,
                                y = textYPos,
                                colorArgb = activeColor
                            )
                        )
                    }
                    showTextDialog = false
                }) {
                    Text("Place Text")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTextDialog = false }) { Text("Cancel") }
            }
        )
    }
}

private fun toolIcon(tool: StudioTool): ImageVector = when (tool) {
    StudioTool.BRUSH -> Icons.Default.Brush
    StudioTool.PENCIL -> Icons.Default.Edit
    StudioTool.ERASER -> Icons.Default.CleaningServices
    StudioTool.SHAPE -> Icons.Default.Category
    StudioTool.FILL -> Icons.Default.FormatColorFill
    StudioTool.CHAKRA -> Icons.Default.RadioButtonChecked
    StudioTool.STICKER -> Icons.Default.Stars
    StudioTool.TEXT -> Icons.Default.TextFields
    StudioTool.BORDER -> Icons.Default.BorderOuter
    StudioTool.PAN_ZOOM -> Icons.Default.OpenWith
}
