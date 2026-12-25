package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.DashPathEffect
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.model.CompressionLevel
import com.example.data.model.PageColorOption
import com.example.data.model.PageOrientation
import com.example.data.model.PageSizeOption
import com.example.data.model.PageStyle
import com.example.data.model.WatermarkPosition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.io.FileOutputStream
import java.io.StringReader
import java.util.zip.ZipInputStream
import kotlin.math.max
import kotlin.math.min

data class PageEditSpec(
    val sourcePageIndex: Int, // -1 means insert blank page
    val rotationDeg: Int = 0,
    val cropFraction: Float = 0f,
)

object PdfEngine {

    fun getDocumentsDir(context: Context): File {
        return File(context.filesDir, "documents").apply { if (!exists()) mkdirs() }
    }

    fun getExportDir(context: Context): File {
        return File(context.filesDir, "exported").apply { if (!exists()) mkdirs() }
    }

    fun getSignaturesDir(context: Context): File {
        return File(context.filesDir, "signatures").apply { if (!exists()) mkdirs() }
    }

    fun uniqueOutputFile(dir: File, fileName: String): File {
        val safe = FormatUtils.sanitizeFileName(fileName)
        val candidate = File(dir, safe)
        if (!candidate.exists()) return candidate
        val dot = safe.lastIndexOf('.')
        val base = if (dot > 0) safe.substring(0, dot) else safe
        val ext = if (dot > 0) safe.substring(dot) else ""
        var counter = 1
        while (true) {
            val next = File(dir, "${base}_$counter$ext")
            if (!next.exists()) return next
            counter++
        }
    }

    suspend fun getPageCount(file: File): Int = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext 0
        try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { it.pageCount }
            }
        } catch (_: Exception) {
            0
        }
    }

    suspend fun renderPageBitmap(
        file: File,
        pageIndex: Int,
        maxWidthPx: Int = 1200,
        backgroundColor: Int = Color.WHITE,
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext null
        try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (pageIndex < 0 || pageIndex >= renderer.pageCount) return@withContext null
                    renderer.openPage(pageIndex).use { page ->
                        val scale = maxWidthPx.toFloat() / max(1, page.width)
                        val targetW = max(1, (page.width * scale).toInt())
                        val targetH = max(1, (page.height * scale).toInt())
                        val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(bmp)
                        canvas.drawColor(backgroundColor)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    }
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun createStyledPdf(
        outputFile: File,
        pageStyle: PageStyle,
        pageSize: PageSizeOption,
        pageColor: PageColorOption,
        orientation: PageOrientation,
        pageCount: Int,
    ): Boolean = withContext(Dispatchers.IO) {
        val w = if (orientation == PageOrientation.PORTRAIT) pageSize.widthPt else pageSize.heightPt
        val h = if (orientation == PageOrientation.PORTRAIT) pageSize.heightPt else pageSize.widthPt
        val doc = PdfDocument()
        try {
            val count = pageCount.coerceIn(1, 100)
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = adjustGridColor(pageColor)
                strokeWidth = 0.8f
            }
            val majorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = adjustMajorGridColor(pageColor)
                strokeWidth = 1.3f
            }
            val marginPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x55E0261F
                strokeWidth = 1.1f
            }

            for (i in 1..count) {
                val info = PdfDocument.PageInfo.Builder(w, h, i).create()
                val page = doc.startPage(info)
                val canvas = page.canvas
                canvas.drawColor(pageColor.androidColor)

                when (pageStyle) {
                    PageStyle.BLANK -> Unit
                    PageStyle.LINE -> {
                        val step = 28f
                        var y = 64f
                        while (y < h - 36f) {
                            canvas.drawLine(36f, y, w - 36f, y, linePaint)
                            y += step
                        }
                        canvas.drawLine(64f, 0f, 64f, h.toFloat(), marginPaint)
                    }
                    PageStyle.GRID -> {
                        val step = 24f
                        var x = step
                        while (x < w) {
                            canvas.drawLine(x, 0f, x, h.toFloat(), linePaint)
                            x += step
                        }
                        var y = step
                        while (y < h) {
                            canvas.drawLine(0f, y, w.toFloat(), y, linePaint)
                            y += step
                        }
                    }
                    PageStyle.GRAPH -> {
                        val step = 12f
                        var xi = 0
                        var x = 0f
                        while (x <= w) {
                            canvas.drawLine(x, 0f, x, h.toFloat(), if (xi % 5 == 0) majorPaint else linePaint)
                            x += step
                            xi++
                        }
                        var yi = 0
                        var y = 0f
                        while (y <= h) {
                            canvas.drawLine(0f, y, w.toFloat(), y, if (yi % 5 == 0) majorPaint else linePaint)
                            y += step
                            yi++
                        }
                    }
                }
                doc.finishPage(page)
            }
            FileOutputStream(outputFile).use { doc.writeTo(it) }
            true
        } catch (_: Exception) {
            false
        } finally {
            doc.close()
        }
    }

    private fun adjustGridColor(pageColor: PageColorOption): Int = when (pageColor) {
        PageColorOption.WHITE -> 0xFFD5DAE2.toInt()
        PageColorOption.LIGHT_GREEN -> 0xFFB8D6B4.toInt()
        PageColorOption.CREAM -> 0xFFDECFAF.toInt()
        PageColorOption.LIGHT_BLUE -> 0xFFB6CDE4.toInt()
    }

    private fun adjustMajorGridColor(pageColor: PageColorOption): Int = when (pageColor) {
        PageColorOption.WHITE -> 0xFF9EA8B8.toInt()
        PageColorOption.LIGHT_GREEN -> 0xFF83B17E.toInt()
        PageColorOption.CREAM -> 0xFFC0AB7D.toInt()
        PageColorOption.LIGHT_BLUE -> 0xFF84A9CC.toInt()
    }

    suspend fun createTextPdf(
        outputFile: File,
        title: String,
        bodyText: String,
        fontSizeSp: Float = 13f,
        pageSize: PageSizeOption = PageSizeOption.A4,
    ): Int = withContext(Dispatchers.IO) {
        val w = pageSize.widthPt
        val h = pageSize.heightPt
        val margin = 48
        val contentWidth = w - margin * 2
        val maxContentHeight = h - margin * 2 - 20

        val doc = PdfDocument()
        try {
            val fullText = buildString {
                if (title.isNotBlank()) {
                    append(title.trim())
                    append("\n\n")
                }
                append(bodyText.ifBlank { " " })
            }

            val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF111111.toInt()
                textSize = fontSizeSp
                typeface = Typeface.DEFAULT
            }

            val layout = StaticLayout.Builder.obtain(fullText, 0, fullText.length, textPaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(4f, 1.25f)
                .build()

            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF8A8F98.toInt()
                textSize = 10f
                textAlign = Paint.Align.CENTER
            }

            var startLine = 0
            var pageNum = 1
            while (startLine < layout.lineCount) {
                val pageStartY = layout.getLineTop(startLine)
                var endLine = startLine
                while (endLine < layout.lineCount && (layout.getLineBottom(endLine) - pageStartY) <= maxContentHeight) {
                    endLine++
                }
                if (endLine == startLine) endLine++

                val pageInfo = PdfDocument.PageInfo.Builder(w, h, pageNum).create()
                val page = doc.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)
                canvas.save()
                canvas.clipRect(
                    margin.toFloat(),
                    margin.toFloat(),
                    (w - margin).toFloat(),
                    (margin + (layout.getLineBottom(endLine - 1) - pageStartY)).toFloat(),
                )
                canvas.translate(margin.toFloat(), (margin - pageStartY).toFloat())
                layout.draw(canvas)
                canvas.restore()
                canvas.drawText("$pageNum", w / 2f, h - 22f, footerPaint)
                doc.finishPage(page)

                startLine = endLine
                pageNum++
            }
            FileOutputStream(outputFile).use { doc.writeTo(it) }
            pageNum - 1
        } catch (_: Exception) {
            0
        } finally {
            doc.close()
        }
    }

    suspend fun imagesToPdf(
        context: Context,
        imageUris: List<Uri>,
        outputFile: File,
        applyScanFilter: Boolean = false,
        pageSize: PageSizeOption = PageSizeOption.A4,
    ): Int = withContext(Dispatchers.IO) {
        if (imageUris.isEmpty()) return@withContext 0
        val doc = PdfDocument()
        var pageCount = 0
        try {
            val pw = pageSize.widthPt
            val ph = pageSize.heightPt
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            if (applyScanFilter) {
                val cm = ColorMatrix().apply {
                    setSaturation(0.15f)
                    postConcat(
                        ColorMatrix(
                            floatArrayOf(
                                1.25f, 0f, 0f, 0f, -20f,
                                0f, 1.25f, 0f, 0f, -20f,
                                0f, 0f, 1.25f, 0f, -20f,
                                0f, 0f, 0f, 1f, 0f,
                            )
                        )
                    )
                }
                paint.colorFilter = ColorMatrixColorFilter(cm)
            }
            for (uri in imageUris) {
                val bitmap = decodeSampledBitmap(context, uri, 1600) ?: continue
                pageCount++
                val pageInfo = PdfDocument.PageInfo.Builder(pw, ph, pageCount).create()
                val page = doc.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)
                val margin = 24f
                val destRect = fitRect(bitmap.width, bitmap.height, RectF(margin, margin, pw - margin, ph - margin))
                canvas.drawBitmap(bitmap, null, destRect, paint)
                doc.finishPage(page)
                bitmap.recycle()
            }
            if (pageCount > 0) {
                FileOutputStream(outputFile).use { doc.writeTo(it) }
            }
            pageCount
        } catch (_: Exception) {
            0
        } finally {
            doc.close()
        }
    }

    suspend fun idCardToPdf(
        context: Context,
        frontUri: Uri?,
        backUri: Uri?,
        outputFile: File,
    ): Boolean = withContext(Dispatchers.IO) {
        if (frontUri == null && backUri == null) return@withContext false
        val doc = PdfDocument()
        try {
            val pw = PageSizeOption.A4.widthPt
            val ph = PageSizeOption.A4.heightPt
            val pageInfo = PdfDocument.PageInfo.Builder(pw, ph, 1).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            val cardW = pw - 140f
            val cardH = cardW * 0.63f // standard ID-1 ratio
            val left = (pw - cardW) / 2f
            val top1 = 110f
            val top2 = top1 + cardH + 76f

            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF8A8F98.toInt()
                textSize = 13f
                textAlign = Paint.Align.CENTER
            }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFB0B7C3.toInt()
                style = Paint.Style.STROKE
                strokeWidth = 1.2f
                pathEffect = DashPathEffect(floatArrayOf(8f, 6f), 0f)
            }
            val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

            if (frontUri != null) {
                val rect = RectF(left, top1, left + cardW, top1 + cardH)
                canvas.drawText("FRONT SIDE", pw / 2f, top1 - 14f, labelPaint)
                decodeSampledBitmap(context, frontUri, 1200)?.let { bmp ->
                    val fit = fitRect(bmp.width, bmp.height, rect)
                    canvas.drawBitmap(bmp, null, fit, bmpPaint)
                    bmp.recycle()
                }
                canvas.drawRoundRect(rect, 10f, 10f, borderPaint)
            }

            if (backUri != null) {
                val rect = RectF(left, top2, left + cardW, top2 + cardH)
                canvas.drawText("BACK SIDE", pw / 2f, top2 - 14f, labelPaint)
                decodeSampledBitmap(context, backUri, 1200)?.let { bmp ->
                    val fit = fitRect(bmp.width, bmp.height, rect)
                    canvas.drawBitmap(bmp, null, fit, bmpPaint)
                    bmp.recycle()
                }
                canvas.drawRoundRect(rect, 10f, 10f, borderPaint)
            }

            doc.finishPage(page)
            FileOutputStream(outputFile).use { doc.writeTo(it) }
            true
        } catch (_: Exception) {
            false
        } finally {
            doc.close()
        }
    }

    suspend fun mergePdfs(
        sourceFiles: List<File>,
        outputFile: File,
    ): Int = withContext(Dispatchers.IO) {
        if (sourceFiles.isEmpty()) return@withContext 0
        val outDoc = PdfDocument()
        var outPageIndex = 0
        try {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            for (src in sourceFiles) {
                if (!src.exists()) continue
                ParcelFileDescriptor.open(src, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        for (i in 0 until renderer.pageCount) {
                            renderer.openPage(i).use { srcPage ->
                                val scale = 2
                                val bw = max(1, srcPage.width * scale)
                                val bh = max(1, srcPage.height * scale)
                                val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
                                bmp.eraseColor(Color.WHITE)
                                srcPage.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                                outPageIndex++
                                val info = PdfDocument.PageInfo.Builder(srcPage.width, srcPage.height, outPageIndex).create()
                                val outPage = outDoc.startPage(info)
                                outPage.canvas.drawBitmap(bmp, null, Rect(0, 0, srcPage.width, srcPage.height), paint)
                                outDoc.finishPage(outPage)
                                bmp.recycle()
                            }
                        }
                    }
                }
            }
            if (outPageIndex > 0) {
                FileOutputStream(outputFile).use { outDoc.writeTo(it) }
            }
            outPageIndex
        } catch (_: Exception) {
            0
        } finally {
            outDoc.close()
        }
    }

    suspend fun splitPdfByPages(
        sourceFile: File,
        pageIndices: List<Int>,
        outputFile: File,
    ): Int = withContext(Dispatchers.IO) {
        val specs = pageIndices.map { PageEditSpec(sourcePageIndex = it) }
        rebuildPdfWithSpecs(sourceFile, specs, outputFile)
    }

    suspend fun rebuildPdfWithSpecs(
        sourceFile: File,
        specs: List<PageEditSpec>,
        outputFile: File,
    ): Int = withContext(Dispatchers.IO) {
        if (!sourceFile.exists() || specs.isEmpty()) return@withContext 0
        val outDoc = PdfDocument()
        var outCount = 0
        try {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    for (spec in specs) {
                        if (spec.sourcePageIndex < 0 || spec.sourcePageIndex >= renderer.pageCount) {
                            outCount++
                            val info = PdfDocument.PageInfo.Builder(
                                PageSizeOption.A4.widthPt,
                                PageSizeOption.A4.heightPt,
                                outCount,
                            ).create()
                            val page = outDoc.startPage(info)
                            page.canvas.drawColor(Color.WHITE)
                            outDoc.finishPage(page)
                            continue
                        }
                        renderer.openPage(spec.sourcePageIndex).use { srcPage ->
                            val rawBmp = Bitmap.createBitmap(srcPage.width * 2, srcPage.height * 2, Bitmap.Config.ARGB_8888)
                            rawBmp.eraseColor(Color.WHITE)
                            srcPage.render(rawBmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

                            val crop = spec.cropFraction.coerceIn(0f, 0.25f)
                            val cx = (rawBmp.width * crop).toInt()
                            val cy = (rawBmp.height * crop).toInt()
                            val cw = max(1, rawBmp.width - cx * 2)
                            val ch = max(1, rawBmp.height - cy * 2)
                            val cropped = if (crop > 0.001f) Bitmap.createBitmap(rawBmp, cx, cy, cw, ch) else rawBmp

                            val rot = ((spec.rotationDeg % 360) + 360) % 360
                            val finalBmp = if (rot != 0) {
                                val m = Matrix().apply { postRotate(rot.toFloat()) }
                                Bitmap.createBitmap(cropped, 0, 0, cropped.width, cropped.height, m, true)
                            } else cropped

                            val pw = if (rot == 90 || rot == 270) srcPage.height else srcPage.width
                            val ph = if (rot == 90 || rot == 270) srcPage.width else srcPage.height
                            outCount++
                            val info = PdfDocument.PageInfo.Builder(pw, ph, outCount).create()
                            val outPage = outDoc.startPage(info)
                            outPage.canvas.drawColor(Color.WHITE)
                            outPage.canvas.drawBitmap(finalBmp, null, Rect(0, 0, pw, ph), paint)
                            outDoc.finishPage(outPage)

                            if (finalBmp !== cropped) finalBmp.recycle()
                            if (cropped !== rawBmp) cropped.recycle()
                            rawBmp.recycle()
                        }
                    }
                }
            }
            if (outCount > 0) {
                FileOutputStream(outputFile).use { outDoc.writeTo(it) }
            }
            outCount
        } catch (_: Exception) {
            0
        } finally {
            outDoc.close()
        }
    }

    suspend fun compressPdf(
        sourceFile: File,
        outputFile: File,
        level: CompressionLevel,
    ): Int = withContext(Dispatchers.IO) {
        if (!sourceFile.exists()) return@withContext 0
        val outDoc = PdfDocument()
        var outCount = 0
        try {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    for (i in 0 until renderer.pageCount) {
                        renderer.openPage(i).use { srcPage ->
                            val renderW = max(200, (srcPage.width * level.scale * 1.5f).toInt())
                            val renderH = max(200, (srcPage.height * level.scale * 1.5f).toInt())
                            val bmp = Bitmap.createBitmap(renderW, renderH, Bitmap.Config.RGB_565)
                            bmp.eraseColor(Color.WHITE)
                            srcPage.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

                            val jpegBytes = java.io.ByteArrayOutputStream().use { baos ->
                                bmp.compress(Bitmap.CompressFormat.JPEG, level.quality, baos)
                                baos.toByteArray()
                            }
                            bmp.recycle()
                            val compressedBmp = BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size)
                            outCount++
                            val info = PdfDocument.PageInfo.Builder(srcPage.width, srcPage.height, outCount).create()
                            val outPage = outDoc.startPage(info)
                            outPage.canvas.drawColor(Color.WHITE)
                            if (compressedBmp != null) {
                                outPage.canvas.drawBitmap(compressedBmp, null, Rect(0, 0, srcPage.width, srcPage.height), paint)
                                compressedBmp.recycle()
                            }
                            outDoc.finishPage(outPage)
                        }
                    }
                }
            }
            if (outCount > 0) {
                FileOutputStream(outputFile).use { outDoc.writeTo(it) }
            }
            outCount
        } catch (_: Exception) {
            0
        } finally {
            outDoc.close()
        }
    }

    suspend fun addWatermark(
        sourceFile: File,
        outputFile: File,
        text: String,
        opacity: Float,
        position: WatermarkPosition,
        colorArgb: Int,
        fontSizePt: Float = 36f,
    ): Int = withContext(Dispatchers.IO) {
        if (!sourceFile.exists() || text.isBlank()) return@withContext 0
        val outDoc = PdfDocument()
        var outCount = 0
        try {
            val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val alpha = (opacity.coerceIn(0.05f, 1f) * 255).toInt()
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = colorArgb
                this.alpha = alpha
                textSize = fontSizePt
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }

            ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    for (i in 0 until renderer.pageCount) {
                        renderer.openPage(i).use { srcPage ->
                            val bmp = Bitmap.createBitmap(srcPage.width * 2, srcPage.height * 2, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(Color.WHITE)
                            srcPage.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                            outCount++
                            val info = PdfDocument.PageInfo.Builder(srcPage.width, srcPage.height, outCount).create()
                            val outPage = outDoc.startPage(info)
                            val canvas = outPage.canvas
                            canvas.drawBitmap(bmp, null, Rect(0, 0, srcPage.width, srcPage.height), imgPaint)
                            bmp.recycle()

                            val pw = srcPage.width.toFloat()
                            val ph = srcPage.height.toFloat()
                            when (position) {
                                WatermarkPosition.CENTER -> {
                                    canvas.drawText(text, pw / 2f, ph / 2f, textPaint)
                                }
                                WatermarkPosition.TOP -> {
                                    canvas.drawText(text, pw / 2f, fontSizePt + 32f, textPaint)
                                }
                                WatermarkPosition.BOTTOM -> {
                                    canvas.drawText(text, pw / 2f, ph - 32f, textPaint)
                                }
                                WatermarkPosition.DIAGONAL -> {
                                    canvas.save()
                                    canvas.rotate(-35f, pw / 2f, ph / 2f)
                                    canvas.drawText(text, pw / 2f, ph / 2f, textPaint)
                                    canvas.restore()
                                }
                                WatermarkPosition.TILED -> {
                                    val tiledPaint = Paint(textPaint).apply { textSize = max(16f, fontSizePt * 0.55f) }
                                    canvas.save()
                                    canvas.rotate(-30f, pw / 2f, ph / 2f)
                                    var y = -ph * 0.3f
                                    while (y < ph * 1.4f) {
                                        var x = -pw * 0.2f
                                        while (x < pw * 1.4f) {
                                            canvas.drawText(text, x, y, tiledPaint)
                                            x += max(120f, text.length * tiledPaint.textSize * 0.85f)
                                        }
                                        y += 120f
                                    }
                                    canvas.restore()
                                }
                            }
                            outDoc.finishPage(outPage)
                        }
                    }
                }
            }
            if (outCount > 0) {
                FileOutputStream(outputFile).use { outDoc.writeTo(it) }
            }
            outCount
        } catch (_: Exception) {
            0
        } finally {
            outDoc.close()
        }
    }

    suspend fun applyReaderOverlays(
        sourceFile: File,
        outputFile: File,
        overlays: List<PageOverlayItem>,
    ): Boolean = withContext(Dispatchers.IO) {
        if (!sourceFile.exists()) return@withContext false
        val byPage = overlays.groupBy { it.pageIndex }
        val outDoc = PdfDocument()
        try {
            val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    for (i in 0 until renderer.pageCount) {
                        renderer.openPage(i).use { srcPage ->
                            val bmp = Bitmap.createBitmap(srcPage.width * 2, srcPage.height * 2, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(Color.WHITE)
                            srcPage.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                            val info = PdfDocument.PageInfo.Builder(srcPage.width, srcPage.height, i + 1).create()
                            val outPage = outDoc.startPage(info)
                            val canvas = outPage.canvas
                            canvas.drawBitmap(bmp, null, Rect(0, 0, srcPage.width, srcPage.height), imgPaint)
                            bmp.recycle()

                            val pw = srcPage.width.toFloat()
                            val ph = srcPage.height.toFloat()
                            byPage[i].orEmpty().forEach { item ->
                                drawOverlayOnCanvas(canvas, pw, ph, item)
                            }
                            outDoc.finishPage(outPage)
                        }
                    }
                }
            }
            FileOutputStream(outputFile).use { outDoc.writeTo(it) }
            true
        } catch (_: Exception) {
            false
        } finally {
            outDoc.close()
        }
    }

    private fun drawOverlayOnCanvas(canvas: Canvas, pw: Float, ph: Float, item: PageOverlayItem) {
        when (item) {
            is PageOverlayItem.Stroke -> {
                if (item.points.size < 2) return
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = item.colorArgb
                    strokeWidth = max(1.5f, item.strokeWidthNorm * pw)
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    if (item.isHighlighter) alpha = 110
                }
                val path = Path()
                path.moveTo(item.points.first().x * pw, item.points.first().y * ph)
                item.points.drop(1).forEach { pt ->
                    path.lineTo(pt.x * pw, pt.y * ph)
                }
                canvas.drawPath(path, paint)
            }
            is PageOverlayItem.HighlightRect -> {
                val left = min(item.start.x, item.end.x) * pw
                val right = max(item.start.x, item.end.x) * pw
                val top = min(item.start.y, item.end.y) * ph
                val bottom = max(item.start.y, item.end.y) * ph
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = item.colorArgb }
                when (item.style) {
                    RectStyle.AREA, RectStyle.TEXT_LINE -> {
                        canvas.drawRect(left, top, right, bottom, paint)
                    }
                    RectStyle.UNDERLINE -> {
                        paint.strokeWidth = 2.4f
                        paint.alpha = 255
                        canvas.drawLine(left, bottom, right, bottom, paint)
                    }
                    RectStyle.STRIKETHROUGH -> {
                        paint.strokeWidth = 2.4f
                        paint.alpha = 255
                        val mid = (top + bottom) / 2f
                        canvas.drawLine(left, mid, right, mid, paint)
                    }
                }
            }
            is PageOverlayItem.TextAnnotation -> {
                val style = when {
                    item.bold && item.italic -> Typeface.BOLD_ITALIC
                    item.bold -> Typeface.BOLD
                    item.italic -> Typeface.ITALIC
                    else -> Typeface.NORMAL
                }
                val baseTypeface = when (item.fontFamily) {
                    TextFontFamily.SANS -> Typeface.SANS_SERIF
                    TextFontFamily.SERIF -> Typeface.SERIF
                    TextFontFamily.CURSIVE -> Typeface.create("cursive", Typeface.NORMAL) ?: Typeface.SERIF
                    TextFontFamily.MONO -> Typeface.MONOSPACE
                }
                val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = item.colorArgb
                    textSize = item.fontSizeSp
                    typeface = Typeface.create(baseTypeface, style)
                }
                val left = (item.x * pw).coerceIn(0f, pw - 20f)
                val top = (item.y * ph).coerceIn(0f, ph - 12f)
                val availWidth = (pw - left - 8f).toInt().coerceAtLeast(60)
                val layout = StaticLayout.Builder.obtain(item.text, 0, item.text.length, paint, availWidth)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(2f, 1.15f)
                    .build()
                canvas.save()
                canvas.translate(left, top)
                layout.draw(canvas)
                canvas.restore()
            }
            is PageOverlayItem.ImagePlacement -> {
                val file = File(item.filePath)
                if (!file.exists()) return
                val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: return
                val left = item.x * pw
                val top = item.y * ph
                val w = item.widthNorm * pw
                val h = item.heightNorm * ph
                canvas.save()
                canvas.rotate(item.rotationDeg, left + w / 2f, top + h / 2f)
                canvas.drawBitmap(bmp, null, RectF(left, top, left + w, top + h), Paint(Paint.FILTER_BITMAP_FLAG))
                canvas.restore()
                bmp.recycle()
            }
            is PageOverlayItem.FormStamp -> {
                val cx = item.x * pw
                val cy = item.y * ph
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = item.colorArgb
                    textSize = 14f
                    typeface = Typeface.DEFAULT_BOLD
                }
                when (item.kind) {
                    FillOutTool.TEXT, FillOutTool.DATE -> {
                        canvas.drawText(item.value.ifBlank { "Field" }, cx, cy, paint)
                    }
                    FillOutTool.CHECK -> {
                        paint.color = 0xFF22A552.toInt()
                        paint.textSize = 18f
                        canvas.drawText("✓", cx, cy, paint)
                    }
                    FillOutTool.CROSS -> {
                        paint.color = 0xFFE0261F.toInt()
                        paint.textSize = 18f
                        canvas.drawText("✕", cx, cy, paint)
                    }
                    FillOutTool.DOT -> {
                        canvas.drawCircle(cx, cy - 4f, 4.5f, paint)
                    }
                    FillOutTool.CHECKBOX -> {
                        paint.style = Paint.Style.STROKE
                        paint.strokeWidth = 1.6f
                        canvas.drawRect(cx - 7f, cy - 14f, cx + 7f, cy, paint)
                        if (item.checked) {
                            paint.style = Paint.Style.FILL
                            paint.textSize = 13f
                            canvas.drawText("✓", cx - 5f, cy - 1f, paint)
                        }
                    }
                    FillOutTool.SIGNATURE -> {
                        paint.textSize = 13f
                        canvas.drawText(item.value.ifBlank { "Signed" }, cx, cy, paint)
                    }
                }
            }
        }
    }

    suspend fun pdfToImages(
        sourceFile: File,
        outputDir: File,
        baseName: String,
        asPng: Boolean = true,
    ): List<File> = withContext(Dispatchers.IO) {
        if (!sourceFile.exists()) return@withContext emptyList()
        val exported = mutableListOf<File>()
        val ext = if (asPng) "png" else "jpg"
        val format = if (asPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
        try {
            ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    for (i in 0 until renderer.pageCount) {
                        renderer.openPage(i).use { page ->
                            val scale = 2
                            val bmp = Bitmap.createBitmap(page.width * scale, page.height * scale, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            val outFile = uniqueOutputFile(outputDir, "${baseName}_page_${i + 1}.$ext")
                            FileOutputStream(outFile).use { bmp.compress(format, 92, it) }
                            bmp.recycle()
                            exported.add(outFile)
                        }
                    }
                }
            }
        } catch (_: Exception) {
            return@withContext emptyList()
        }
        exported
    }

    suspend fun pdfToLongImage(
        sourceFile: File,
        outputDir: File,
        baseName: String,
    ): File? = withContext(Dispatchers.IO) {
        if (!sourceFile.exists()) return@withContext null
        try {
            ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val count = min(renderer.pageCount, 20)
                    if (count == 0) return@withContext null
                    val targetW = 1080
                    var totalH = 0
                    val pageSizes = mutableListOf<Pair<Int, Int>>()
                    for (i in 0 until count) {
                        renderer.openPage(i).use { p ->
                            val h = max(1, (p.height.toFloat() * targetW / max(1, p.width)).toInt())
                            pageSizes.add(targetW to h)
                            totalH += h
                        }
                    }
                    // Guard against absurdly tall bitmaps
                    val scaleDown = if (totalH > 12000) 12000f / totalH else 1f
                    val finalW = max(1, (targetW * scaleDown).toInt())
                    val finalH = max(1, (totalH * scaleDown).toInt())
                    val stitched = Bitmap.createBitmap(finalW, finalH, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(stitched)
                    canvas.drawColor(Color.WHITE)
                    val dividerPaint = Paint().apply { color = 0xFFE5E7EB.toInt(); strokeWidth = 2f }
                    var currentY = 0
                    for (i in 0 until count) {
                        renderer.openPage(i).use { page ->
                            val ph = max(1, (pageSizes[i].second * scaleDown).toInt())
                            val pageBmp = Bitmap.createBitmap(finalW, ph, Bitmap.Config.ARGB_8888)
                            pageBmp.eraseColor(Color.WHITE)
                            page.render(pageBmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            canvas.drawBitmap(pageBmp, 0f, currentY.toFloat(), null)
                            pageBmp.recycle()
                            currentY += ph
                            if (i < count - 1) {
                                canvas.drawLine(0f, currentY.toFloat(), finalW.toFloat(), currentY.toFloat(), dividerPaint)
                            }
                        }
                    }
                    val outFile = uniqueOutputFile(outputDir, "${baseName}_long.png")
                    FileOutputStream(outFile).use { stitched.compress(Bitmap.CompressFormat.PNG, 92, it) }
                    stitched.recycle()
                    outFile
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun extractDocxOrText(context: Context, uri: Uri, extension: String): String =
        withContext(Dispatchers.IO) {
            try {
                if (extension.equals("docx", ignoreCase = true)) {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        ZipInputStream(stream).use { zip ->
                            var entry = zip.nextEntry
                            while (entry != null) {
                                if (entry.name == "word/document.xml") {
                                    val xml = zip.bufferedReader(Charsets.UTF_8).readText()
                                    return@withContext parseWordXmlText(xml)
                                }
                                entry = zip.nextEntry
                            }
                        }
                    }
                }
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.readText()
                    .orEmpty()
            } catch (_: Exception) {
                ""
            }
        }

    private fun parseWordXmlText(xml: String): String {
        val sb = StringBuilder()
        return try {
            val factory = XmlPullParserFactory.newInstance()
            val parser = factory.newPullParser()
            parser.setInput(StringReader(xml))
            var eventType = parser.eventType
            var insideText = false
            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        if (parser.name == "t" || parser.name.endsWith(":t")) insideText = true
                        if (parser.name == "br" || parser.name.endsWith(":br")) sb.append('\n')
                    }
                    XmlPullParser.TEXT -> if (insideText) sb.append(parser.text)
                    XmlPullParser.END_TAG -> {
                        if (parser.name == "t" || parser.name.endsWith(":t")) insideText = false
                        if (parser.name == "p" || parser.name.endsWith(":p")) sb.append('\n')
                    }
                }
                eventType = parser.next()
            }
            sb.toString().trim()
        } catch (_: Exception) {
            ""
        }
    }

    fun parsePageRange(raw: String, maxPage: Int): List<Int> {
        if (maxPage <= 0) return emptyList()
        val result = linkedSetOf<Int>()
        raw.split(",").forEach { token ->
            val part = token.trim()
            if (part.isEmpty()) return@forEach
            if (part.contains("-")) {
                val bounds = part.split("-").mapNotNull { it.trim().toIntOrNull() }
                if (bounds.size == 2) {
                    val start = bounds[0].coerceIn(1, maxPage)
                    val end = bounds[1].coerceIn(1, maxPage)
                    val range = if (start <= end) start..end else end..start
                    for (p in range) result.add(p - 1)
                }
            } else {
                part.toIntOrNull()?.let { p ->
                    if (p in 1..maxPage) result.add(p - 1)
                }
            }
        }
        return result.toList()
    }

    fun decodeSampledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            var sample = 1
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun fitRect(srcW: Int, srcH: Int, bounds: RectF): RectF {
        if (srcW <= 0 || srcH <= 0) return bounds
        val ratio = min(bounds.width() / srcW, bounds.height() / srcH)
        val dw = srcW * ratio
        val dh = srcH * ratio
        val left = bounds.left + (bounds.width() - dw) / 2f
        val top = bounds.top + (bounds.height() - dh) / 2f
        return RectF(left, top, left + dw, top + dh)
    }

    fun autoCropSignature(bitmap: Bitmap): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        var minX = w
        var minY = h
        var maxX = 0
        var maxY = 0
        var found = false
        for (y in 0 until h) {
            for (x in 0 until w) {
                val c = pixels[y * w + x]
                val a = Color.alpha(c)
                val lum = (Color.red(c) * 299 + Color.green(c) * 587 + Color.blue(c) * 114) / 1000
                if (a > 40 && lum < 225) {
                    found = true
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        if (!found) return bitmap
        val pad = 12
        val l = (minX - pad).coerceAtLeast(0)
        val t = (minY - pad).coerceAtLeast(0)
        val r = (maxX + pad).coerceAtMost(w - 1)
        val b = (maxY + pad).coerceAtMost(h - 1)
        val outW = max(1, r - l)
        val outH = max(1, b - t)
        val cropped = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        for (y in 0 until outH) {
            for (x in 0 until outW) {
                val c = pixels[(t + y) * w + (l + x)]
                val lum = (Color.red(c) * 299 + Color.green(c) * 587 + Color.blue(c) * 114) / 1000
                if (lum > 220) {
                    cropped.setPixel(x, y, Color.TRANSPARENT)
                } else {
                    cropped.setPixel(x, y, c)
                }
            }
        }
        return cropped
    }
}
