package com.example.feature.designs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.data.Design
import com.example.core.engine.DesignConfigJson
import com.example.core.i18n.LocalStudioStrings
import com.example.ui.components.DesignTypeBadge
import com.example.ui.components.DesignVectorCanvas
import java.io.File

private enum class DesignsFilter(val label: String) {
    ALL("All"),
    FAVORITES("Favourites"),
    VECTOR("Editable Vector"),
    AI("AI Raster")
}

@Composable
fun MyDesignsScreen(
    designs: List<Design>,
    onOpenInGenerator: (Design) -> Unit,
    onOpenInStudio: (Design) -> Unit,
    onOpenGuide: (Design) -> Unit,
    onToggleFavorite: (Design) -> Unit,
    onRename: (Long, String) -> Unit,
    onDuplicate: (Design) -> Unit,
    onDelete: (Design) -> Unit,
    onExport: (Design) -> Unit,
    onBatchExport: (List<Design>) -> Unit,
    onCreateFirstDesign: () -> Unit
) {
    val strings = LocalStudioStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(DesignsFilter.ALL) }
    var isGridView by remember { mutableStateOf(true) }
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    var renameTarget by remember { mutableStateOf<Design?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<Design?>(null) }

    val filtered = remember(designs, searchQuery, filter) {
        designs.filter { d ->
            val matchesFilter = when (filter) {
                DesignsFilter.ALL -> true
                DesignsFilter.FAVORITES -> d.isFavorite
                DesignsFilter.VECTOR -> !d.isAiGenerated
                DesignsFilter.AI -> d.isAiGenerated
            }
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                d.title.lowercase().contains(q) ||
                d.designCode.lowercase().contains(q) ||
                d.styleName.lowercase().contains(q) ||
                d.categoryName.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("my_designs_screen")
    ) {
        // Header + View Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(strings.navMyDesigns, style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "${designs.size} offline project(s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = isSelectionMode,
                    onClick = {
                        isSelectionMode = !isSelectionMode
                        if (!isSelectionMode) selectedIds = emptySet()
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (isSelectionMode) Icons.Default.Close else Icons.Default.Checklist,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(if (isSelectionMode) "Done" else "Batch") },
                    modifier = Modifier.testTag("designs_batch_select_toggle")
                )
                IconButton(
                    onClick = { isGridView = !isGridView },
                    modifier = Modifier.testTag("designs_view_toggle")
                ) {
                    Icon(
                        imageVector = if (isGridView) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
                        contentDescription = if (isGridView) "Switch to List View" else "Switch to Grid View"
                    )
                }
            }
        }

        // Batch Selection & Export Action Bar
        if (isSelectionMode) {
            val selectedDesigns = remember(designs, selectedIds) {
                designs.filter { it.id in selectedIds }
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("designs_batch_action_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "${selectedDesigns.size} selected",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                onClick = { selectedIds = filtered.map { it.id }.toSet() },
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                            ) {
                                Text("Select All (${filtered.size})")
                            }
                            if (selectedIds.isNotEmpty()) {
                                TextButton(
                                    onClick = { selectedIds = emptySet() },
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                                ) {
                                    Text("Clear")
                                }
                            }
                        }
                    }
                    Button(
                        onClick = {
                            if (selectedDesigns.isNotEmpty()) {
                                onBatchExport(selectedDesigns)
                            }
                        },
                        enabled = selectedDesigns.isNotEmpty(),
                        modifier = Modifier.testTag("designs_batch_export_button")
                    ) {
                        Icon(Icons.Default.FolderZip, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Batch Export")
                    }
                }
            }
        }

        // Search Box
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(strings.searchDesignsHint) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("designs_search_input")
        )

        // Category Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(DesignsFilter.entries) { f ->
                FilterChip(
                    selected = filter == f,
                    onClick = { filter = f },
                    label = { Text(f.label) }
                )
            }
        }

        if (filtered.isEmpty()) {
            // Editorial Empty State
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_empty_gallery_1796740950024),
                    contentDescription = "Empty gallery illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(22.dp))
                )
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = strings.emptyGalleryTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = strings.emptyGallerySubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onCreateFirstDesign) {
                    Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.quickGenerate)
                }
            }
        } else if (isGridView) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 164.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.id }) { entity ->
                    val isSelected = entity.id in selectedIds
                    DesignGalleryCard(
                        entity = entity,
                        selectionMode = isSelectionMode,
                        selected = isSelected,
                        onOpen = {
                            if (isSelectionMode) {
                                selectedIds = if (isSelected) selectedIds - entity.id else selectedIds + entity.id
                            } else {
                                onOpenInGenerator(entity)
                            }
                        },
                        onOpenStudio = { onOpenInStudio(entity) },
                        onOpenGuide = { onOpenGuide(entity) },
                        onToggleFavorite = { onToggleFavorite(entity) },
                        onRequestRename = { renameTarget = entity; renameText = entity.title },
                        onDuplicate = { onDuplicate(entity) },
                        onExport = { onExport(entity) },
                        onRequestDelete = { deleteTarget = entity }
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.id }) { entity ->
                    val isSelected = entity.id in selectedIds
                    DesignGalleryListRow(
                        entity = entity,
                        selectionMode = isSelectionMode,
                        selected = isSelected,
                        onOpen = {
                            if (isSelectionMode) {
                                selectedIds = if (isSelected) selectedIds - entity.id else selectedIds + entity.id
                            } else {
                                onOpenInGenerator(entity)
                            }
                        },
                        onOpenStudio = { onOpenInStudio(entity) },
                        onOpenGuide = { onOpenGuide(entity) },
                        onToggleFavorite = { onToggleFavorite(entity) },
                        onRequestRename = { renameTarget = entity; renameText = entity.title },
                        onDuplicate = { onDuplicate(entity) },
                        onExport = { onExport(entity) },
                        onRequestDelete = { deleteTarget = entity }
                    )
                }
            }
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Design") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it.take(48) },
                    label = { Text("Design Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onRename(target.id, renameText)
                    renameTarget = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete Design?") },
            text = { Text("Permanently remove \"${target.title}\" (${target.designCode}) from offline storage?") },
            confirmButton = {
                Button(onClick = {
                    onDelete(target)
                    deleteTarget = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun DesignGalleryCard(
    entity: Design,
    selectionMode: Boolean,
    selected: Boolean,
    onOpen: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenGuide: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRequestRename: () -> Unit,
    onDuplicate: () -> Unit,
    onExport: () -> Unit,
    onRequestDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val decoded = remember(entity.designConfigJson) { DesignConfigJson.decodeDesign(entity.designConfigJson) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("design_card_${entity.id}")
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(13.dp))
            ) {
                if (!entity.previewImagePath.isNullOrBlank() && File(entity.previewImagePath).exists()) {
                    AsyncImage(
                        model = File(entity.previewImagePath),
                        contentDescription = entity.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (decoded != null) {
                    DesignVectorCanvas(
                        config = decoded,
                        enableGestures = false,
                        aspectRatioValue = 1f,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (selectionMode) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    ) {
                        Icon(
                            imageVector = if (selected) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                            contentDescription = if (selected) "Selected" else "Not selected",
                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(4.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Icon(
                        imageVector = if (entity.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Toggle Favourite",
                        tint = if (entity.isFavorite) Color(0xFFE53935) else Color.White
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entity.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = entity.designCode,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More actions")
                    }
                    DesignActionsDropdown(
                        expanded = menuExpanded,
                        isAi = entity.isAiGenerated,
                        onDismiss = { menuExpanded = false },
                        onOpenStudio = onOpenStudio,
                        onOpenGuide = onOpenGuide,
                        onRename = onRequestRename,
                        onDuplicate = onDuplicate,
                        onExport = onExport,
                        onDelete = onRequestDelete
                    )
                }
            }

            DesignTypeBadge(isAiRaster = entity.isAiGenerated)
        }
    }
}

@Composable
private fun DesignGalleryListRow(
    entity: Design,
    selectionMode: Boolean,
    selected: Boolean,
    onOpen: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenGuide: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRequestRename: () -> Unit,
    onDuplicate: () -> Unit,
    onExport: () -> Unit,
    onRequestDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val decoded = remember(entity.designConfigJson) { DesignConfigJson.decodeDesign(entity.designConfigJson) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (selectionMode) {
                Icon(
                    imageVector = if (selected) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                    contentDescription = if (selected) "Selected" else "Not selected",
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                if (!entity.previewImagePath.isNullOrBlank() && File(entity.previewImagePath).exists()) {
                    AsyncImage(
                        model = File(entity.previewImagePath),
                        contentDescription = entity.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (decoded != null) {
                    DesignVectorCanvas(
                        config = decoded,
                        enableGestures = false,
                        aspectRatioValue = 1f,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(entity.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${entity.styleName} • ${entity.designCode}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                DesignTypeBadge(isAiRaster = entity.isAiGenerated)
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (entity.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Toggle Favourite",
                    tint = if (entity.isFavorite) Color(0xFFE53935) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "More actions")
                }
                DesignActionsDropdown(
                    expanded = menuExpanded,
                    isAi = entity.isAiGenerated,
                    onDismiss = { menuExpanded = false },
                    onOpenStudio = onOpenStudio,
                    onOpenGuide = onOpenGuide,
                    onRename = onRequestRename,
                    onDuplicate = onDuplicate,
                    onExport = onExport,
                    onDelete = onRequestDelete
                )
            }
        }
    }
}

@Composable
private fun DesignActionsDropdown(
    expanded: Boolean,
    isAi: Boolean,
    onDismiss: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenGuide: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        if (!isAi) {
            DropdownMenuItem(
                text = { Text("Edit in Studio") },
                leadingIcon = { Icon(Icons.Default.Brush, contentDescription = null) },
                onClick = { onDismiss(); onOpenStudio() }
            )
            DropdownMenuItem(
                text = { Text("Step-by-Step Guide") },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null) },
                onClick = { onDismiss(); onOpenGuide() }
            )
        }
        DropdownMenuItem(
            text = { Text("Rename") },
            leadingIcon = { Icon(Icons.Default.DriveFileRenameOutline, contentDescription = null) },
            onClick = { onDismiss(); onRename() }
        )
        DropdownMenuItem(
            text = { Text("Duplicate") },
            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
            onClick = { onDismiss(); onDuplicate() }
        )
        DropdownMenuItem(
            text = { Text("Export / Share") },
            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
            onClick = { onDismiss(); onExport() }
        )
        DropdownMenuItem(
            text = { Text("Delete") },
            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
            onClick = { onDismiss(); onDelete() }
        )
    }
}
