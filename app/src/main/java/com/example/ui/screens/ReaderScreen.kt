package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.util.LruCache
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.absoluteValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.DocumentEntity
import com.example.data.local.PageBookmarkEntity
import com.example.data.local.SignatureEntity
import com.example.data.model.ReaderMode
import com.example.data.model.ReadingTheme
import com.example.data.model.ToolType
import com.example.engine.AnnotateTool
import com.example.engine.EditTool
import com.example.engine.FillOutTool
import com.example.engine.FormatUtils
import com.example.engine.NormalizedPoint
import com.example.engine.PageOverlayItem
import com.example.engine.PdfEngine
import androidx.compose.ui.text.font.FontFamily
import com.example.engine.RectStyle
import com.example.engine.SystemActions
import com.example.engine.TextFontFamily
import com.example.ui.theme.BrandRed
import com.example.ui.theme.HighlightYellow
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

private data class InlineTextEditorState(
    val id: String,
    val pageIndex: Int,
    val x: Float,
    val y: Float,
    val text: String,
    val bold: Boolean,
    val italic: Boolean,
    val fontFamily: TextFontFamily,
    val colorArgb: Int,
    val fontSizeSp: Float,
    val existingOverlayId: String? = null,
)

private fun TextFontFamily.toComposeFontFamily(): FontFamily = when (this) {
    TextFontFamily.SANS -> FontFamily.SansSerif
    TextFontFamily.SERIF -> FontFamily.Serif
    TextFontFamily.CURSIVE -> FontFamily.Cursive
    TextFontFamily.MONO -> FontFamily.Monospace
}

@Composable
fun ReaderScreen(
    document: DocumentEntity,
    readableFilePath: String,
    initialPage: Int = 0,
    initialMode: ReaderMode = ReaderMode.VIEW,
    readingTheme: ReadingTheme,
    pageBookmarks: List<PageBookmarkEntity>,
    signatures: List<SignatureEntity>,
    isProcessing: Boolean,
    onBack: () -> Unit,
    onCycleReadingTheme: () -> Unit,
    onConvertToWord: () -> Unit,
    onOpenFileOptions: () -> Unit,
    onTogglePageBookmark: (pageIndex: Int, currentlyBookmarked: Boolean) -> Unit,
    onLaunchTool: (ToolType) -> Unit,
    onSaveEdits: (overlays: List<PageOverlayItem>, saveAsCopy: Boolean) -> Unit,
    onSaveSignatureBitmap: (Bitmap) -> Unit,
    onImportSignatureUri: (Uri) -> Unit,
    onDeleteSignature: (SignatureEntity) -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(initialMode) }
    var editTool by remember { mutableStateOf(EditTool.EDIT_TEXT) }
    var annotateTool by remember { mutableStateOf(AnnotateTool.AREA_HIGHLIGHT) }
    var annotateColor by remember { mutableStateOf(HighlightYellow) }
    var fillOutTool by remember { mutableStateOf(FillOutTool.TEXT) }
    var textSizeSp by remember { mutableFloatStateOf(16f) }
    var textBold by remember { mutableStateOf(false) }
    var textItalic by remember { mutableStateOf(false) }
    var textFontFamily by remember { mutableStateOf(TextFontFamily.SANS) }
    var textColor by remember { mutableStateOf(Color(0xFF111111)) }

    var showMoreTools by remember { mutableStateOf(false) }
    var showCreateSigSheet by remember { mutableStateOf(false) }
    var showDrawSigDialog by remember { mutableStateOf(false) }
    var showInsertTextDialog by remember { mutableStateOf(false) }
    var pendingTextPlacement by remember { mutableStateOf<Pair<Int, NormalizedPoint>?>(null) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showSearchBar by remember { mutableStateOf(false) }

    var pageCount by remember { mutableIntStateOf(document.pageCount.coerceAtLeast(1)) }
    var fileMissing by remember(readableFilePath) { mutableStateOf(!File(readableFilePath).exists()) }
    var isSlideMode by remember { mutableStateOf(true) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    // Undo / Redo overlay stacks
    val overlays = remember { mutableStateListOf<PageOverlayItem>() }
    val redoStack = remember { mutableStateListOf<PageOverlayItem>() }
    var activeInlineEditor by remember { mutableStateOf<InlineTextEditorState?>(null) }
    var renderVersion by remember { mutableIntStateOf(0) }

    fun commitInlineEditor(editor: InlineTextEditorState? = activeInlineEditor) {
        if (editor == null) return
        val trimmed = editor.text.trimEnd()
        // If editing an existing overlay, remove old copy first
        if (editor.existingOverlayId != null) {
            overlays.removeAll { it.id == editor.existingOverlayId }
        }
        if (trimmed.isNotBlank()) {
            overlays.add(
                PageOverlayItem.TextAnnotation(
                    id = editor.id,
                    pageIndex = editor.pageIndex,
                    x = editor.x,
                    y = editor.y,
                    text = trimmed,
                    fontSizeSp = editor.fontSizeSp,
                    colorArgb = editor.colorArgb,
                    bold = editor.bold,
                    italic = editor.italic,
                    fontFamily = editor.fontFamily,
                )
            )
            redoStack.clear()
        }
        activeInlineEditor = null
    }

    // Memory-aware LRU cache for smooth offline page flipping
    val bitmapCache = remember(readableFilePath, renderVersion) {
        val maxKb = (Runtime.getRuntime().maxMemory() / 1024L / 8L).toInt().coerceIn(16 * 1024, 48 * 1024)
        object : LruCache<Int, Bitmap>(maxKb) {
            override fun sizeOf(key: Int, value: Bitmap): Int = value.byteCount / 1024
        }
    }

    LaunchedEffect(readableFilePath) {
        val file = File(readableFilePath)
        val exists = withContext(Dispatchers.IO) { file.exists() && file.length() > 0L }
        fileMissing = !exists
        if (exists) {
            val count = withContext(Dispatchers.IO) { PdfEngine.getPageCount(file) }
            if (count > 0) pageCount = count
            else fileMissing = true
        }
    }

    DisposableEffect(readableFilePath) {
        onDispose { bitmapCache.evictAll() }
    }

    BackHandler {
        if (activeInlineEditor != null) {
            commitInlineEditor()
        } else if (mode != ReaderMode.VIEW) {
            mode = ReaderMode.VIEW
        } else {
            onBack()
        }
    }

    val safeInitialPage = initialPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = safeInitialPage)
    val pagerState = rememberPagerState(initialPage = safeInitialPage, pageCount = { pageCount.coerceAtLeast(1) })
    val currentPageIndex by remember {
        derivedStateOf {
            (if (isSlideMode) pagerState.currentPage else listState.firstVisibleItemIndex)
                .coerceIn(0, (pageCount - 1).coerceAtLeast(0))
        }
    }
    val currentPageBookmarked = pageBookmarks.any { it.pageIndex == currentPageIndex }

    // Pre-warm adjacent pages off the UI thread so sliding/scrolling feels instant offline
    LaunchedEffect(readableFilePath, currentPageIndex, pageCount, bitmapCache, fileMissing) {
        if (!fileMissing) {
            val file = File(readableFilePath)
            withContext(Dispatchers.IO) {
                listOf(currentPageIndex + 1, currentPageIndex - 1)
                    .filter { it in 0 until pageCount && bitmapCache.get(it) == null }
                    .forEach { idx ->
                        val bmp = PdfEngine.renderPageBitmap(file, idx, maxWidthPx = 1100, backgroundColor = AndroidColor.WHITE)
                        if (bmp != null) bitmapCache.put(idx, bmp)
                    }
            }
        }
    }

    // Reset zoom gently when switching pages in slide mode
    LaunchedEffect(pagerState.currentPage, isSlideMode) {
        if (isSlideMode && zoomScale > 1.01f) {
            zoomScale = 1f
            panOffset = Offset.Zero
        }
    }

    // Image pickers for Insert Image & Signature Import
    val insertImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            val bmp = PdfEngine.decodeSampledBitmap(context, uri, 900)
            if (bmp != null) {
                val out = File(context.cacheDir, "ins_${System.currentTimeMillis()}.png")
                FileOutputStream(out).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
                val aspect = bmp.height.toFloat() / bmp.width.coerceAtLeast(1)
                bmp.recycle()
                overlays.add(
                    PageOverlayItem.ImagePlacement(
                        id = UUID.randomUUID().toString(),
                        pageIndex = currentPageIndex,
                        x = 0.25f,
                        y = 0.30f,
                        widthNorm = 0.45f,
                        heightNorm = (0.45f * aspect * 0.72f).coerceIn(0.08f, 0.5f),
                        filePath = out.absolutePath,
                    )
                )
                redoStack.clear()
                onToast("Image placed on page ${currentPageIndex + 1}")
            }
        }
    }

    val signatureGalleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) onImportSignatureUri(uri)
    }

    val bgColor = when (readingTheme) {
        ReadingTheme.LIGHT -> if (mode == ReaderMode.VIEW) Color(0xFFF3F4F6) else Color(0xFFE9ECF1)
        ReadingTheme.SEPIA -> Color(0xFFEDE2CE)
        ReadingTheme.NIGHT -> Color(0xFF141518)
    }

    val pageColorFilter = remember(readingTheme) {
        when (readingTheme) {
            ReadingTheme.LIGHT -> null
            ReadingTheme.SEPIA -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        0.95f, 0f, 0f, 0f, 8f,
                        0f, 0.89f, 0f, 0f, 4f,
                        0f, 0f, 0.76f, 0f, -6f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            )
            ReadingTheme.NIGHT -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        -0.9f, 0f, 0f, 0f, 235f,
                        0f, -0.9f, 0f, 0f, 235f,
                        0f, 0f, -0.9f, 0f, 235f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        // Top App Bar changes cleanly between VIEW and EDIT/ANNOTATE/SIGN/FILL_OUT modes
        if (mode == ReaderMode.VIEW) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("reader_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(
                    onClick = {
                        val target = currentPageIndex
                        isSlideMode = !isSlideMode
                        zoomScale = 1f
                        panOffset = Offset.Zero
                        coroutineScope.launch {
                            if (isSlideMode) pagerState.scrollToPage(target.coerceIn(0, (pageCount - 1).coerceAtLeast(0)))
                            else listState.scrollToItem(target.coerceIn(0, (pageCount - 1).coerceAtLeast(0)))
                        }
                        onToast(if (isSlideMode) "Page slide mode" else "Vertical scroll mode")
                    },
                    modifier = Modifier.testTag("reader_page_mode"),
                ) {
                    Icon(
                        imageVector = if (isSlideMode) Icons.Outlined.ViewAgenda else Icons.Outlined.MenuBook,
                        contentDescription = if (isSlideMode) "Switch to vertical scroll" else "Switch to page slide",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                IconButton(onClick = onCycleReadingTheme, modifier = Modifier.testTag("reader_theme")) {
                    Icon(Icons.Outlined.Contrast, contentDescription = "Reading mode (${readingTheme.label})", tint = MaterialTheme.colorScheme.onBackground)
                }
                IconButton(onClick = onConvertToWord, modifier = Modifier.testTag("reader_convert_word")) {
                    Icon(Icons.Outlined.Description, contentDescription = "Convert to Word", tint = MaterialTheme.colorScheme.onBackground)
                }
                IconButton(onClick = { showSearchBar = !showSearchBar }, modifier = Modifier.testTag("reader_search")) {
                    Icon(
                        Icons.Outlined.Search,
                        contentDescription = "Search / Jump to page",
                        tint = if (showSearchBar) BrandRed else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = { SystemActions.shareFile(context, File(readableFilePath), "application/pdf") },
                    modifier = Modifier.testTag("reader_share"),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = "Share", tint = MaterialTheme.colorScheme.onBackground)
                }
                IconButton(
                    onClick = { onTogglePageBookmark(currentPageIndex, currentPageBookmarked) },
                    modifier = Modifier.testTag("reader_bookmark"),
                ) {
                    Icon(
                        if (currentPageBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = "Bookmark page",
                        tint = if (currentPageBookmarked) BrandRed else MaterialTheme.colorScheme.onBackground,
                    )
                }
                IconButton(onClick = onOpenFileOptions, modifier = Modifier.testTag("reader_more")) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "File options", tint = MaterialTheme.colorScheme.onBackground)
                }
            }
            if (showSearchBar) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Jump to page (1–$pageCount)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = {
                            val target = searchQuery.toIntOrNull()?.minus(1)
                            if (target != null && target in 0 until pageCount) {
                                coroutineScope.launch {
                                    if (isSlideMode) pagerState.animateScrollToPage(target)
                                    else listState.animateScrollToItem(target)
                                }
                                showSearchBar = false
                                showJumpDialog = false
                                searchQuery = ""
                            } else {
                                onToast("Enter a page number 1–$pageCount")
                            }
                        },
                    ) { Text("Go", color = BrandRed) }
                }
            }
        } else {
            ReaderModeTopBar(
                canUndo = overlays.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                hasChanges = overlays.isNotEmpty() || activeInlineEditor?.text?.isNotBlank() == true,
                onClose = {
                    commitInlineEditor()
                    mode = ReaderMode.VIEW
                },
                onHelp = { showHelpDialog = true },
                onUndo = {
                    if (activeInlineEditor != null) {
                        activeInlineEditor = null
                    } else if (overlays.isNotEmpty()) {
                        redoStack.add(overlays.removeAt(overlays.lastIndex))
                    }
                },
                onRedo = {
                    if (redoStack.isNotEmpty()) {
                        overlays.add(redoStack.removeAt(redoStack.lastIndex))
                    }
                },
                onSave = { saveAsCopy ->
                    commitInlineEditor()
                    if (overlays.isEmpty()) {
                        onToast("No changes to save yet")
                    } else {
                        onSaveEdits(overlays.toList(), saveAsCopy)
                        overlays.clear()
                        redoStack.clear()
                        renderVersion++
                        mode = ReaderMode.VIEW
                    }
                },
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        // Reader body
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(bgColor)
                .imePadding()
                .then(
                    if (mode == ReaderMode.VIEW && !fileMissing) {
                        Modifier.pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                do {
                                    val event = awaitPointerEvent()
                                    val pressedCount = event.changes.count { it.pressed }
                                    if (pressedCount >= 2 || zoomScale > 1.02f) {
                                        val zoom = event.calculateZoom()
                                        val pan = event.calculatePan()
                                        if (pressedCount >= 2 || zoom != 1f || zoomScale > 1.02f) {
                                            val nextZoom = (zoomScale * zoom).coerceIn(1f, 3.5f)
                                            zoomScale = nextZoom
                                            panOffset = if (nextZoom > 1.02f) {
                                                Offset(
                                                    (panOffset.x + pan.x).coerceIn(-650f, 650f),
                                                    (panOffset.y + pan.y).coerceIn(-650f, 650f),
                                                )
                                            } else Offset.Zero
                                            if (pressedCount >= 2) {
                                                event.changes.forEach { it.consume() }
                                            }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })
                            }
                        }
                    } else Modifier
                ),
        ) {
            val allowSwipeOrScroll = zoomScale <= 1.05f &&
                activeInlineEditor == null &&
                (mode == ReaderMode.VIEW || mode == ReaderMode.SIGN || mode == ReaderMode.FILL_OUT)

            val startInlineEditHandler: (Int, NormalizedPoint, Boolean) -> Unit = { pageIdx, pt, isPenStyle ->
                commitInlineEditor()
                activeInlineEditor = InlineTextEditorState(
                    id = UUID.randomUUID().toString(),
                    pageIndex = pageIdx,
                    x = pt.x.coerceIn(0.02f, 0.85f),
                    y = pt.y.coerceIn(0.02f, 0.90f),
                    text = "",
                    bold = textBold,
                    italic = if (isPenStyle) true else textItalic,
                    fontFamily = if (isPenStyle && textFontFamily == TextFontFamily.SANS) TextFontFamily.CURSIVE else textFontFamily,
                    colorArgb = textColor.toArgb(),
                    fontSizeSp = textSizeSp,
                )
            }

            val editExistingTextHandler: (PageOverlayItem.TextAnnotation) -> Unit = { existing ->
                commitInlineEditor()
                textSizeSp = existing.fontSizeSp
                textBold = existing.bold
                textItalic = existing.italic
                textFontFamily = existing.fontFamily
                textColor = Color(existing.colorArgb)
                activeInlineEditor = InlineTextEditorState(
                    id = existing.id,
                    pageIndex = existing.pageIndex,
                    x = existing.x,
                    y = existing.y,
                    text = existing.text,
                    bold = existing.bold,
                    italic = existing.italic,
                    fontFamily = existing.fontFamily,
                    colorArgb = existing.colorArgb,
                    fontSizeSp = existing.fontSizeSp,
                    existingOverlayId = existing.id,
                )
            }

            if (fileMissing) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Description,
                        contentDescription = "Cannot open file",
                        tint = BrandRed,
                        modifier = Modifier.size(48.dp),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Unable to open this PDF",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "The file may be missing, moved, or damaged. Go back and try re-importing it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    TextButton(onClick = onBack) {
                        Text("Go back", color = BrandRed)
                    }
                }
            } else if (isSlideMode) {
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = allowSwipeOrScroll,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                    pageSpacing = 12.dp,
                    beyondViewportPageCount = 1,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("reader_horizontal_pager")
                        .graphicsLayer {
                            scaleX = zoomScale
                            scaleY = zoomScale
                            translationX = panOffset.x
                            translationY = panOffset.y
                        },
                ) { pageIdx ->
                    val pageOffset = (
                        (pagerState.currentPage - pageIdx) + pagerState.currentPageOffsetFraction
                        ).absoluteValue.coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val scale = 1f - (0.07f * pageOffset)
                                scaleX = scale
                                scaleY = scale
                                alpha = 1f - (0.28f * pageOffset)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        PdfPageSurface(
                            filePath = readableFilePath,
                            pageIndex = pageIdx,
                            cache = bitmapCache,
                            colorFilter = pageColorFilter,
                            mode = mode,
                            editTool = editTool,
                            annotateTool = annotateTool,
                            annotateColor = annotateColor,
                            fillOutTool = fillOutTool,
                            pageOverlays = overlays.filter { it.pageIndex == pageIdx },
                            activeInlineEditor = activeInlineEditor?.takeIf { it.pageIndex == pageIdx },
                            onStartInlineEdit = { pt, isPenStyle -> startInlineEditHandler(pageIdx, pt, isPenStyle) },
                            onEditExistingText = editExistingTextHandler,
                            onUpdateInlineText = { newText ->
                                activeInlineEditor = activeInlineEditor?.copy(text = newText)
                            },
                            onCommitInlineEdit = { commitInlineEditor() },
                            onCancelInlineEdit = {
                                val current = activeInlineEditor
                                if (current?.existingOverlayId != null) {
                                    overlays.removeAll { it.id == current.existingOverlayId }
                                }
                                activeInlineEditor = null
                            },
                            onAddOverlay = { item ->
                                commitInlineEditor()
                                overlays.add(item)
                                redoStack.clear()
                            },
                            onRequestInsertText = { pt ->
                                pendingTextPlacement = pageIdx to pt
                                showInsertTextDialog = true
                            },
                            onRequestInsertImage = {
                                insertImagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onToast = onToast,
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    userScrollEnabled = allowSwipeOrScroll,
                    contentPadding = PaddingValues(vertical = 12.dp, horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoomScale
                            scaleY = zoomScale
                            translationX = panOffset.x
                            translationY = panOffset.y
                        },
                ) {
                    items(count = pageCount, key = { "page_${it}_$renderVersion" }) { pageIdx ->
                        PdfPageSurface(
                            filePath = readableFilePath,
                            pageIndex = pageIdx,
                            cache = bitmapCache,
                            colorFilter = pageColorFilter,
                            mode = mode,
                            editTool = editTool,
                            annotateTool = annotateTool,
                            annotateColor = annotateColor,
                            fillOutTool = fillOutTool,
                            pageOverlays = overlays.filter { it.pageIndex == pageIdx },
                            activeInlineEditor = activeInlineEditor?.takeIf { it.pageIndex == pageIdx },
                            onStartInlineEdit = { pt, isPenStyle -> startInlineEditHandler(pageIdx, pt, isPenStyle) },
                            onEditExistingText = editExistingTextHandler,
                            onUpdateInlineText = { newText ->
                                activeInlineEditor = activeInlineEditor?.copy(text = newText)
                            },
                            onCommitInlineEdit = { commitInlineEditor() },
                            onCancelInlineEdit = {
                                val current = activeInlineEditor
                                if (current?.existingOverlayId != null) {
                                    overlays.removeAll { it.id == current.existingOverlayId }
                                }
                                activeInlineEditor = null
                            },
                            onAddOverlay = { item ->
                                commitInlineEditor()
                                overlays.add(item)
                                redoStack.clear()
                            },
                            onRequestInsertText = { pt ->
                                pendingTextPlacement = pageIdx to pt
                                showInsertTextDialog = true
                            },
                            onRequestInsertImage = {
                                insertImagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onToast = onToast,
                        )
                    }
                }
            }

            if (!fileMissing && isSlideMode && mode == ReaderMode.VIEW) {
                // Floating bottom pill with smooth Prev / Next slide controls
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xCC111111),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                        .testTag("reader_slide_controls"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable(enabled = currentPageIndex > 0) {
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage((currentPageIndex - 1).coerceAtLeast(0))
                                    }
                                }
                                .testTag("reader_prev_page"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Previous page",
                                tint = if (currentPageIndex > 0) Color.White else Color.White.copy(alpha = 0.35f),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Text(
                            text = "${currentPageIndex + 1} / $pageCount",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            modifier = Modifier
                                .clickable { showJumpDialog = true }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable(enabled = currentPageIndex < pageCount - 1) {
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage((currentPageIndex + 1).coerceAtMost(pageCount - 1))
                                    }
                                }
                                .testTag("reader_next_page"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Next page",
                                tint = if (currentPageIndex < pageCount - 1) Color.White else Color.White.copy(alpha = 0.35f),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            } else if (!fileMissing) {
                // Compact page indicator pill "1 / N"
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xB3111111),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 14.dp, top = 12.dp)
                        .clickable { showJumpDialog = true },
                ) {
                    Text(
                        text = "${currentPageIndex + 1} / $pageCount",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            if (isProcessing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x44000000)),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = BrandRed)
                }
            }
        }

        // Bottom Toolbar
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        when (mode) {
            ReaderMode.VIEW -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .height(64.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ReaderBottomItem(Icons.Outlined.Edit, "Edit", "reader_tab_edit", { mode = ReaderMode.EDIT_TEXT }, Modifier.weight(1f))
                    ReaderBottomItem(Icons.Outlined.Draw, "Annotate", "reader_tab_annotate", { mode = ReaderMode.ANNOTATE }, Modifier.weight(1f))
                    ReaderBottomItem(Icons.Outlined.Gesture, "Sign", "reader_tab_sign", { mode = ReaderMode.SIGN }, Modifier.weight(1f))
                    ReaderBottomItem(Icons.Outlined.EditNote, "Fill out", "reader_tab_fill_out", { mode = ReaderMode.FILL_OUT }, Modifier.weight(1f))
                    ReaderBottomItem(Icons.Outlined.GridView, "More tools", "reader_tab_more_tools", { showMoreTools = true }, Modifier.weight(1f))
                }
            }
            ReaderMode.EDIT_TEXT -> EditTextToolbar(
                selectedTool = editTool,
                onSelectTool = { tool ->
                    editTool = tool
                    if (tool == EditTool.INSERT_IMAGE) {
                        insertImagePicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    } else if (tool == EditTool.INSERT_TEXT) {
                        pendingTextPlacement = currentPageIndex to NormalizedPoint(0.18f, 0.25f)
                        showInsertTextDialog = true
                    }
                },
            )
            ReaderMode.ANNOTATE -> AnnotateToolbar(
                selectedTool = annotateTool,
                selectedColor = annotateColor,
                onSelectTool = { annotateTool = it },
                onSelectColor = { annotateColor = it },
            )
            ReaderMode.SIGN -> SignatureBottomPanel(
                signatures = signatures,
                onCreateSignatureClick = { showCreateSigSheet = true },
                onSelectSignature = { sig ->
                    overlays.add(
                        PageOverlayItem.ImagePlacement(
                            id = UUID.randomUUID().toString(),
                            pageIndex = currentPageIndex,
                            x = 0.30f,
                            y = 0.65f,
                            widthNorm = 0.36f,
                            heightNorm = 0.14f,
                            filePath = sig.imagePath,
                        )
                    )
                    redoStack.clear()
                    onToast("Placed signature on page ${currentPageIndex + 1}")
                },
                onDeleteSignature = onDeleteSignature,
            )
            ReaderMode.FILL_OUT -> FillOutToolbar(
                selectedTool = fillOutTool,
                textSizeSp = activeInlineEditor?.fontSizeSp ?: textSizeSp,
                textBold = activeInlineEditor?.bold ?: textBold,
                textItalic = activeInlineEditor?.italic ?: textItalic,
                textFontFamily = activeInlineEditor?.fontFamily ?: textFontFamily,
                textColor = activeInlineEditor?.let { Color(it.colorArgb) } ?: textColor,
                onSelectTool = { tool ->
                    commitInlineEditor()
                    fillOutTool = tool
                    if (tool == FillOutTool.SIGNATURE && textColor == Color(0xFF111111)) {
                        textColor = Color(0xFF1A3C8F)
                        textItalic = true
                        textSizeSp = 18f
                    } else if (tool == FillOutTool.TEXT && textColor == Color(0xFF1A3C8F)) {
                        textColor = Color(0xFF111111)
                        textItalic = false
                        textSizeSp = 16f
                    }
                },
                onTextSizeChange = { size ->
                    textSizeSp = size
                    activeInlineEditor = activeInlineEditor?.copy(fontSizeSp = size)
                },
                onToggleBold = {
                    val next = !(activeInlineEditor?.bold ?: textBold)
                    textBold = next
                    activeInlineEditor = activeInlineEditor?.copy(bold = next)
                },
                onToggleItalic = {
                    val next = !(activeInlineEditor?.italic ?: textItalic)
                    textItalic = next
                    activeInlineEditor = activeInlineEditor?.copy(italic = next)
                },
                onSelectFontFamily = { family ->
                    textFontFamily = family
                    activeInlineEditor = activeInlineEditor?.copy(fontFamily = family)
                },
                onSelectColor = { color ->
                    textColor = color
                    activeInlineEditor = activeInlineEditor?.copy(colorArgb = color.toArgb())
                },
            )
        }
    }

    if (showMoreTools) {
        ReaderMoreToolsSheet(
            onDismiss = { showMoreTools = false },
            onToolSelected = onLaunchTool,
        )
    }

    if (showCreateSigSheet) {
        CreateSignatureSheet(
            onDismiss = { showCreateSigSheet = false },
            onDrawSignature = { showDrawSigDialog = true },
            onScanSignature = {
                signatureGalleryPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onImportGallery = {
                signatureGalleryPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
        )
    }

    if (showDrawSigDialog) {
        DrawSignatureDialog(
            onDismiss = { showDrawSigDialog = false },
            onSaveBitmap = { bmp ->
                showDrawSigDialog = false
                onSaveSignatureBitmap(bmp)
            },
        )
    }

    if (showInsertTextDialog) {
        val target = pendingTextPlacement ?: (currentPageIndex to NormalizedPoint(0.2f, 0.25f))
        InsertTextDialog(
            onDismiss = { showInsertTextDialog = false },
            onConfirm = { txt, fontSize, colorArgb, bold, italic, family ->
                showInsertTextDialog = false
                overlays.add(
                    PageOverlayItem.TextAnnotation(
                        id = UUID.randomUUID().toString(),
                        pageIndex = target.first,
                        x = target.second.x,
                        y = target.second.y,
                        text = txt,
                        fontSizeSp = fontSize,
                        colorArgb = colorArgb,
                        bold = bold,
                        italic = italic,
                        fontFamily = family,
                    )
                )
                redoStack.clear()
            },
        )
    }

    if (showHelpDialog) {
        val tip = when (mode) {
            ReaderMode.EDIT_TEXT -> "Tap anywhere on the page to insert or edit text, or pick Insert Images to place photos."
            ReaderMode.ANNOTATE -> "Drag across the page to draw doodles, highlight areas, underline, or strike through content."
            ReaderMode.SIGN -> "Create a signature below, then tap it to place it onto the current page. Tap Save when ready."
            ReaderMode.FILL_OUT -> "Select the Pen or Text icon below and tap anywhere on the page to type directly with the keyboard. Use the other icons to stamp dates, ticks, crosses, dots, or checkboxes."
            ReaderMode.VIEW -> "Pinch to zoom, scroll vertically, and use the bottom toolbar to edit or annotate."
        }
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            containerColor = MaterialTheme.colorScheme.background,
            title = { Text("Tips", style = MaterialTheme.typography.titleMedium) },
            text = { Text(tip, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = { TextButton(onClick = { showHelpDialog = false }) { Text("Got it", color = BrandRed) } },
        )
    }

    if (showJumpDialog) {
        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            containerColor = MaterialTheme.colorScheme.background,
            title = { Text(document.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Text(
                    "Page ${currentPageIndex + 1} of $pageCount\nSize: ${FormatUtils.formatFileSize(document.sizeBytes)}\nReading mode: ${readingTheme.label}",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = { TextButton(onClick = { showJumpDialog = false }) { Text("Close", color = BrandRed) } },
        )
    }
}

@Composable
private fun ReaderBottomItem(
    icon: ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(64.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.height(3.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onBackground, maxLines = 1)
    }
}

@Composable
private fun PdfPageSurface(
    filePath: String,
    pageIndex: Int,
    cache: LruCache<Int, Bitmap>,
    colorFilter: ColorFilter?,
    mode: ReaderMode,
    editTool: EditTool,
    annotateTool: AnnotateTool,
    annotateColor: Color,
    fillOutTool: FillOutTool,
    pageOverlays: List<PageOverlayItem>,
    activeInlineEditor: InlineTextEditorState?,
    onStartInlineEdit: (NormalizedPoint, isPenStyle: Boolean) -> Unit,
    onEditExistingText: (PageOverlayItem.TextAnnotation) -> Unit,
    onUpdateInlineText: (String) -> Unit,
    onCommitInlineEdit: () -> Unit,
    onCancelInlineEdit: () -> Unit,
    onAddOverlay: (PageOverlayItem) -> Unit,
    onRequestInsertText: (NormalizedPoint) -> Unit,
    onRequestInsertImage: () -> Unit,
    onToast: (String) -> Unit,
) {
    var bitmap by remember(filePath, pageIndex, cache) { mutableStateOf(cache.get(pageIndex)) }
    var loadFailed by remember(filePath, pageIndex, cache) { mutableStateOf(false) }
    var draftPoints by remember { mutableStateOf<List<NormalizedPoint>>(emptyList()) }
    var draftStart by remember { mutableStateOf<NormalizedPoint?>(null) }
    var draftEnd by remember { mutableStateOf<NormalizedPoint?>(null) }

    LaunchedEffect(filePath, pageIndex, cache) {
        if (bitmap == null) {
            val rendered = withContext(Dispatchers.IO) {
                PdfEngine.renderPageBitmap(File(filePath), pageIndex, maxWidthPx = 1100, backgroundColor = AndroidColor.WHITE)
            }
            if (rendered != null) {
                cache.put(pageIndex, rendered)
                bitmap = rendered
                loadFailed = false
            } else {
                loadFailed = true
            }
        }
    }

    val aspectRatio = remember(bitmap) {
        val b = bitmap
        if (b != null && b.height > 0) b.width.toFloat() / b.height.toFloat() else (595f / 842f)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(4.dp))
            .background(Color.White)
            .border(0.5.dp, Color(0xFFDDE1E8), RoundedCornerShape(4.dp))
            .pointerInput(mode, editTool, fillOutTool, activeInlineEditor != null) {
                if (mode == ReaderMode.EDIT_TEXT) {
                    detectTapGestures { offset ->
                        val norm = NormalizedPoint(
                            (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                            (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f),
                        )
                        when (editTool) {
                            EditTool.EDIT_TEXT, EditTool.INSERT_TEXT -> onRequestInsertText(norm)
                            EditTool.INSERT_IMAGE -> onRequestInsertImage()
                        }
                    }
                } else if (mode == ReaderMode.FILL_OUT) {
                    detectTapGestures { offset ->
                        val norm = NormalizedPoint(
                            (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                            (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f),
                        )
                        when (fillOutTool) {
                            FillOutTool.SIGNATURE -> onStartInlineEdit(norm, true)
                            FillOutTool.TEXT -> onStartInlineEdit(norm, false)
                            else -> {
                                val defaultValue = when (fillOutTool) {
                                    FillOutTool.DATE -> FormatUtils.formatDate(System.currentTimeMillis())
                                    else -> ""
                                }
                                onAddOverlay(
                                    PageOverlayItem.FormStamp(
                                        id = UUID.randomUUID().toString(),
                                        pageIndex = pageIndex,
                                        x = norm.x,
                                        y = norm.y,
                                        kind = fillOutTool,
                                        value = defaultValue,
                                    )
                                )
                            }
                        }
                    }
                }
            }
            .pointerInput(mode, annotateTool, annotateColor) {
                if (mode == ReaderMode.ANNOTATE) {
                    detectDragGestures(
                        onDragStart = { start ->
                            val norm = NormalizedPoint(
                                (start.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                                (start.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f),
                            )
                            if (annotateTool == AnnotateTool.DOODLE) {
                                draftPoints = listOf(norm)
                            } else if (annotateTool != AnnotateTool.COPY) {
                                draftStart = norm
                                draftEnd = norm
                            }
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val norm = NormalizedPoint(
                                (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                                (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f),
                            )
                            if (annotateTool == AnnotateTool.DOODLE) {
                                draftPoints = draftPoints + norm
                            } else if (annotateTool != AnnotateTool.COPY) {
                                draftEnd = norm
                            }
                        },
                        onDragEnd = {
                            when (annotateTool) {
                                AnnotateTool.DOODLE -> {
                                    if (draftPoints.size >= 2) {
                                        onAddOverlay(
                                            PageOverlayItem.Stroke(
                                                id = UUID.randomUUID().toString(),
                                                pageIndex = pageIndex,
                                                points = draftPoints,
                                                colorArgb = annotateColor.toArgb(),
                                                strokeWidthNorm = 0.0055f,
                                            )
                                        )
                                    }
                                    draftPoints = emptyList()
                                }
                                AnnotateTool.TEXT_HIGHLIGHT,
                                AnnotateTool.AREA_HIGHLIGHT,
                                AnnotateTool.UNDERLINE,
                                AnnotateTool.STRIKETHROUGH -> {
                                    val s = draftStart
                                    val e = draftEnd
                                    if (s != null && e != null) {
                                        val style = when (annotateTool) {
                                            AnnotateTool.TEXT_HIGHLIGHT -> RectStyle.TEXT_LINE
                                            AnnotateTool.AREA_HIGHLIGHT -> RectStyle.AREA
                                            AnnotateTool.UNDERLINE -> RectStyle.UNDERLINE
                                            AnnotateTool.STRIKETHROUGH -> RectStyle.STRIKETHROUGH
                                            else -> RectStyle.AREA
                                        }
                                        onAddOverlay(
                                            PageOverlayItem.HighlightRect(
                                                id = UUID.randomUUID().toString(),
                                                pageIndex = pageIndex,
                                                start = s,
                                                end = e,
                                                colorArgb = annotateColor.copy(alpha = 0.45f).toArgb(),
                                                style = style,
                                            )
                                        )
                                    }
                                    draftStart = null
                                    draftEnd = null
                                }
                                AnnotateTool.COPY -> {
                                    onToast("Tip: use PDF to Word or Image to Text to extract full text")
                                }
                            }
                        },
                    )
                }
            },
    ) {
        val currentBmp = bitmap
        if (currentBmp != null) {
            Image(
                bitmap = currentBmp.asImageBitmap(),
                contentDescription = "Page ${pageIndex + 1}",
                contentScale = ContentScale.FillBounds,
                colorFilter = colorFilter,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (loadFailed) {
            Column(
                modifier = Modifier.align(Alignment.Center).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Description,
                    contentDescription = "Failed to load page ${pageIndex + 1}",
                    tint = Color(0xFF9AA0AA),
                    modifier = Modifier.size(36.dp),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Could not load page ${pageIndex + 1}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF6B7280),
                )
            }
        } else {
            CircularProgressIndicator(
                color = BrandRed,
                strokeWidth = 2.dp,
                modifier = Modifier.size(28.dp).align(Alignment.Center),
            )
        }

        // Placed images & signatures preview positioned with exact normalized coordinates
        pageOverlays.filterIsInstance<PageOverlayItem.ImagePlacement>().forEach { img ->
            val previewBmp = remember(img.filePath) { BitmapFactory.decodeFile(img.filePath) }
            if (previewBmp != null) {
                Image(
                    bitmap = previewBmp.asImageBitmap(),
                    contentDescription = "Placed image",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = maxWidth * img.x, y = maxHeight * img.y)
                        .width(maxWidth * img.widthNorm)
                        .height(maxHeight * img.heightNorm),
                )
            }
        }

        // Live vector overlays (doodles, highlights, underlines, text previews, stamps)
        Canvas(modifier = Modifier.fillMaxSize()) {
            pageOverlays.forEach { item ->
                when (item) {
                    is PageOverlayItem.Stroke -> {
                        if (item.points.size >= 2) {
                            val path = Path().apply {
                                moveTo(item.points.first().x * size.width, item.points.first().y * size.height)
                                item.points.drop(1).forEach { lineTo(it.x * size.width, it.y * size.height) }
                            }
                            drawPath(
                                path = path,
                                color = Color(item.colorArgb),
                                style = Stroke(width = (item.strokeWidthNorm * size.width).coerceAtLeast(3f), cap = StrokeCap.Round, join = StrokeJoin.Round),
                            )
                        }
                    }
                    is PageOverlayItem.HighlightRect -> {
                        val l = minOf(item.start.x, item.end.x) * size.width
                        val r = maxOf(item.start.x, item.end.x) * size.width
                        val t = minOf(item.start.y, item.end.y) * size.height
                        val b = maxOf(item.start.y, item.end.y) * size.height
                        val c = Color(item.colorArgb)
                        when (item.style) {
                            RectStyle.AREA, RectStyle.TEXT_LINE -> drawRect(c, Offset(l, t), Size((r - l).coerceAtLeast(6f), (b - t).coerceAtLeast(6f)))
                            RectStyle.UNDERLINE -> drawLine(c.copy(alpha = 1f), Offset(l, b), Offset(r, b), strokeWidth = 4f)
                            RectStyle.STRIKETHROUGH -> drawLine(c.copy(alpha = 1f), Offset(l, (t + b) / 2f), Offset(r, (t + b) / 2f), strokeWidth = 4f)
                        }
                    }
                    is PageOverlayItem.FormStamp -> {
                        val cx = item.x * size.width
                        val cy = item.y * size.height
                        if (item.kind == FillOutTool.DOT) {
                            drawCircle(Color(item.colorArgb), radius = 8f, center = Offset(cx, cy))
                        } else if (item.kind == FillOutTool.CHECKBOX) {
                            drawRect(Color(item.colorArgb), Offset(cx - 12f, cy - 12f), Size(24f, 24f), style = Stroke(width = 3f))
                        }
                    }
                    else -> Unit
                }
            }
            if (draftPoints.size >= 2) {
                val p = Path().apply {
                    moveTo(draftPoints.first().x * size.width, draftPoints.first().y * size.height)
                    draftPoints.drop(1).forEach { lineTo(it.x * size.width, it.y * size.height) }
                }
                drawPath(p, annotateColor, style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            val ds = draftStart
            val de = draftEnd
            if (ds != null && de != null) {
                val l = minOf(ds.x, de.x) * size.width
                val r = maxOf(ds.x, de.x) * size.width
                val t = minOf(ds.y, de.y) * size.height
                val b = maxOf(ds.y, de.y) * size.height
                drawRect(annotateColor.copy(alpha = 0.35f), Offset(l, t), Size((r - l).coerceAtLeast(4f), (b - t).coerceAtLeast(4f)))
            }
        }

        // Text annotations & form text previews overlaid cleanly at exact normalized coordinates
        pageOverlays.forEach { item ->
            when (item) {
                is PageOverlayItem.TextAnnotation -> {
                    if (activeInlineEditor?.existingOverlayId != item.id) {
                        Text(
                            text = item.text,
                            color = Color(item.colorArgb),
                            fontSize = item.fontSizeSp.sp,
                            fontFamily = item.fontFamily.toComposeFontFamily(),
                            fontWeight = if (item.bold) FontWeight.Bold else FontWeight.Normal,
                            fontStyle = if (item.italic) FontStyle.Italic else FontStyle.Normal,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .offset(x = maxWidth * item.x, y = maxHeight * item.y)
                                .then(
                                    if (mode == ReaderMode.FILL_OUT) {
                                        Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .clickable { onEditExistingText(item) }
                                    } else Modifier
                                ),
                        )
                    }
                }
                is PageOverlayItem.FormStamp -> {
                    val symbol = when (item.kind) {
                        FillOutTool.CHECK -> "✓"
                        FillOutTool.CROSS -> "✕"
                        FillOutTool.DATE -> item.value
                        FillOutTool.SIGNATURE -> item.value
                        else -> ""
                    }
                    if (symbol.isNotEmpty()) {
                        Text(
                            text = symbol,
                            color = when (item.kind) {
                                FillOutTool.CHECK -> Color(0xFF22A552)
                                FillOutTool.CROSS -> BrandRed
                                else -> Color(item.colorArgb)
                            },
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .offset(x = maxWidth * item.x, y = maxHeight * item.y),
                        )
                    }
                }
                else -> Unit
            }
        }

        // Direct on-page inline keyboard editor for Fill-out Pen & Text tools
        if (activeInlineEditor != null) {
            val focusRequester = remember(activeInlineEditor.id) { FocusRequester() }
            val keyboardController = LocalSoftwareKeyboardController.current
            LaunchedEffect(activeInlineEditor.id) {
                focusRequester.requestFocus()
                keyboardController?.show()
            }

            val boxOffsetX = maxWidth * activeInlineEditor.x
            val boxOffsetY = maxHeight * activeInlineEditor.y
            val availableWidth = (maxWidth - boxOffsetX - 6.dp).coerceAtLeast(110.dp)
            val actionBarTop = if (boxOffsetY > 36.dp) boxOffsetY - 34.dp else boxOffsetY + 34.dp

            // Compact floating Done / Cancel pill near active typing cursor
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = boxOffsetX.coerceAtMost((maxWidth - 96.dp).coerceAtLeast(4.dp)), y = actionBarTop)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xE6111111))
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable { onCancelInlineEdit() }
                        .testTag("inline_text_cancel"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cancel",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(BrandRed)
                        .clickable {
                            keyboardController?.hide()
                            onCommitInlineEdit()
                        }
                        .testTag("inline_text_done"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Done",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            val accentColor = Color(activeInlineEditor.colorArgb)
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = boxOffsetX, y = boxOffsetY)
                    .widthIn(min = 110.dp, max = availableWidth)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.White.copy(alpha = 0.85f))
                    .border(
                        width = 1.2.dp,
                        color = accentColor,
                        shape = RoundedCornerShape(4.dp),
                    )
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            ) {
                if (activeInlineEditor.text.isEmpty()) {
                    Text(
                        text = if (fillOutTool == FillOutTool.SIGNATURE) "Write here..." else "Type here...",
                        color = Color(0xFF9AA0AA),
                        fontSize = activeInlineEditor.fontSizeSp.sp,
                        fontFamily = activeInlineEditor.fontFamily.toComposeFontFamily(),
                        fontWeight = if (activeInlineEditor.bold) FontWeight.Bold else FontWeight.Normal,
                        fontStyle = if (activeInlineEditor.italic) FontStyle.Italic else FontStyle.Normal,
                    )
                }
                BasicTextField(
                    value = activeInlineEditor.text,
                    onValueChange = onUpdateInlineText,
                    textStyle = TextStyle(
                        color = accentColor,
                        fontSize = activeInlineEditor.fontSizeSp.sp,
                        fontFamily = activeInlineEditor.fontFamily.toComposeFontFamily(),
                        fontWeight = if (activeInlineEditor.bold) FontWeight.Bold else FontWeight.Normal,
                        fontStyle = if (activeInlineEditor.italic) FontStyle.Italic else FontStyle.Normal,
                    ),
                    cursorBrush = SolidColor(accentColor),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            keyboardController?.hide()
                            onCommitInlineEdit()
                        }
                    ),
                    modifier = Modifier
                        .focusRequester(focusRequester)
                        .testTag("inline_page_text_field"),
                )
            }
        }
    }
}
