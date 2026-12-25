package com.example.engine

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BrandRed
import com.example.ui.theme.HighlightYellow

enum class EditTool { EDIT_TEXT, INSERT_TEXT, INSERT_IMAGE }

enum class AnnotateTool(val label: String) {
    DOODLE("Doodle"),
    TEXT_HIGHLIGHT("Text highlight"),
    AREA_HIGHLIGHT("Area highlight"),
    UNDERLINE("Underline"),
    STRIKETHROUGH("Strikethrough"),
    COPY("Copy"),
}

enum class FillOutTool(val label: String) {
    TEXT("Text"),
    SIGNATURE("Signature"),
    DATE("Date"),
    CHECK("Check"),
    CROSS("Cross"),
    DOT("Dot"),
    CHECKBOX("Checkbox"),
}

data class NormalizedPoint(val x: Float, val y: Float)

sealed interface PageOverlayItem {
    val id: String
    val pageIndex: Int

    data class Stroke(
        override val id: String,
        override val pageIndex: Int,
        val points: List<NormalizedPoint>,
        val colorArgb: Int,
        val strokeWidthNorm: Float,
        val isHighlighter: Boolean = false,
    ) : PageOverlayItem

    data class HighlightRect(
        override val id: String,
        override val pageIndex: Int,
        val start: NormalizedPoint,
        val end: NormalizedPoint,
        val colorArgb: Int = 0x77FFE047,
        val style: RectStyle = RectStyle.AREA,
    ) : PageOverlayItem

    data class TextAnnotation(
        override val id: String,
        override val pageIndex: Int,
        val x: Float,
        val y: Float,
        val text: String,
        val fontSizeSp: Float = 16f,
        val colorArgb: Int = 0xFF111111.toInt(),
        val bold: Boolean = false,
        val italic: Boolean = false,
        val fontFamily: TextFontFamily = TextFontFamily.SANS,
    ) : PageOverlayItem

    data class ImagePlacement(
        override val id: String,
        override val pageIndex: Int,
        val x: Float,
        val y: Float,
        val widthNorm: Float,
        val heightNorm: Float,
        val filePath: String,
        val rotationDeg: Float = 0f,
    ) : PageOverlayItem

    data class FormStamp(
        override val id: String,
        override val pageIndex: Int,
        val x: Float,
        val y: Float,
        val kind: FillOutTool,
        val value: String = "",
        val checked: Boolean = true,
        val colorArgb: Int = 0xFF111111.toInt(),
    ) : PageOverlayItem
}

enum class RectStyle {
    AREA,
    TEXT_LINE,
    UNDERLINE,
    STRIKETHROUGH,
}

enum class TextFontFamily(val label: String) {
    SANS("Sans"),
    SERIF("Serif"),
    CURSIVE("Script"),
    MONO("Mono"),
}

val TextInkColorPalette = listOf(
    Color(0xFF111111),
    Color(0xFF1A3C8F),
    BrandRed,
    Color(0xFF22A552),
    Color(0xFFF59B1A),
    Color(0xFF7B4DE0),
)

val AnnotationColorPalette = listOf(
    Color(0xFF111111),
    BrandRed,
    Color(0xFF2F6BFF),
    Color(0xFF22A552),
    Color(0xFFF59B1A),
    HighlightYellow,
)
