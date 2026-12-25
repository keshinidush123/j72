package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.TextSnippet
import androidx.compose.material.icons.rounded.ViewDay
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ToolType
import com.example.ui.theme.AccentBlue
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.AccentPink
import com.example.ui.theme.AccentPurple
import com.example.ui.theme.BrandRed

private data class ToolTileData(
    val tool: ToolType,
    val icon: ImageVector,
    val iconColor: Color,
    val label: String = tool.title,
    val badge: String? = tool.badge,
)

private data class ToolSection(
    val heading: String,
    val items: List<ToolTileData>,
)

@Composable
fun ToolsScreen(
    onToolClick: (ToolType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sections = listOf(
        ToolSection(
            heading = "Import",
            items = listOf(
                ToolTileData(ToolType.IMPORT_FILES, Icons.Rounded.FileOpen, AccentBlue, "Files"),
                ToolTileData(ToolType.IMPORT_IMAGES, Icons.Rounded.Image, AccentPink, "Images"),
                ToolTileData(ToolType.SCAN, Icons.Rounded.DocumentScanner, AccentGreen, "Scan"),
            ),
        ),
        ToolSection(
            heading = "Create",
            items = listOf(
                ToolTileData(ToolType.CREATE_PDF, Icons.Rounded.NoteAdd, BrandRed, "Create PDF"),
                ToolTileData(ToolType.CREATE_FOLDER, Icons.Rounded.CreateNewFolder, AccentOrange, "Create folder"),
            ),
        ),
        ToolSection(
            heading = "Convert",
            items = listOf(
                ToolTileData(ToolType.IMAGE_TO_PDF, Icons.Rounded.Image, BrandRed, "Image to PDF"),
                ToolTileData(ToolType.SCAN_TO_PDF, Icons.Rounded.DocumentScanner, AccentCyan, "Scan to PDF"),
                ToolTileData(ToolType.TEXT_TO_PDF, Icons.Rounded.TextSnippet, AccentBlue, "Text to PDF", "NEW"),
                ToolTileData(ToolType.ID_CARD, Icons.Rounded.Badge, AccentPurple, "ID card"),
                ToolTileData(ToolType.WORD_TO_PDF, Icons.Rounded.Description, AccentBlue, "Word to PDF"),
                ToolTileData(ToolType.PDF_TO_WORD, Icons.Rounded.PictureAsPdf, AccentOrange, "PDF to Word"),
                ToolTileData(ToolType.PPT_TO_PDF, Icons.Rounded.Slideshow, AccentOrange, "PPT to PDF"),
                ToolTileData(ToolType.PDF_TO_IMAGE, Icons.Rounded.Collections, AccentPink, "PDF to Image"),
                ToolTileData(ToolType.PDF_TO_LONG_IMAGE, Icons.Rounded.ViewDay, AccentCyan, "PDF to Long Image"),
                ToolTileData(ToolType.IMAGE_TO_TEXT, Icons.Rounded.AutoAwesome, AccentGreen, "Image to Text", "AD"),
            ),
        ),
        ToolSection(
            heading = "Edit",
            items = listOf(
                ToolTileData(ToolType.EDIT_TEXT, Icons.Rounded.EditNote, AccentBlue, "Edit Text"),
                ToolTileData(ToolType.ANNOTATE, Icons.Rounded.Draw, AccentOrange, "Annotate"),
                ToolTileData(ToolType.SIGN, Icons.Rounded.Gesture, AccentPurple, "Sign"),
                ToolTileData(ToolType.MERGE_PDF, Icons.Rounded.MergeType, AccentPurple, "Merge PDF"),
                ToolTileData(ToolType.SPLIT_PDF, Icons.Rounded.CallSplit, AccentBlue, "Split PDF"),
                ToolTileData(ToolType.COMPRESS_PDF, Icons.Rounded.Compress, AccentGreen, "Compress PDF"),
                ToolTileData(ToolType.ADD_TEXT, Icons.Rounded.TextFields, AccentCyan, "Add Text"),
                ToolTileData(ToolType.ADD_WATERMARK, Icons.Rounded.WaterDrop, AccentOrange, "Add Watermark"),
            ),
        ),
        ToolSection(
            heading = "Manage",
            items = listOf(
                ToolTileData(ToolType.IMPORT_FILES, Icons.Rounded.FileOpen, AccentBlue, "Import files"),
                ToolTileData(ToolType.CREATE_PDF, Icons.Rounded.NoteAdd, BrandRed, "Create PDF"),
                ToolTileData(ToolType.PRINT_PDF, Icons.Rounded.Print, AccentGreen, "Print PDF"),
                ToolTileData(ToolType.LOCK_PDF, Icons.Rounded.Lock, BrandRed, "Lock PDF"),
                ToolTileData(ToolType.UNLOCK_PDF, Icons.Rounded.LockOpen, AccentCyan, "Unlock PDF"),
                ToolTileData(ToolType.RECYCLE_BIN, Icons.Rounded.DeleteOutline, Color(0xFF6B7280), "Recycle Bin"),
            ),
        ),
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "tools_header") {
            Text(
                text = "Tools",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        sections.forEach { section ->
            item(key = "section_${section.heading}") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = section.heading,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    val rows = section.items.chunked(4)
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        rows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                rowItems.forEach { data ->
                                    ToolGridTile(
                                        data = data,
                                        onClick = { onToolClick(data.tool) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                repeat(4 - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolGridTile(
    data: ToolTileData,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable(onClick = onClick)
                .padding(horizontal = 4.dp, vertical = 14.dp)
                .testTag("tool_tile_${data.tool.name.lowercase()}_${data.label.lowercase().replace(' ', '_')}"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = data.icon,
                contentDescription = data.label,
                tint = data.iconColor,
                modifier = Modifier.size(28.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = data.label,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.height(30.dp),
            )
        }

        if (data.badge != null) {
            val isNew = data.badge == "NEW"
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 5.dp, end = 5.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isNew) BrandRed else Color(0xFF9AA0AA))
                    .padding(horizontal = 5.dp, vertical = 1.5.dp),
            ) {
                Text(
                    text = data.badge,
                    color = Color.White,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 10.sp,
                )
            }
        }
    }
}
